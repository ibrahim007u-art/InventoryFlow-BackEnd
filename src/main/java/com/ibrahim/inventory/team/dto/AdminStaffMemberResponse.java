package com.ibrahim.inventory.team.dto;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.UserStatus;

import java.time.LocalDateTime;

/**
 * ADMIN-facing STAFF account response.
 *
 * This DTO never represents ADMIN, OWNER or
 * PLATFORM_ADMIN accounts.
 */
public record AdminStaffMemberResponse(

        Long userId,

        String name,

        String email,

        Role role,

        UserStatus status,

        Long shopId,

        String shopName,

        Integer tokenVersion,

        Integer failedLoginAttempts,

        LocalDateTime lockedUntil,

        LocalDateTime passwordChangedAt,

        LocalDateTime lastLoginAt,

        LocalDateTime createdAt,

        LocalDateTime updatedAt
) {
}