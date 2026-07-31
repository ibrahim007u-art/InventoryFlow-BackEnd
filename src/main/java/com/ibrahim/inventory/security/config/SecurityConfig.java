package com.ibrahim.inventory.security.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.ibrahim.inventory.exception.ApiErrorResponse;
import com.ibrahim.inventory.security.demo.DemoReadOnlyFilter;
import com.ibrahim.inventory.security.jwt.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter
            jwtAuthenticationFilter;

    private final DemoReadOnlyFilter
            demoReadOnlyFilter;
    @Value("${app.cors.allowed-origins}")
    private String allowedOrigins;

    /*
     * ObjectMapper is created here for writing
     * professional JSON responses for 401 and 403 errors.
     */
    private final ObjectMapper objectMapper =
            new ObjectMapper()
                    .registerModule(
                            new JavaTimeModule()
                    )
                    .disable(
                            SerializationFeature
                                    .WRITE_DATES_AS_TIMESTAMPS
                    );

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        http
                .cors(Customizer.withDefaults())

                /*
                 * This backend uses stateless JWT authentication.
                 */
                .csrf(csrf -> csrf.disable())

                .formLogin(form -> form.disable())

                .httpBasic(basic -> basic.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                /*
                 * Professional JSON responses for
                 * authentication and authorization failures.
                 */
                .exceptionHandling(exception -> exception

                        /*
                         * 401 Unauthorized:
                         * - missing JWT
                         * - invalid JWT
                         * - expired JWT
                         * - revoked JWT
                         */
                        .authenticationEntryPoint(
                                (
                                        request,
                                        response,
                                        authenticationException
                                ) -> {

                                    ApiErrorResponse errorResponse =
                                            new ApiErrorResponse(
                                                    LocalDateTime.now(),
                                                    HttpServletResponse
                                                            .SC_UNAUTHORIZED,
                                                    "Unauthorized",
                                                    "Unauthorized",
                                                    request.getRequestURI(),
                                                    new HashMap<>()
                                            );

                                    response.setStatus(
                                            HttpServletResponse
                                                    .SC_UNAUTHORIZED
                                    );

                                    response.setContentType(
                                            "application/json"
                                    );

                                    response.setCharacterEncoding(
                                            "UTF-8"
                                    );

                                    objectMapper.writeValue(
                                            response.getWriter(),
                                            errorResponse
                                    );
                                }
                        )

                        /*
                         * 403 Forbidden:
                         * valid JWT, but role is not allowed.
                         */
                        .accessDeniedHandler(
                                (
                                        request,
                                        response,
                                        accessDeniedException
                                ) -> {

                                    ApiErrorResponse errorResponse =
                                            new ApiErrorResponse(
                                                    LocalDateTime.now(),
                                                    HttpServletResponse
                                                            .SC_FORBIDDEN,
                                                    "Forbidden",
                                                    "Access denied",
                                                    request.getRequestURI(),
                                                    new HashMap<>()
                                            );

                                    response.setStatus(
                                            HttpServletResponse
                                                    .SC_FORBIDDEN
                                    );

                                    response.setContentType(
                                            "application/json"
                                    );

                                    response.setCharacterEncoding(
                                            "UTF-8"
                                    );

                                    objectMapper.writeValue(
                                            response.getWriter(),
                                            errorResponse
                                    );
                                }
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        /*
                         * Browser CORS preflight requests.
                         */
                        .requestMatchers(
                                HttpMethod.OPTIONS,
                                "/**"
                        )
                        .permitAll()

                                /*
                                 * Public read-only demo-session API.
                                 *
                                 * This endpoint issues only a 45-minute access JWT.
                                 * It does not issue a refresh token or cookie.
                                 */
                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/public/demo/session"
                                )
                                .permitAll()

                        /*
                         * Public authentication APIs.
                         */
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/login"
                        )
                        .permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/refresh"
                        )
                        .permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/logout"
                        )
                        .permitAll()

                        /*
                         * Public forgot-password and reset-password APIs.
                         */
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/forgot-password"
                        )
                        .permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/reset-password"
                        )
                        .permitAll()

                        /*
                         * Public Shop-owner registration request.
                         */
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/public/owner-onboarding/requests"
                        )
                        .permitAll()

                        /*
                         * Public OWNER invitation validation.
                         *
                         * Used when the owner opens the setup link.
                         */
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/public/owner-invitations/validate"
                        )
                        .permitAll()

                        /*
                         * Public OWNER invitation acceptance.
                         *
                         * Used when the owner creates the account password.
                         */
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/public/owner-invitations/accept"
                        )
                        .permitAll()

                        /*
                         * Public ADMIN/STAFF team invitation validation.
                         *
                         * Used when an invitee opens the secure invitation link.
                         */
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/public/team-invitations/validate"
                        )
                        .permitAll()

                        /*
                         * Public ADMIN/STAFF team invitation acceptance.
                         *
                         * Creates a PENDING_ACTIVATION account from a valid
                         * single-use invitation token.
                         */
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/public/team-invitations/accept"
                        )
                        .permitAll()

                        /*
                         * Public ADMIN/STAFF team invitation decline.
                         *
                         * Allows an invitee to reject a valid unused
                         * invitation without creating an account.
                         */
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/public/team-invitations/decline"
                        )
                        .permitAll()


                        /*
                         * PLATFORM_ADMIN-only management APIs.
                         *
                         * Includes:
                         * - owner onboarding review
                         * - approval and rejection
                         * - invitation management
                         * - Shop activation
                         */
                        .requestMatchers(
                                "/api/platform",
                                "/api/platform/**"
                        )
                        .hasRole("PLATFORM_ADMIN")

                        /*
                         * OWNER-only team-member read APIs.
                         *
                         * The controller and service expose only ADMIN and
                         * STAFF accounts from the authenticated OWNER's Shop.
                         */
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/owner/team/members",
                                "/api/owner/team/members/**"
                        )
                        .hasRole("OWNER")

                        /*
                         * OWNER-only team-member lifecycle APIs.
                         *
                         * Includes activation, deactivation and reactivation
                         * for ADMIN and STAFF accounts in the OWNER's Shop.
                         */
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/owner/team/members/*/activate",
                                "/api/owner/team/members/*/deactivate",
                                "/api/owner/team/members/*/reactivate"
                        )
                        .hasRole("OWNER")

                        /*
                         * ADMIN-only STAFF invitation read APIs.
                         *
                         * Includes:
                         * - invitation listing
                         * - status filtering
                         * - invitation summary
                         * - invitation detail
                         *
                         * The service returns only STAFF invitations belonging
                         * to the authenticated ADMIN's Shop.
                         */
                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/admin/team/invitations",
                                        "/api/admin/team/invitations/**"
                                )
                                .hasRole("ADMIN")

