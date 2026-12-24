package com.matibabu.backend.security;

import com.matibabu.backend.logging.ApplicationLogger;
import com.matibabu.backend.logging.LogLevel;
import com.matibabu.backend.logging.events.LoginEvent;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

@Configuration
@ConditionalOnProperty(
        name = "app.security.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class SecurityConfig {

    private final ApplicationLogger applicationLogger;

    public SecurityConfig(ApplicationLogger applicationLogger) {
        this.applicationLogger = applicationLogger;
    }

    // URLs that don't require login
    private static final String[] PUBLIC_ENDPOINTS = {
            "/",
            "/auth/register",
            "/csrf",
            "/login",
            // Swagger UI + OpenAPI (curated static spec + springdoc endpoints)
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/v3/api-docs",
            "/v3/api-docs/**",
            "/openapi.yaml",
            "/openapi.json",
            "/swagger-csrf-helper.js"
    };

    // URLs accessible to Users after login
    private static final String[] USER_ENDPOINTS = { "/api/user" };

    // URLs accessible to Admins after login
    private static final String[] ADMIN_ENDPOINTS = {
            "/api/admin",
            "/api/admin/clinicians/*/promote",
            "/api/admin/medicines/**" };

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // Uses the CorsConfigurationSource bean from CorsConfig.
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                )
                .authorizeHttpRequests(authorizeRequests -> authorizeRequests
                        .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                        .requestMatchers(ADMIN_ENDPOINTS).hasAnyRole("ADMIN", "SUPER_ADMIN")
                        .requestMatchers(USER_ENDPOINTS).hasAnyRole("USER", "ADMIN", "SUPER_ADMIN")
                        .anyRequest().authenticated()
                )
                // Handled automatically by Spring Security
                .formLogin(formLogin -> formLogin
                        .loginProcessingUrl("/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .successHandler((request, response, authentication) -> {
                            applicationLogger.log(
                                    LoginEvent.LOGIN_SUCCESS,
                                    LogLevel.INFO
                            );

                            response.setStatus(HttpServletResponse.SC_OK);
                        })
                        .failureHandler((request, response, exception) -> {
                            applicationLogger.log(
                                    LoginEvent.LOGIN_FAILED,
                                    LogLevel.WARN
                            );

                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                        })
                )
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler((request, response, authentication) -> {
                            applicationLogger.log(
                                    LoginEvent.LOGOUT_SUCCESS,
                                    LogLevel.INFO
                            );

                            response.setStatus(HttpServletResponse.SC_OK);
                        })
                )
                .sessionManagement(session -> session
                        .maximumSessions(1)
                        .maxSessionsPreventsLogin(false)
                        .expiredSessionStrategy(event -> {
                            HttpServletResponse response = event.getResponse();

                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType("application/json");
                            response.getWriter().write("""
                                {
                                    "error": "SESSION_EXPIRED",
                                    "message": "Your session has expired because your account was signed in on another device. Please log in again."
                                }
                                """
                            );
                        })
                );

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}