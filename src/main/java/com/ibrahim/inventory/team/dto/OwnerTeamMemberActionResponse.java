package com.ibrahim.inventory.team.dto;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.UserStatus;

public record OwnerTeamMemberActionResponse(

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