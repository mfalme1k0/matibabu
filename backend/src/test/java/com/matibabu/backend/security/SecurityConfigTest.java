package com.matibabu.backend.security;

import com.matibabu.backend.config.CorsConfig;
import com.matibabu.backend.logging.ApplicationLogger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = SecurityConfigTest.TestController.class,
        properties = "app.cors.allowed-origins=http://localhost:3000"
)
@Import({
        SecurityConfig.class,
        CorsConfig.class,
        SecurityConfigTest.TestController.class
})
class SecurityConfigTest {

    private static final String EMAIL = "clinician@matibabu.com";
    private static final String PASSWORD = "test-password";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private ApplicationLogger applicationLogger;

    @BeforeEach
    void setUp() {
        when(userDetailsService.loadUserByUsername(EMAIL))
                .thenAnswer(invocation -> User.withUsername(EMAIL)
                        .password("{noop}" + PASSWORD)
                        .roles("USER")
                        .build());

        when(userDetailsService.loadUserByUsername("admin@matibabu.com"))
                .thenAnswer(invocation -> User.withUsername("admin@matibabu.com")
                        .password("{noop}" + PASSWORD)
                        .roles("ADMIN")
                        .build());

        when(userDetailsService.loadUserByUsername("superadmin@matibabu.com"))
                .thenAnswer(invocation -> User.withUsername("superadmin@matibabu.com")
                        .password("{noop}" + PASSWORD)
                        .roles("SUPER_ADMIN")
                        .build());
    }

    @Test
    void shouldAllowAccessToPublicEndpointWithoutAuthentication()
            throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldChangeSessionIdAfterSuccessfulAuthentication() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String originalSessionId = session.getId();

        mockMvc.perform(post("/login")
                        .session(session)
                        .with(csrf())
                        .param("email", EMAIL)
                        .param("password", PASSWORD))
                .andExpect(status().isOk());

