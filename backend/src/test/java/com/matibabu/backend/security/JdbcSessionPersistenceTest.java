package com.matibabu.backend.security;

import com.matibabu.backend.security.entity.Clinician;
import com.matibabu.backend.security.entity.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.session.Session;
import org.springframework.session.SessionRepository;
import org.springframework.session.jdbc.JdbcIndexedSessionRepository;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import jakarta.servlet.http.Cookie;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.web.servlet.MvcResult;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import java.nio.file.Path;
import java.util.UUID;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@AutoConfigureMockMvc
class JdbcSessionPersistenceTest {

    @TempDir
    static Path tempDir;

    @Autowired
    @SuppressWarnings("rawtypes")
    private SessionRepository sessionRepository;

    @Autowired
    private JdbcIndexedSessionRepository jdbcIndexedSessionRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add(
                "spring.datasource.url",
                () -> "jdbc:sqlite:" + tempDir.resolve("session-test.db")
        );
    }

    @Test
    void shouldPersistAndRestoreAuthenticatedSecurityContext() {
        UUID clinicianId = UUID.randomUUID();
        String email = "clinician@example.com";

        Clinician clinician = mock(Clinician.class);

        when(clinician.getId()).thenReturn(clinicianId);
        when(clinician.getEmail()).thenReturn(email);
        when(clinician.getPassword()).thenReturn("encoded-password");
        when(clinician.getRole()).thenReturn(Role.USER);

        CustomUserDetails principal = new CustomUserDetails(clinician);
        principal.eraseCredentials();

        Authentication authentication =
                new UsernamePasswordAuthenticationToken(
                        principal,
                        null,
                        principal.getAuthorities()
                );

        SecurityContext securityContext =
                new SecurityContextImpl(authentication);

        Session session = (Session) sessionRepository.createSession();

        session.setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                securityContext
        );

        String sessionId = session.getId();

        sessionRepository.save(session);

        Integer sessionCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM SPRING_SESSION WHERE SESSION_ID = ?",
                Integer.class,
                sessionId
        );

        assertThat(sessionCount).isEqualTo(1);

        Integer attributeCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM SPRING_SESSION_ATTRIBUTES
                WHERE SESSION_PRIMARY_ID = (
                    SELECT PRIMARY_ID
                    FROM SPRING_SESSION
                    WHERE SESSION_ID = ?
                )
                AND ATTRIBUTE_NAME = ?
                """,
                Integer.class,
                sessionId,
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY
        );

        assertThat(attributeCount).isEqualTo(1);

        Session restoredSession = (Session) sessionRepository.findById(sessionId);

        assertThat(restoredSession).isNotNull();

        SecurityContext restoredContext = restoredSession.getAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY
        );

        assertThat(restoredContext).isNotNull();

        Authentication restoredAuthentication =
                restoredContext.getAuthentication();

        assertThat(restoredAuthentication).isNotNull();
        assertThat(restoredAuthentication.isAuthenticated()).isTrue();
        assertThat(restoredAuthentication.getPrincipal())
                .isInstanceOf(CustomUserDetails.class);

        CustomUserDetails restoredPrincipal =
                (CustomUserDetails) restoredAuthentication.getPrincipal();

        assertThat(restoredPrincipal.getUsername()).isEqualTo(email);
        assertThat(restoredPrincipal.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_USER");
        assertThat(restoredPrincipal.getPassword()).isNull();
    }

    @Test
    void shouldDeleteExpiredSessionWhenRetrieved() {
        Session session = (Session) sessionRepository.createSession();

        session.setAttribute("test-attribute", "test-value");

        String sessionId = session.getId();

        sessionRepository.save(session);

        // Simulate expiration by setting the last access time in the past.
        jdbcTemplate.update(
                "UPDATE SPRING_SESSION SET LAST_ACCESS_TIME = 0 WHERE SESSION_ID = ?",
                sessionId
        );

        Session expiredSession = (Session) sessionRepository.findById(sessionId);

        assertThat(expiredSession).isNull();

        Integer sessionCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM SPRING_SESSION WHERE SESSION_ID = ?",
                Integer.class,
                sessionId
        );

        assertThat(sessionCount).isZero();
    }

    @Test
    void shouldDeleteExpiredSessionsDuringCleanup() {
        Session session = (Session) sessionRepository.createSession();
        session.setAttribute("test-attribute", "test-value");

        String sessionId = session.getId();
        sessionRepository.save(session);

        jdbcTemplate.update(
                "UPDATE SPRING_SESSION SET EXPIRY_TIME = 0 WHERE SESSION_ID = ?",
                sessionId
        );

        Integer sessionCountBeforeCleanup = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM SPRING_SESSION WHERE SESSION_ID = ?",
                Integer.class,
                sessionId
        );

        assertThat(sessionCountBeforeCleanup).isEqualTo(1);

        jdbcIndexedSessionRepository.cleanUpExpiredSessions();

        Integer sessionCountAfterCleanup = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM SPRING_SESSION WHERE SESSION_ID = ?",
                Integer.class,
                sessionId
        );

        assertThat(sessionCountAfterCleanup).isZero();
    }

    @Test
    void shouldPersistAndRestoreAuthenticatedSessionAcrossHttpRequests() throws Exception {
        String email = "clinician@matibabu.com";
        String password = "test-password";

        when(userDetailsService.loadUserByUsername(email))
                .thenAnswer(invocation -> User.withUsername(email)
                        .password("{noop}" + password)
                        .roles("USER")
                        .build());

        // Authenticate through the actual login endpoint.
        MvcResult loginResult = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", email)
                        .param("password", password))
                .andExpect(status().isOk())
                .andReturn();

        // Obtain the session cookie issued by Spring Session.
        Cookie sessionCookie = loginResult.getResponse().getCookie("SESSION");

        assertThat(sessionCookie).isNotNull();

        // Decode the session ID stored in the cookie.
        String sessionId = new String(
                Base64.getUrlDecoder().decode(sessionCookie.getValue()),
                StandardCharsets.UTF_8
        );

        // Verify that the authenticated session was persisted in the database.
        Integer sessionCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM SPRING_SESSION WHERE SESSION_ID = ?",
                Integer.class,
                sessionId
        );

        assertThat(sessionCount).isEqualTo(1);

        // Make another request using only the session cookie.
        // A 404 means authentication succeeded but no controller handles this path.
        mockMvc.perform(get("/__session-authentication-check")
                        .cookie(sessionCookie))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectHttpRequestsUsingExpiredJdbcSession() throws Exception {
        String email = "expired-session@matibabu.com";
        String password = "test-password";

        when(userDetailsService.loadUserByUsername(email))
                .thenAnswer(invocation -> User.withUsername(email)
                        .password("{noop}" + password)
                        .roles("USER")
                        .build());

        // Authenticate and obtain the persistent session cookie.
        MvcResult loginResult = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", email)
                        .param("password", password))
                .andExpect(status().isOk())
                .andReturn();

        Cookie sessionCookie = loginResult.getResponse().getCookie("SESSION");

        assertThat(sessionCookie).isNotNull();

        String sessionId = new String(
                Base64.getUrlDecoder().decode(sessionCookie.getValue()),
                StandardCharsets.UTF_8
        );

        // Confirm that the authenticated session exists.
        Integer sessionCountBeforeExpiration = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM SPRING_SESSION WHERE SESSION_ID = ?",
                Integer.class,
                sessionId
        );

        assertThat(sessionCountBeforeExpiration).isEqualTo(1);

        // Simulate expiration.
        jdbcTemplate.update(
                "UPDATE SPRING_SESSION SET LAST_ACCESS_TIME = 0 WHERE SESSION_ID = ?",
                sessionId
        );

        // The expired session must not authenticate another HTTP request.
        mockMvc.perform(get("/__session-authentication-check")
                        .cookie(sessionCookie))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        // Spring Session should remove the expired database record.
        Integer sessionCountAfterRequest = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM SPRING_SESSION WHERE SESSION_ID = ?",
                Integer.class,
                sessionId
        );

        assertThat(sessionCountAfterRequest).isZero();
    }

    @Test
    void shouldDeletePersistedSessionWhenUserLogsOut() throws Exception {
        String email = "clinician@matibabu.com";
        String password = "test-password";

        when(userDetailsService.loadUserByUsername(email))
                .thenAnswer(invocation -> User.withUsername(email)
                        .password("{noop}" + password)
                        .roles("USER")
                        .build());

        // Log in.
        MvcResult loginResult = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", email)
                        .param("password", password))
                .andExpect(status().isOk())
                .andReturn();

        Cookie sessionCookie = loginResult.getResponse().getCookie("SESSION");

        assertThat(sessionCookie).isNotNull();

        String sessionId = new String(
                Base64.getUrlDecoder().decode(sessionCookie.getValue()),
                StandardCharsets.UTF_8
        );

        // Confirm that the session was persisted.
        Integer sessionCountBeforeLogout = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM SPRING_SESSION WHERE SESSION_ID = ?",
                Integer.class,
                sessionId
        );

        assertThat(sessionCountBeforeLogout).isEqualTo(1);

        // Log out using the authenticated session.
        mockMvc.perform(post("/logout")
                        .cookie(sessionCookie)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());

        // Confirm that the session was deleted from the database.
        Integer sessionCountAfterLogout = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM SPRING_SESSION WHERE SESSION_ID = ?",
                Integer.class,
                sessionId
        );

        assertThat(sessionCountAfterLogout).isZero();

        // The old session must no longer authenticate requests.
        mockMvc.perform(get("/api/user")
                        .cookie(sessionCookie))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void shouldNotPersistAuthenticatedSessionAfterFailedLogin() throws Exception {
        String email = "clinician@matibabu.com";
        String password = "test-password";

        when(userDetailsService.loadUserByUsername(email))
                .thenAnswer(invocation -> User.withUsername(email)
                        .password("{noop}" + password)
                        .roles("USER")
                        .build());

        Integer sessionCountBeforeLogin = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM SPRING_SESSION WHERE PRINCIPAL_NAME = ?",
                Integer.class,
                email
        );

        // Attempt login with an incorrect password.
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", email)
                        .param("password", "wrong-password"))
                .andExpect(status().isUnauthorized());

        Integer sessionCountAfterLogin = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM SPRING_SESSION WHERE PRINCIPAL_NAME = ?",
                Integer.class,
                email
        );

        assertThat(sessionCountAfterLogin).isEqualTo(sessionCountBeforeLogin);
    }

    @Test
    void shouldExpirePreviousJdbcSessionWhenSameAccountLogsInAgain() throws Exception {
        String email = "jdbc-concurrency@matibabu.com";
        String password = "test-password";

        when(userDetailsService.loadUserByUsername(email))
                .thenAnswer(invocation -> User.withUsername(email)
                        .password("{noop}" + password)
                        .roles("USER")
                        .build());

        MvcResult firstLogin = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", email)
                        .param("password", password))
                .andExpect(status().isOk())
                .andReturn();

        Cookie previousSessionCookie =
                firstLogin.getResponse().getCookie("SESSION");

        assertThat(previousSessionCookie).isNotNull();

        MvcResult secondLogin = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", email)
                        .param("password", password))
                .andExpect(status().isOk())
                .andReturn();

        Cookie newSessionCookie =
                secondLogin.getResponse().getCookie("SESSION");

        assertThat(newSessionCookie).isNotNull();
        assertThat(newSessionCookie.getValue())
                .isNotEqualTo(previousSessionCookie.getValue());

        // The previous JDBC-backed session must no longer authenticate requests.
        mockMvc.perform(get("/__session-authentication-check")
                        .cookie(previousSessionCookie))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("SESSION_EXPIRED"));

        // The new session must remain authenticated.
        mockMvc.perform(get("/__session-authentication-check")
                        .cookie(newSessionCookie))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldAllowDifferentUsersToMaintainIndependentJdbcSessions()
            throws Exception {

        String firstEmail = "jdbc-user-one@matibabu.com";
        String secondEmail = "jdbc-user-two@matibabu.com";
        String password = "test-password";

        when(userDetailsService.loadUserByUsername(firstEmail))
                .thenAnswer(invocation -> User.withUsername(firstEmail)
                        .password("{noop}" + password)
                        .roles("USER")
                        .build());

        when(userDetailsService.loadUserByUsername(secondEmail))
                .thenAnswer(invocation -> User.withUsername(secondEmail)
                        .password("{noop}" + password)
                        .roles("USER")
                        .build());

        MvcResult firstLogin = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", firstEmail)
                        .param("password", password))
                .andExpect(status().isOk())
                .andReturn();

        Cookie firstSessionCookie =
                firstLogin.getResponse().getCookie("SESSION");

        assertThat(firstSessionCookie).isNotNull();

        MvcResult secondLogin = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", secondEmail)
                        .param("password", password))
                .andExpect(status().isOk())
                .andReturn();

        Cookie secondSessionCookie =
                secondLogin.getResponse().getCookie("SESSION");

        assertThat(secondSessionCookie).isNotNull();

        assertThat(secondSessionCookie.getValue())
                .isNotEqualTo(firstSessionCookie.getValue());

        // Neither user's login should invalidate the other user's session.
        mockMvc.perform(get("/__session-authentication-check")
                        .cookie(firstSessionCookie))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/__session-authentication-check")
                        .cookie(secondSessionCookie))
                .andExpect(status().isNotFound());
    }
}