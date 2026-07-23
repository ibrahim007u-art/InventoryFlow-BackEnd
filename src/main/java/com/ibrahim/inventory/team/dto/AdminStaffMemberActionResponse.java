package com.ibrahim.inventory.team.dto;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.UserStatus;

/**
 * ADMIN-facing response for STAFF lifecycle actions.
 *
 * This response is returned after activation,
 * deactivation and reactivation.
 */
public record AdminStaffMemberActionResponse(

        Long userId,

        String name,

        String email,

        Role role,

        UserStatus previousStatus,

        UserStatus currentStatus,

        Long shopId,

        String shopName,

        Integer tokenVersion,

        String message
) {
}