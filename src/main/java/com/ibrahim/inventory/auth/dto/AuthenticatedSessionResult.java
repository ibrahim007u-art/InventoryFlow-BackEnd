package com.ibrahim.inventory.auth.dto;

public record AuthenticatedSessionResult(
        LoginResponse loginResponse,
        String rawRefreshToken,
        long refreshTokenExpiresInMilliseconds
) {
}