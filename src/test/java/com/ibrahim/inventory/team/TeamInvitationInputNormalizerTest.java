package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.exception.TeamInvitationException;
import com.ibrahim.inventory.team.dto.CreateTeamInvitationRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TeamInvitationInputNormalizerTest {

    private TeamInvitationInputNormalizer normalizer;

    @BeforeEach
    void setUp() {
        normalizer =
                new TeamInvitationInputNormalizer();
    }

    @Test
    void ownerRequestShouldBeNormalized() {

        CreateTeamInvitationRequest request =
                new CreateTeamInvitationRequest(
                        "  Rahman Kumar  ",
                        "  RAHMAN@EXAMPLE.COM  ",
                        " admin ",
                        "  Welcome to JavaShop.  "
                );

        TeamInvitationInputNormalizer
                .NormalizedTeamInvitationInput input =
                normalizer.normalizeOwnerRequest(
                        request
                );

        assertEquals(
                "Rahman Kumar",
                input.invitedName()
        );

        assertEquals(
                "rahman@example.com",
                input.invitedEmail()
        );

        assertEquals(
                Role.ADMIN,
                input.invitedRole()
        );

        assertEquals(
                "Welcome to JavaShop.",
                input.message()
        );
    }

    @Test
    void blankMessageShouldBecomeNull() {

        CreateTeamInvitationRequest request =
                new CreateTeamInvitationRequest(
                        "Arjun",
                        "arjun@example.com",
                        "STAFF",
                        "   "
                );

        TeamInvitationInputNormalizer
                .NormalizedTeamInvitationInput input =
                normalizer.normalizeOwnerRequest(
                        request
                );

        assertNull(
                input.message()
        );
    }

    @Test
    void adminRequestShouldAlwaysProduceStaffRole() {

        TeamInvitationInputNormalizer
                .NormalizedTeamInvitationInput input =
                normalizer.normalizeAdminRequest(
                        " Arjun ",
                        " ARJUN@EXAMPLE.COM ",
                        null
                );

        assertEquals(
                Role.STAFF,
                input.invitedRole()
        );

        assertEquals(
                "arjun@example.com",
                input.invitedEmail()
        );
    }

    @Test
    void ownerRoleShouldBeRejected() {

        CreateTeamInvitationRequest request =
                new CreateTeamInvitationRequest(
                        "Another Owner",
                        "owner2@example.com",
                        "OWNER",
                        null
                );

        assertThrows(
                TeamInvitationException.class,
                () ->
                        normalizer
                                .normalizeOwnerRequest(
                                        request
                                )
        );
    }

    @Test
    void platformAdminRoleShouldBeRejected() {

        assertThrows(
                TeamInvitationException.class,
                () ->
                        normalizer
                                .normalizeOwnerRole(
                                        "PLATFORM_ADMIN"
                                )
        );
    }

    @Test
    void malformedEmailShouldBeRejected() {

        assertThrows(
                TeamInvitationException.class,
                () ->
                        normalizer.normalizeEmail(
                                "not-an-email"
                        )
        );
    }

    @Test
    void multipleAtSymbolsShouldBeRejected() {

        assertThrows(
                TeamInvitationException.class,
                () ->
                        normalizer.normalizeEmail(
                                "user@@example.com"
                        )
        );
    }

    @Test
    void longMessageShouldBeRejected() {

        String longMessage =
                "a".repeat(501);

        assertThrows(
                TeamInvitationException.class,
                () ->
                        normalizer
                                .normalizeOptionalMessage(
                                        longMessage
                                )
        );
    }

    @Test
    void nullRequestShouldBeRejected() {

        assertThrows(
                TeamInvitationException.class,
                () ->
                        normalizer
                                .normalizeOwnerRequest(
                                        null
                                )
        );
    }
}