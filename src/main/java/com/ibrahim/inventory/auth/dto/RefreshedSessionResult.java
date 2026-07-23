package com.ibrahim.inventory.auth.dto;

public record RefreshedSessionResult(
        LoginResponse loginResponse,
        String rawRefreshToken,
        long refreshTokenExpiresInMilliseconds
) {
}