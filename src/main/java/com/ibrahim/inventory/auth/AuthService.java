package com.ibrahim.inventory.auth;

import com.ibrahim.inventory.auth.dto.AuthActionResponse;
import com.ibrahim.inventory.auth.dto.AuthenticatedSessionResult;
import com.ibrahim.inventory.auth.dto.LoginRequest;
import com.ibrahim.inventory.auth.dto.LoginResponse;
import com.ibrahim.inventory.auth.dto.RefreshedSessionResult;


import com.ibrahim.inventory.auth.refresh.RefreshTokenService;




import com.ibrahim.inventory.exception.InvalidCredentialsException;

import com.ibrahim.inventory.security.jwt.JwtService;
import com.ibrahim.inventory.security.service.AuthenticationPolicyService;
import com.ibrahim.inventory.security.service.LoginAttemptService;
import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import jakarta.transaction.Transactional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.ibrahim.inventory.security.demo.DemoAccountPolicy;
import java.util.Locale;



import java.time.LocalDateTime;

@Service
public class AuthService {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationPolicyService authenticationPolicyService;
    private final LoginAttemptService loginAttemptService;
    private final RefreshTokenService refreshTokenService;


    public AuthService(
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthenticationPolicyService authenticationPolicyService,
            LoginAttemptService loginAttemptService,
            RefreshTokenService refreshTokenService
    ) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationPolicyService =
                authenticationPolicyService;
        this.loginAttemptService = loginAttemptService;
        this.refreshTokenService = refreshTokenService;
    }



    @Transactional
    public AuthenticatedSessionResult login(
            LoginRequest request,
            String userAgent,
            String ipAddress
    ) {
        String normalizedEmail =
                request.getEmail()
                        .trim()
                        .toLowerCase(
                                Locale.ROOT
                        );

        AppUser user = appUserRepository
                .findWithShopByEmail(
                        normalizedEmail
                )
                .orElseThrow(
                        authenticationPolicyService
                                ::invalidCredentials
                );

        LocalDateTime currentTime =
                LocalDateTime.now();

        authenticationPolicyService
                .validateUserAndShop(user);

        rejectDemoAccountForStandardAuthentication(
                user
        );

        clearExpiredTemporaryLockIfNecessary(
                user,
                currentTime
        );

        if (authenticationPolicyService
                .isTemporarilyLocked(
                        user,
                        currentTime
                )) {

            throw authenticationPolicyService
                    .invalidCredentials();
        }

        boolean passwordMatches =
                passwordEncoder.matches(
                        request.getPassword(),
                        user.getPassword()
                );

        if (!passwordMatches) {
            loginAttemptService.recordFailedLogin(
                    user.getId(),
                    currentTime
            );

            throw authenticationPolicyService
                    .invalidCredentials();
        }

        loginAttemptService.recordSuccessfulLogin(
                user.getId(),
                currentTime
        );

        String accessToken =
                jwtService.generateToken(user);

        RefreshTokenService.IssuedRefreshToken
                issuedRefreshToken =
                refreshTokenService.issueRefreshToken(
                        user,
                        userAgent,
                        ipAddress
                );

        LoginResponse loginResponse =
                buildLoginResponse(
                        user,
                        accessToken
                );

        return new AuthenticatedSessionResult(
                loginResponse,
                issuedRefreshToken.rawToken(),
                issuedRefreshToken
                        .expiresInMilliseconds()
        );
    }

    public RefreshedSessionResult refreshSession(
            String rawRefreshToken,
            String userAgent,
            String ipAddress
    ) {
        RefreshTokenService.RotatedRefreshToken
                rotatedRefreshToken =
                refreshTokenService.rotateRefreshToken(
                        rawRefreshToken,
                        userAgent,
                        ipAddress
                );

        AppUser user =
                rotatedRefreshToken.user();

        rejectDemoAccountForStandardAuthentication(
                user
        );

        /*
         * RefreshTokenService already validates the current
         * user and Shop lifecycle before returning.
         */
        String newAccessToken =
                jwtService.generateToken(user);

        LoginResponse loginResponse =
                buildLoginResponse(
                        user,
                        newAccessToken
                );

        return new RefreshedSessionResult(
                loginResponse,
                rotatedRefreshToken.rawToken(),
                rotatedRefreshToken
                        .expiresInMilliseconds()
        );
    }

    public AuthActionResponse logout(
            String rawRefreshToken
    ) {
        /*
         * Normal logout is session-specific.
         *
         * It revokes only the refresh session represented
         * by the current browser's refresh-token cookie.
         *
         * It does not increment tokenVersion because other
         * devices must remain signed in.
         */
        refreshTokenService.revokeCurrentSession(
                rawRefreshToken
        );

        return new AuthActionResponse(
                "Logged out successfully"
        );
    }

    @Transactional
    public AuthActionResponse logoutAll() {

        AppUser authenticatedUser =
                getAuthenticatedUser();

        authenticationPolicyService
                .validateUserAndShop(
                        authenticatedUser
                );

        rejectDemoAccountForStandardAuthentication(
                authenticatedUser
        );

        /*
         * Stop all refresh sessions from producing
         * new access tokens.
         */
        refreshTokenService.revokeAllSessions(
                authenticatedUser
        );

        /*
         * Invalidate all access JWTs that were already
         * issued to this user.
         */
        int currentTokenVersion =
                authenticatedUser.getTokenVersion() == null
                        ? 0
                        : authenticatedUser.getTokenVersion();

        authenticatedUser.setTokenVersion(
                currentTokenVersion + 1
        );

        appUserRepository.save(
                authenticatedUser
        );

        return new AuthActionResponse(
                "Logged out from all devices successfully"
        );
    }

    private LoginResponse buildLoginResponse(
            AppUser user,
            String accessToken
    ) {
        return new LoginResponse(
                accessToken,
                "Bearer",
                jwtService
                        .getExpirationMilliseconds(),
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name()
        );
    }

    private void clearExpiredTemporaryLockIfNecessary(
            AppUser user,
            LocalDateTime currentTime
    ) {
        if (user.getLockedUntil() != null
                && !user.getLockedUntil()
                .isAfter(currentTime)) {

            loginAttemptService
                    .clearExpiredTemporaryLock(
                            user.getId()
                    );

            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
        }
    }

    /**
     * Demo accounts never participate in normal password,
     * refresh-token or logout-all authentication workflows.
     *
     * The generic credential error prevents account
     * enumeration through the standard login endpoint.
     */
    private void
    rejectDemoAccountForStandardAuthentication(
            AppUser user
    ) {
        if (DemoAccountPolicy
                .isDemoAccount(user)) {

            throw authenticationPolicyService
                    .invalidCredentials();
        }
    }

    private AppUser getAuthenticatedUser() {
        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication
                .isAuthenticated()) {

            throw new InvalidCredentialsException(
                    "Authenticated user not found"
            );
        }

        String authenticatedEmail =
                authentication.getName()
                        .trim()
                        .toLowerCase(
                                Locale.ROOT
                        );

        return appUserRepository
                .findWithShopByEmail(
                        authenticatedEmail
                )
                .orElseThrow(() ->
                        new InvalidCredentialsException(
                                "Authenticated user not found"
                        )
                );
    }


}