        assertThat(session.getId()).isNotEqualTo(originalSessionId);
    }

    @Test
    void shouldRequireAuthenticationForProtectedEndpoint()
            throws Exception {
        mockMvc.perform(get("/private"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void shouldExpirePreviousSessionWhenSameAccountLogsInAgain() throws Exception {
        // First login
        MvcResult firstLogin = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", EMAIL)
                        .param("password", PASSWORD))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession previousSession =
                (MockHttpSession) firstLogin.getRequest().getSession(false);

        assertThat(previousSession).isNotNull();

        // Second login using the same account
        MvcResult secondLogin = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", EMAIL)
                        .param("password", PASSWORD))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession newSession =
                (MockHttpSession) secondLogin.getRequest().getSession(false);

        assertThat(newSession).isNotNull();
        assertThat(newSession.getId()).isNotEqualTo(previousSession.getId());

        // The previous session should now be expired.
        mockMvc.perform(get("/api/user")
                        .session(previousSession))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.error").value("SESSION_EXPIRED"))
                .andExpect(jsonPath("$.message").value(
                        "Your session has expired because your account was signed in on another device. Please log in again."
                ));

        // The newly authenticated session should remain usable.
        mockMvc.perform(get("/api/user")
                        .session(newSession))
                .andExpect(status().isOk());
    }

    @Test
    void shouldAllowDifferentUsersToMaintainIndependentSessions() throws Exception {
        // First clinician logs in.
        MvcResult firstLogin = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", EMAIL)
                        .param("password", PASSWORD))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession firstSession =
                (MockHttpSession) firstLogin.getRequest().getSession(false);

        assertThat(firstSession).isNotNull();

        // A different clinician logs in.
        MvcResult secondLogin = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "admin@matibabu.com")
                        .param("password", PASSWORD))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession secondSession =
                (MockHttpSession) secondLogin.getRequest().getSession(false);

        assertThat(secondSession).isNotNull();
        assertThat(secondSession.getId()).isNotEqualTo(firstSession.getId());

        // Both sessions should remain authenticated.
        mockMvc.perform(get("/api/user")
                        .session(firstSession))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/user")
                        .session(secondSession))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "USER")
    void shouldAllowUserToAccessUserEndpoint() throws Exception {
        mockMvc.perform(get("/api/user"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "USER")
    void shouldDenyUserAccessToAdminEndpoint() throws Exception {
        mockMvc.perform(get("/api/admin"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldAllowAdminToAccessAdminEndpoint() throws Exception {
        mockMvc.perform(get("/api/admin"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "SUPER_ADMIN")
    void shouldAllowSuperAdminToAccessAdminEndpoint() throws Exception {
        mockMvc.perform(get("/api/admin"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "USER")
    void shouldDenyUserAccessToAdminSpecificEndpoints()
            throws Exception {
        mockMvc.perform(post("/api/admin/clinicians/123/promote")
                        .with(csrf()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/medicines/123"))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAuthenticateUserWithEmailAndPassword()
            throws Exception {
        mockMvc.perform(post("/login")
                        .param("email", EMAIL)
                        .param("password", PASSWORD)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(request().sessionAttribute(
                        "SPRING_SECURITY_CONTEXT",
                        org.hamcrest.Matchers.notNullValue()
                ));

        verify(userDetailsService).loadUserByUsername(EMAIL);
    }

    @Test
    void shouldRejectInvalidLoginCredentials() throws Exception {
        mockMvc.perform(post("/login")
                        .param("email", EMAIL)
                        .param("password", "incorrect-password")
                        .with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "USER")
    void shouldRejectPostRequestWithoutCsrfToken() throws Exception {
        mockMvc.perform(post("/api/user"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "USER")
    void shouldAllowPostRequestWithValidCsrfToken() throws Exception {
        mockMvc.perform(post("/api/user")
                        .with(csrf()))
                .andExpect(status().isOk());
    }

    @Test
    void shouldInvalidateSessionOnLogout() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/logout")
                        .session(session)
                        .with(user(EMAIL).roles("USER"))
                        .with(csrf()))
                .andExpect(status().isOk());

        assertTrue(session.isInvalid());
    }

    @Test
    void shouldRejectLogoutWithoutCsrfToken() throws Exception {
        mockMvc.perform(post("/logout")
                        .with(user(EMAIL).roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldNotAuthenticateUsingHttpBasic() throws Exception {
        mockMvc.perform(get("/private")
                        .with(httpBasic(EMAIL, PASSWORD)))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void shouldEncodeAndVerifyPasswords() {
        String encodedPassword = passwordEncoder.encode(PASSWORD);

        assertNotEquals(PASSWORD, encodedPassword);
        assertTrue(passwordEncoder.matches(PASSWORD, encodedPassword));
        assertFalse(passwordEncoder.matches("wrong-password", encodedPassword));
    }

    @Test
    void shouldAllowCorsRequestsFromConfiguredOrigin() throws Exception {
        mockMvc.perform(options("/api/user")
                        .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD,
                                HttpMethod.POST.name()))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
                        "http://localhost:3000"
                ));
    }

    @RestController
    static class TestController {

        @GetMapping("/")
        String publicEndpoint() {
            return "Public";
        }

        @GetMapping("/private")
        String protectedEndpoint() {
            return "Protected";
        }

        @GetMapping("/api/user")
        String userEndpoint() {
            return "User";
        }

        @PostMapping("/api/user")
        String userPostEndpoint() {
            return "User POST";
        }

        @GetMapping("/api/admin")
        String adminEndpoint() {
            return "Admin";
        }

        @PostMapping("/api/admin/clinicians/{id}/promote")
        String promoteClinician() {
            return "Promoted";
        }

        @GetMapping("/api/admin/medicines/{id}")
        String adminMedicineEndpoint() {
            return "Medicine";
        }
    }
}