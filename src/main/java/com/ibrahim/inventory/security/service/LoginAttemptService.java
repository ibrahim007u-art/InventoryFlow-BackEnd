package com.ibrahim.inventory.security.service;

import com.ibrahim.inventory.user.AppUser;
import com.ibrahim.inventory.user.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class LoginAttemptService {

    private final AppUserRepository appUserRepository;

    @Value("${app.security.login.max-failed-attempts}")
    private Integer maxFailedLoginAttempts;

    @Value("${app.security.login.lock-duration-minutes}")
    private Long lockDurationMinutes;

    public LoginAttemptService(
            AppUserRepository appUserRepository
    ) {
        this.appUserRepository = appUserRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailedLogin(
            Long userId,
            LocalDateTime currentTime
    ) {
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "User not found while recording login attempt"
                        )
                );

        int currentAttempts =
                user.getFailedLoginAttempts() == null
                        ? 0
                        : user.getFailedLoginAttempts();

        int updatedAttempts = currentAttempts + 1;

        user.setFailedLoginAttempts(updatedAttempts);

        if (updatedAttempts >= maxFailedLoginAttempts) {
            user.setLockedUntil(
                    currentTime.plusMinutes(lockDurationMinutes)
            );
        }

        appUserRepository.save(user);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordSuccessfulLogin(
            Long userId,
            LocalDateTime currentTime
    ) {
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "User not found while recording successful login"
                        )
                );

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(currentTime);

        appUserRepository.save(user);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void clearExpiredTemporaryLock(Long userId) {

        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "User not found while clearing temporary lock"
                        )
                );

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);

        appUserRepository.save(user);
    }
}