/*
 * ADMIN-only STAFF invitation creation API.
 *
 * The authenticated ADMIN may invite only STAFF
 * users into the ADMIN's authoritative Shop.
 */
                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/admin/team/invitations"
                                )
                                .hasRole("ADMIN")

/*
 * ADMIN-only STAFF invitation action APIs.
 *
 * Includes secure token rotation during resend and
 * token invalidation during cancellation.
 */
                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/admin/team/invitations/*/resend",
                                        "/api/admin/team/invitations/*/cancel"
                                )
                                .hasRole("ADMIN")
                                /*
                                 * ADMIN-only STAFF member read APIs.
                                 *
                                 * Includes:
                                 * - STAFF account listing
                                 * - optional account-status filtering
                                 * - STAFF account detail
                                 *
                                 * The service and repository enforce the authenticated
                                 * ADMIN's Shop and Role.STAFF boundary.
                                 */
                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/admin/team/members",
                                        "/api/admin/team/members/**"
                                )
                                .hasRole("ADMIN")

                                /*
                                 * ADMIN-only STAFF member lifecycle APIs.
                                 *
                                 * Includes:
                                 * - PENDING_ACTIVATION to ACTIVE
                                 * - ACTIVE or LOCKED to INACTIVE
                                 * - INACTIVE to ACTIVE
                                 *
                                 * Deactivation and reactivation increment tokenVersion
                                 * so previously issued sessions become invalid.
                                 */
                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/admin/team/members/*/activate",
                                        "/api/admin/team/members/*/deactivate",
                                        "/api/admin/team/members/*/reactivate"
                                )
                                .hasRole("ADMIN")





                        /*
                         * Current authenticated-user API.
                         *
                         * Every authenticated role may view
                         * its own account information.
                         */
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/users/me"
                        )
                        .hasAnyRole(
                                "PLATFORM_ADMIN",
                                "OWNER",
                                "ADMIN",
                                "STAFF"
                        )

                                /*
                                 * Authoritative current-Shop verification endpoint.
                                 *
                                 * Only tenant roles have a Shop context.
                                 * PLATFORM_ADMIN is intentionally excluded.
                                 */
                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/users/current-shop"
                                )
                                .hasAnyRole(
                                        "OWNER",
                                        "ADMIN",
                                        "STAFF"
                                )

                        /*
                         * Every authenticated role may
                         * change its own password.
                         */
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/users/change-password"
                        )
                        .hasAnyRole(
                                "PLATFORM_ADMIN",
                                "OWNER",
                                "ADMIN",
                                "STAFF"
                        )

                        /*
                         * Read-only category access.
                         */
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/categories",
                                "/api/categories/**"
                        )
                        .hasAnyRole(
                                "ADMIN",
                                "STAFF"
                        )

                        /*
                         * Read-only supplier access.
                         */
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/suppliers",
                                "/api/suppliers/**"
                        )
                        .hasAnyRole(
                                "ADMIN",
                                "STAFF"
                        )

                        /*
                         * Read-only product access.
                         */
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/products",
                                "/api/products/**"
                        )
                        .hasAnyRole(
                                "ADMIN",
                                "STAFF"
                        )

                        /*
                         * Read-only inventory access.
                         */
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/inventory",
                                "/api/inventory/**"
                        )
                        .hasAnyRole(
                                "ADMIN",
                                "STAFF"
                        )

                        /*
                         * Read-only stock-movement access.
                         */
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/stock-movements",
                                "/api/stock-movements/**"
                        )
                        .hasAnyRole(
                                "ADMIN",
                                "STAFF"
                        )

                        /*
                         * Dashboard access.
                         */
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/dashboard",
                                "/api/dashboard/**"
                        )
                        .hasAnyRole(
                                "ADMIN",
                                "STAFF"
                        )

                        /*
                         * Sales and invoice read access.
                         */
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/sales",
                                "/api/sales/**"
                        )
                        .hasAnyRole(
                                "ADMIN",
                                "STAFF"
                        )

                        /*
                         * Sales billing access.
                         */
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/sales",
                                "/api/sales/**"
                        )
                        .hasAnyRole(
                                "ADMIN",
                                "STAFF"
                        )

                        /*
                         * ADMIN-only category management.
                         */
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/categories",
                                "/api/categories/**"
                        )
                        .hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/categories",
                                "/api/categories/**"
                        )
                        .hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/categories",
                                "/api/categories/**"
                        )
                        .hasRole("ADMIN")

                        /*
                         * ADMIN-only supplier management.
                         */
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/suppliers",
                                "/api/suppliers/**"
                        )
                        .hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/suppliers",
                                "/api/suppliers/**"
                        )
                        .hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/suppliers",
                                "/api/suppliers/**"
                        )
                        .hasRole("ADMIN")

                        /*
                         * ADMIN-only product management.
                         */
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/products",
                                "/api/products/**"
                        )
                        .hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/products",
                                "/api/products/**"
                        )
                        .hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/products",
                                "/api/products/**"
                        )
                        .hasRole("ADMIN")

                        /*
                         * ADMIN-only inventory stock changes.
                         */
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/inventory",
                                "/api/inventory/**"
                        )
                        .hasRole("ADMIN")

                        /*
                         * Every unmatched request requires
                         * a valid authenticated user.
                         */
                        .anyRequest()
                        .authenticated()
                )

                /*
                 * Validate JWT before Spring Security's
                 * username/password filter.
                 */
                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                )

                .addFilterAfter(
                        demoReadOnlyFilter,
                        JwtAuthenticationFilter.class
                );

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource
    corsConfigurationSource() {

        CorsConfiguration configuration =
                new CorsConfiguration();

        List<String> configuredOrigins =
                Arrays.stream(
                                allowedOrigins.split(",")
                        )
                        .map(String::trim)
                        .filter(origin ->
                                !origin.isBlank()
                        )
                        .distinct()
                        .toList();

        if (configuredOrigins.isEmpty()) {
            throw new IllegalStateException(
                    "At least one CORS allowed origin must be configured"
            );
        }

        if (configuredOrigins.contains("*")) {
            throw new IllegalStateException(
                    "Wildcard CORS origin is not allowed when credentials are enabled"
            );
        }

        configuration.setAllowedOrigins(
                configuredOrigins
        );

        configuration.setAllowedMethods(
                List.of(
                        "GET",
                        "POST",
                        "PUT",
                        "DELETE",
                        "OPTIONS"
                )
        );

        configuration.setAllowedHeaders(
                List.of(
                        "Authorization",
                        "Content-Type"
                )
        );

        configuration.setExposedHeaders(
                List.of(
                        "Authorization"
                )
        );

        /*
         * Required because refresh tokens use
         * an HttpOnly cookie.
         */
        configuration.setAllowCredentials(
                true
        );

        configuration.setMaxAge(
                3600L
        );

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/**",
                configuration
        );

        return source;
    }
}