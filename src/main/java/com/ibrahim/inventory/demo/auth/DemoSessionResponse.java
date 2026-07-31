package com.ibrahim.inventory.demo.auth;

import java.time.Instant;

public record DemoSessionResponse(

        String accessToken,

        String tokenType,

        String sessionType,

        long expiresInMilliseconds,

        Instant issuedAt,

        Instant expiresAt,

        Long userId,

        String name,

        String email,

        String role,

        Long shopId,

        String shopName,

        String shopCode,

        boolean demo,

        boolean readOnly,

        boolean refreshable
) {
}