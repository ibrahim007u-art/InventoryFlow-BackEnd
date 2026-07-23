package com.ibrahim.inventory.auth;

import com.ibrahim.inventory.auth.dto.AuthActionResponse;
import com.ibrahim.inventory.auth.dto.AuthenticatedSessionResult;
import com.ibrahim.inventory.auth.dto.ForgotPasswordRequest;
import com.ibrahim.inventory.auth.dto.ForgotPasswordResponse;
import com.ibrahim.inventory.auth.dto.LoginRequest;
import com.ibrahim.inventory.auth.dto.LoginResponse;
import com.ibrahim.inventory.auth.dto.RefreshedSessionResult;


import com.ibrahim.inventory.auth.dto.ResetPasswordRequest;
import com.ibrahim.inventory.auth.dto.ResetPasswordResponse;
import com.ibrahim.inventory.auth.passwordreset.PasswordResetService;
import com.ibrahim.inventory.exception.RefreshTokenException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;

import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String REFRESH_COOKIE_NAME =
            "refreshToken";

    private static final String INVALID_REFRESH_MESSAGE =
            "Invalid or expired refresh token";

    private final AuthService authService;
    private final PasswordResetService passwordResetService;

    public AuthController(
            AuthService authService,
            PasswordResetService passwordResetService
    ) {
        this.authService = authService;
        this.passwordResetService =
                passwordResetService;
    }



    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        AuthenticatedSessionResult result =
                authService.login(
                        request,
                        httpRequest.getHeader("User-Agent"),
                        extractClientIp(httpRequest)
                );

        addRefreshCookie(
                httpResponse,
                result.rawRefreshToken(),
                result.refreshTokenExpiresInMilliseconds()
        );

        return ResponseEntity.ok(
                result.loginResponse()
        );
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(
            @CookieValue(
                    name = REFRESH_COOKIE_NAME,
                    required = false
            )
            String rawRefreshToken,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        if (rawRefreshToken == null
                || rawRefreshToken.isBlank()) {

            throw new RefreshTokenException(
                    INVALID_REFRESH_MESSAGE
            );
        }

        RefreshedSessionResult result =
                authService.refreshSession(
                        rawRefreshToken,
                        httpRequest.getHeader("User-Agent"),
                        extractClientIp(httpRequest)
                );

        addRefreshCookie(
                httpResponse,
                result.rawRefreshToken(),
                result.refreshTokenExpiresInMilliseconds()
        );

        return ResponseEntity.ok(
                result.loginResponse()
        );
    }

    @PostMapping("/logout")
    public ResponseEntity<AuthActionResponse> logout(
            @CookieValue(
                    name = REFRESH_COOKIE_NAME,
                    required = false
            )
            String rawRefreshToken,
            HttpServletResponse httpResponse
    ) {
        AuthActionResponse response =
                authService.logout(
                        rawRefreshToken
                );

        clearRefreshCookie(httpResponse);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout-all")
    public ResponseEntity<AuthActionResponse> logoutAll(
            HttpServletResponse httpResponse
    ) {
        AuthActionResponse response =
                authService.logoutAll();

        clearRefreshCookie(httpResponse);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ForgotPasswordResponse>
    forgotPassword(
            @Valid @RequestBody
            ForgotPasswordRequest request
    ) {
        ForgotPasswordResponse response =
                passwordResetService
                        .forgotPassword(request);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ResetPasswordResponse>
    resetPassword(
            @Valid @RequestBody
            ResetPasswordRequest request
    ) {
        ResetPasswordResponse response =
                passwordResetService
                        .resetPassword(request);

        return ResponseEntity.ok(response);
    }

    private void addRefreshCookie(
            HttpServletResponse response,
            String rawRefreshToken,
            long expirationMilliseconds
    ) {
        ResponseCookie refreshCookie =
                ResponseCookie
                        .from(
                                REFRESH_COOKIE_NAME,
                                rawRefreshToken
                        )
                        .httpOnly(true)
                        .secure(false)
                        .sameSite("Lax")
                        .path("/api/auth")
                        .maxAge(
                                Duration.ofMillis(
                                        expirationMilliseconds
                                )
                        )
                        .build();

        response.addHeader(
                HttpHeaders.SET_COOKIE,
                refreshCookie.toString()
        );
    }

    private void clearRefreshCookie(
            HttpServletResponse response
    ) {
        ResponseCookie clearedCookie =
                ResponseCookie
                        .from(
                                REFRESH_COOKIE_NAME,
                                ""
                        )
                        .httpOnly(true)
                        .secure(false)
                        .sameSite("Lax")
                        .path("/api/auth")
                        .maxAge(Duration.ZERO)
                        .build();

        response.addHeader(
                HttpHeaders.SET_COOKIE,
                clearedCookie.toString()
        );
    }

    private String extractClientIp(
            HttpServletRequest request
    ) {
        String forwardedFor =
                request.getHeader(
                        "X-Forwarded-For"
                );

        if (forwardedFor != null
                && !forwardedFor.isBlank()) {

            String firstAddress =
                    forwardedFor.split(",")[0]
                            .trim();

            if (!firstAddress.isBlank()) {
                return firstAddress;
            }
        }

        return request.getRemoteAddr();
    }
}