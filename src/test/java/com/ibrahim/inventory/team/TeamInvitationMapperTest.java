package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.ShopStatus;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.team.dto.TeamInvitationActionResponse;
import com.ibrahim.inventory.team.dto.TeamInvitationResponse;
import com.ibrahim.inventory.user.AppUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TeamInvitationMapperTest {

    private TeamInvitationMapper mapper;

    @BeforeEach
    void setUp() {
        mapper =
                new TeamInvitationMapper();
    }

    @Test
    void pendingInvitationShouldMapWithoutCreatedUser() {

        Shop shop =
                createShop();

        AppUser owner =
                createUser(
                        1L,
                        "JavaIbu",
                        "owner@example.com",
                        Role.OWNER,
                        UserStatus.ACTIVE,
                        shop
                );

        TeamInvitation invitation =
                createPendingInvitation(
                        shop,
                        owner
                );

        TeamInvitationResponse response =
                mapper.toResponse(invitation);

        assertEquals(
                100L,
                response.id()
        );

        assertEquals(
                10L,
                response.shopId()
        );

        assertEquals(
                "JavaShop",
                response.shopName()
        );

        assertEquals(
                "Rahman",
                response.invitedName()
        );

        assertEquals(
                "rahman@example.com",
                response.invitedEmail()
        );

        assertEquals(
                Role.ADMIN,
                response.invitedRole()
        );

        assertEquals(
                TeamInvitationStatus.PENDING,
                response.status()
        );

        assertEquals(
                owner.getId(),
                response.invitedByUserId()
        );

        assertEquals(
                owner.getName(),
                response.invitedByName()
        );

        assertNull(
                response.createdUserId()
        );

        assertNull(
                response.createdUserName()
        );

        assertNull(
                response.createdUserStatus()
        );
    }

    @Test
    void acceptedInvitationShouldMapCreatedUser() {

        Shop shop =
                createShop();

        AppUser owner =
                createUser(
                        1L,
                        "JavaIbu",
                        "owner@example.com",
                        Role.OWNER,
                        UserStatus.ACTIVE,
                        shop
                );

        AppUser createdAdmin =
                createUser(
                        2L,
                        "Rahman",
                        "rahman@example.com",
                        Role.ADMIN,
                        UserStatus.PENDING_ACTIVATION,
                        shop
                );

        TeamInvitation invitation =
                createPendingInvitation(
                        shop,
                        owner
                );

        invitation.setStatus(
                TeamInvitationStatus.ACCEPTED
        );

        invitation.setCreatedUser(
                createdAdmin
        );

        invitation.setAcceptedAt(
                LocalDateTime.now()
        );

        TeamInvitationResponse response =
                mapper.toResponse(invitation);

        assertEquals(
                createdAdmin.getId(),
                response.createdUserId()
        );

        assertEquals(
                createdAdmin.getName(),
                response.createdUserName()
        );

        assertEquals(
                createdAdmin.getEmail(),
                response.createdUserEmail()
        );

        assertEquals(
                Role.ADMIN,
                response.createdUserRole()
        );

        assertEquals(
                UserStatus.PENDING_ACTIVATION,
                response.createdUserStatus()
        );
    }

    @Test
    void actionResponseShouldContainCompactInvitationData() {

        Shop shop =
                createShop();

        AppUser owner =
                createUser(
                        1L,
                        "JavaIbu",
                        "owner@example.com",
                        Role.OWNER,
                        UserStatus.ACTIVE,
                        shop
                );

        TeamInvitation invitation =
                createPendingInvitation(
                        shop,
                        owner
                );

        TeamInvitationActionResponse response =
                mapper.toActionResponse(
                        invitation,
                        "ADMIN invitation sent successfully."
                );

        assertEquals(
                invitation.getId(),
                response.invitationId()
        );

        assertEquals(
                shop.getId(),
                response.shopId()
        );

        assertEquals(
                shop.getName(),
                response.shopName()
        );

        assertEquals(
                Role.ADMIN,
                response.invitedRole()
        );

        assertEquals(
                TeamInvitationStatus.PENDING,
                response.status()
        );

        assertEquals(
                "ADMIN invitation sent successfully.",
                response.message()
        );
    }

    @Test
    void nullInvitationShouldReturnNull() {

        assertNull(
                mapper.toResponse(null)
        );

        assertNull(
                mapper.toActionResponse(
                        null,
                        "Message"
                )
        );
    }

    private TeamInvitation createPendingInvitation(
            Shop shop,
            AppUser invitedByUser
    ) {
        TeamInvitation invitation =
                new TeamInvitation();

        invitation.setId(100L);
        invitation.setShop(shop);
        invitation.setInvitedName(
                "Rahman"
        );
        invitation.setInvitedEmail(
                "rahman@example.com"
        );
        invitation.setInvitedRole(
                Role.ADMIN
        );
        invitation.setTokenHash(
                "a".repeat(64)
        );
        invitation.setStatus(
                TeamInvitationStatus.PENDING
        );
        invitation.setInvitedByUser(
                invitedByUser
        );
        invitation.setMessage(
                "Welcome to JavaShop"
        );
        invitation.setExpiresAt(
                LocalDateTime.now()
                        .plusHours(72)
        );

        return invitation;
    }

    private Shop createShop() {

        Shop shop =
                new Shop();

        shop.setId(10L);
        shop.setName(
                "JavaShop"
        );
        shop.setStatus(
                ShopStatus.TRIAL
        );

        return shop;
    }

    private AppUser createUser(
            Long id,
            String name,
            String email,
            Role role,
            UserStatus status,
            Shop shop
    ) {
        AppUser user =
                new AppUser();

        user.setId(id);
        user.setName(name);
        user.setEmail(email);
        user.setRole(role);
        user.setStatus(status);
        user.setShop(shop);
        user.setTokenVersion(0);
        user.setFailedLoginAttempts(0);

        return user;
    }
}