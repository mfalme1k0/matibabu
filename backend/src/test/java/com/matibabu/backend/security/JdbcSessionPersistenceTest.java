package com.matibabu.backend.security;

import com.matibabu.backend.security.entity.Clinician;
import com.matibabu.backend.security.entity.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.session.Session;
import org.springframework.session.SessionRepository;
import org.springframework.session.jdbc.JdbcIndexedSessionRepository;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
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
}