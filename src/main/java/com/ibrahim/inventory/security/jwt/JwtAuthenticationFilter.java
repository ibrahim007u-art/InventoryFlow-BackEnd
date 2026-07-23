package com.ibrahim.inventory.security.jwt;

import com.ibrahim.inventory.security.service.AuthenticationPolicyService;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter
        extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final AppUserRepository appUserRepository;
    private final AuthenticationPolicyService
            authenticationPolicyService;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            AppUserRepository appUserRepository,
            AuthenticationPolicyService
                    authenticationPolicyService
    ) {
        this.jwtService = jwtService;
        this.appUserRepository = appUserRepository;
        this.authenticationPolicyService =
                authenticationPolicyService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        final String authHeader =
                request.getHeader("Authorization");

        if (authHeader == null
                || !authHeader.startsWith("Bearer ")) {

            filterChain.doFilter(request, response);
            return;
        }

        final String token =
                authHeader.substring(7).trim();

        if (token.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            String email =
                    jwtService.extractEmail(token);

            if (email != null
                    && SecurityContextHolder
                    .getContext()
                    .getAuthentication() == null) {

                String normalizedEmail =
                        email.trim().toLowerCase();

                AppUser user = appUserRepository
                        .findWithShopByEmail(normalizedEmail)
                        .orElse(null);

                if (user != null) {

                    authenticationPolicyService
                            .validateUserAndShop(user);

                    if (jwtService.isTokenValid(
                            token,
                            user
                    )) {
                        createAuthentication(
                                request,
                                user
                        );
                    }
                }
            }

        } catch (RuntimeException exception) {
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }

    private void createAuthentication(
            HttpServletRequest request,
            AppUser user
    ) {
        SimpleGrantedAuthority authority =
                new SimpleGrantedAuthority(
                        "ROLE_"
                                + user.getRole().name()
                );

        UsernamePasswordAuthenticationToken
                authenticationToken =
                new UsernamePasswordAuthenticationToken(
                        user.getEmail(),
                        null,
                        List.of(authority)
                );

        authenticationToken.setDetails(
                new WebAuthenticationDetailsSource()
                        .buildDetails(request)
        );

        SecurityContextHolder
                .getContext()
                .setAuthentication(
                        authenticationToken
                );
    }
}