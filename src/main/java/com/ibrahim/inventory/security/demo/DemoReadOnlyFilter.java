package com.ibrahim.inventory.security.demo;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.exception.ApiErrorResponse;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Locale;
import java.util.Set;

/**
 * Enforces permanent read-only access for public-demo
 * accounts and public-demo Shops.
 *
 * The filter executes after JWT authentication so the
 * authenticated email can be resolved to the authoritative
 * AppUser and Shop records.
 *
 * Safe operations:
 * - GET
 * - HEAD
 * - OPTIONS
 * - POST /api/auth/logout
 *
 * Every other authenticated request is rejected when:
 * - AppUser.demo is true, or
 * - AppUser.shop.demo is true
 */
@Component
public class DemoReadOnlyFilter
        extends OncePerRequestFilter {

    private static final Set<String> SAFE_METHODS =
            Set.of(
                    "GET",
                    "HEAD",
                    "OPTIONS"
            );

    private static final String LOGOUT_ENDPOINT =
            "/api/auth/logout";

    private static final String READ_ONLY_MESSAGE =
            "Public demo access is read-only. Changes are not allowed.";

    private static final String
            PUBLIC_DEMO_SESSION_PATH =
            "/api/public/demo/session";

    private static final ObjectMapper OBJECT_MAPPER =
            new ObjectMapper()
                    .registerModule(
                            new JavaTimeModule()
                    )
                    .disable(
                            SerializationFeature
                                    .WRITE_DATES_AS_TIMESTAMPS
                    );

    private final AppUserRepository
            appUserRepository;

    public DemoReadOnlyFilter(
            AppUserRepository appUserRepository
    ) {
        this.appUserRepository =
                appUserRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        /*
         * Read-only requests do not require an additional
         * database lookup.
         */
        if (isSafeMethod(request)
                || isLogoutRequest(request)) {

            filterChain.doFilter(
                    request,
                    response
            );

            return;
        }

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        /*
         * Anonymous public requests remain under the
         * normal SecurityConfig authorization rules.
         *
         * This allows existing public authentication,
         * onboarding and invitation APIs to continue
         * operating without interference.
         */
        if (!hasAuthenticatedUser(
                authentication
        )) {
            filterChain.doFilter(
                    request,
                    response
            );

            return;
        }

        String normalizedEmail =
                normalizeEmail(
                        authentication.getName()
                );

        /*
         * The current JWT filter always creates the
         * authentication using the user's email.
         *
         * This defensive branch avoids changing normal
         * behaviour if another authentication mechanism
         * is introduced later.
         */
        if (normalizedEmail == null) {
            filterChain.doFilter(
                    request,
                    response
            );

            return;
        }

        AppUser currentUser =
                appUserRepository
                        .findWithShopByEmail(
                                normalizedEmail
                        )
                        .orElse(null);

        /*
         * The JWT filter already requires the user to
         * exist before authentication is established.
         *
         * Missing users therefore continue into the
         * normal security chain, which will apply its
         * existing authentication policy.
         */
        if (currentUser == null
                || !isDemoContext(
                currentUser
        )) {
            filterChain.doFilter(
                    request,
                    response
            );

            return;
        }

        writeReadOnlyResponse(
                request,
                response
        );
    }

    private boolean isSafeMethod(
            HttpServletRequest request
    ) {
        String method =
                request.getMethod();

        if (method == null) {
            return false;
        }

        return SAFE_METHODS.contains(
                method.toUpperCase(
                        Locale.ROOT
                )
        );
    }

    private boolean isLogoutRequest(
            HttpServletRequest request
    ) {
        if (!"POST".equalsIgnoreCase(
                request.getMethod()
        )) {
            return false;
        }

        return LOGOUT_ENDPOINT.equals(
                resolveApplicationPath(
                        request
                )
        );
    }

    private String resolveApplicationPath(
            HttpServletRequest request
    ) {
        String requestUri =
                request.getRequestURI();

        String contextPath =
                request.getContextPath();

        if (requestUri == null) {
            return "";
        }

        if (contextPath != null
                && !contextPath.isBlank()
                && requestUri.startsWith(
                contextPath
        )) {
            return requestUri.substring(
                    contextPath.length()
            );
        }

        return requestUri;
    }

    private boolean hasAuthenticatedUser(
            Authentication authentication
    ) {
        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication
                instanceof AnonymousAuthenticationToken);
    }

    private String normalizeEmail(
            String email
    ) {
        if (email == null
                || email.isBlank()) {

            return null;
        }

        return email
                .trim()
                .toLowerCase(
                        Locale.ROOT
                );
    }

    private boolean isDemoContext(
            AppUser user
    ) {
        if (user.isDemo()) {
            return true;
        }

        Shop shop =
                user.getShop();

        return shop != null
                && shop.isDemo();
    }

    private void writeReadOnlyResponse(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {

        ApiErrorResponse errorResponse =
                new ApiErrorResponse(
                        LocalDateTime.now(),
                        HttpServletResponse
                                .SC_FORBIDDEN,
                        "Forbidden",
                        READ_ONLY_MESSAGE,
                        request.getRequestURI(),
                        new HashMap<>()
                );

        response.setStatus(
                HttpServletResponse
                        .SC_FORBIDDEN
        );

        response.setContentType(
                MediaType.APPLICATION_JSON_VALUE
        );

        response.setCharacterEncoding(
                StandardCharsets
                        .UTF_8
                        .name()
        );

        OBJECT_MAPPER.writeValue(
                response.getWriter(),
                errorResponse
        );
    }

    /**
     * The demo-session endpoint must remain callable even
     * when an existing demo access token is present.
     *
     * This supports safe Shop/role switching. The endpoint
     * itself creates no persistent session and performs no
     * business-data mutation.
     */
    @Override
    protected boolean shouldNotFilter(
            HttpServletRequest request
    ) {
        if (!"POST".equalsIgnoreCase(
                request.getMethod()
        )) {
            return false;
        }

        String requestUri =
                request.getRequestURI();

        String contextPath =
                request.getContextPath();

        String applicationPath =
                requestUri;

        if (contextPath != null
                && !contextPath.isBlank()
                && requestUri.startsWith(
                contextPath
        )) {

            applicationPath =
                    requestUri.substring(
                            contextPath.length()
                    );
        }

        return PUBLIC_DEMO_SESSION_PATH
                .equals(applicationPath);
    }


}