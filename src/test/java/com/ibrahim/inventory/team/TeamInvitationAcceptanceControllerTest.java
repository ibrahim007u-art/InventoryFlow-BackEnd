package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.common.enums.UserStatus;
import com.ibrahim.inventory.team.dto.AcceptTeamInvitationRequest;
import com.ibrahim.inventory.team.dto.TeamInvitationAcceptedResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.validation.Validator;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TeamInvitationAcceptanceControllerTest {

    private TeamInvitationAcceptanceService
            teamInvitationAcceptanceService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {

        PublicTeamInvitationService
                publicTeamInvitationService =
                mock(
                        PublicTeamInvitationService.class
                );

        teamInvitationAcceptanceService =
                mock(
                        TeamInvitationAcceptanceService.class
                );

        TeamInvitationDeclineService
                teamInvitationDeclineService =
                mock(
                        TeamInvitationDeclineService.class
                );

        PublicTeamInvitationController controller =
                new PublicTeamInvitationController(
                        publicTeamInvitationService,
                        teamInvitationAcceptanceService,
                        teamInvitationDeclineService
                );

        LocalValidatorFactoryBean validatorFactory =
                new LocalValidatorFactoryBean();

        validatorFactory.afterPropertiesSet();

        Validator validator =
                validatorFactory;

        mockMvc =
                MockMvcBuilders
                        .standaloneSetup(
                                controller
                        )
                        .setValidator(
                                validator
                        )
                        .build();
    }

    @Test
    void validAcceptanceRequestShouldReturn200AndInvokeService()
            throws Exception {

        LocalDateTime acceptedAt =
                LocalDateTime.of(
                        2026,
                        7,
                        19,
                        18,
                        30
                );

        TeamInvitationAcceptedResponse serviceResponse =
                new TeamInvitationAcceptedResponse(
                        100L,
                        50L,
                        "Rahman",
                        "rahman@example.com",
                        Role.ADMIN,
                        UserStatus.PENDING_ACTIVATION,
                        10L,
                        "JavaShop",
                        TeamInvitationStatus.ACCEPTED,
                        acceptedAt,
                        "Invitation accepted successfully. "
                                + "Your account is waiting for activation."
                );

        when(
                teamInvitationAcceptanceService
                        .acceptInvitation(
                                any(
                                        AcceptTeamInvitationRequest.class
                                )
                        )
        ).thenReturn(
                serviceResponse
        );

        mockMvc.perform(
                        post(
                                "/api/public/team-invitations/accept"
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        """
                                        {
                                          "token": "raw-team-token",
                                          "newPassword": "Strong@123",
                                          "confirmNewPassword": "Strong@123"
                                        }
                                        """
                                )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        jsonPath(
                                "$.invitationId"
                        ).value(
                                100
                        )
                )
                .andExpect(
                        jsonPath(
                                "$.userId"
                        ).value(
                                50
                        )
                )
                .andExpect(
                        jsonPath(
                                "$.name"
                        ).value(
                                "Rahman"
                        )
                )
                .andExpect(
                        jsonPath(
                                "$.email"
                        ).value(
                                "rahman@example.com"
                        )
                )
                .andExpect(
                        jsonPath(
                                "$.role"
                        ).value(
                                "ADMIN"
                        )
                )
                .andExpect(
                        jsonPath(
                                "$.userStatus"
                        ).value(
                                "PENDING_ACTIVATION"
                        )
                )
                .andExpect(
                        jsonPath(
                                "$.shopId"
                        ).value(
                                10
                        )
                )
                .andExpect(
                        jsonPath(
                                "$.shopName"
                        ).value(
                                "JavaShop"
                        )
                )
                .andExpect(
                        jsonPath(
                                "$.invitationStatus"
                        ).value(
                                "ACCEPTED"
                        )
                );

        verify(
                teamInvitationAcceptanceService
        ).acceptInvitation(
                any(
                        AcceptTeamInvitationRequest.class
                )
        );
    }

    @Test
    void blankTokenShouldReturn400WithoutInvokingService()
            throws Exception {

        mockMvc.perform(
                        post(
                                "/api/public/team-invitations/accept"
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        """
                                        {
                                          "token": "   ",
                                          "newPassword": "Strong@123",
                                          "confirmNewPassword": "Strong@123"
                                        }
                                        """
                                )
                )
                .andExpect(
                        status().isBadRequest()
                );

        verifyServiceWasNotCalled();
    }

    @Test
    void missingTokenShouldReturn400WithoutInvokingService()
            throws Exception {

        mockMvc.perform(
                        post(
                                "/api/public/team-invitations/accept"
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        """
                                        {
                                          "newPassword": "Strong@123",
                                          "confirmNewPassword": "Strong@123"
                                        }
                                        """
                                )
                )
                .andExpect(
                        status().isBadRequest()
                );

        verifyServiceWasNotCalled();
    }

    @Test
    void weakPasswordShouldReturn400WithoutInvokingService()
            throws Exception {

        mockMvc.perform(
                        post(
                                "/api/public/team-invitations/accept"
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        """
                                        {
                                          "token": "raw-team-token",
                                          "newPassword": "password",
                                          "confirmNewPassword": "password"
                                        }
                                        """
                                )
                )
                .andExpect(
                        status().isBadRequest()
                );

        verifyServiceWasNotCalled();
    }

    @Test
    void shortPasswordShouldReturn400WithoutInvokingService()
            throws Exception {

        mockMvc.perform(
                        post(
                                "/api/public/team-invitations/accept"
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        """
                                        {
                                          "token": "raw-team-token",
                                          "newPassword": "Ab@123",
                                          "confirmNewPassword": "Ab@123"
                                        }
                                        """
                                )
                )
                .andExpect(
                        status().isBadRequest()
                );

        verifyServiceWasNotCalled();
    }

    @Test
    void passwordLongerThan72CharactersShouldReturn400()
            throws Exception {

        String oversizedPassword =
                "Aa@1"
                        + "x".repeat(
                        69
                );

        String requestBody =
                """
                {
                  "token": "raw-team-token",
                  "newPassword": "%s",
                  "confirmNewPassword": "%s"
                }
                """.formatted(
                        oversizedPassword,
                        oversizedPassword
                );

        mockMvc.perform(
                        post(
                                "/api/public/team-invitations/accept"
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        requestBody
                                )
                )
                .andExpect(
                        status().isBadRequest()
                );

        verifyServiceWasNotCalled();
    }

    @Test
    void blankPasswordConfirmationShouldReturn400()
            throws Exception {

        mockMvc.perform(
                        post(
                                "/api/public/team-invitations/accept"
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        """
                                        {
                                          "token": "raw-team-token",
                                          "newPassword": "Strong@123",
                                          "confirmNewPassword": "   "
                                        }
                                        """
                                )
                )
                .andExpect(
                        status().isBadRequest()
                );

        verifyServiceWasNotCalled();
    }

    @Test
    void missingRequestBodyShouldReturn400WithoutInvokingService()
            throws Exception {

        mockMvc.perform(
                        post(
                                "/api/public/team-invitations/accept"
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                )
                .andExpect(
                        status().isBadRequest()
                );

        verifyServiceWasNotCalled();
    }

    @Test
    void malformedJsonShouldReturn400WithoutInvokingService()
            throws Exception {

        mockMvc.perform(
                        post(
                                "/api/public/team-invitations/accept"
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        """
                                        {
                                          "token": "raw-team-token",
                                          "newPassword": "Strong@123",
                                        }
                                        """
                                )
                )
                .andExpect(
                        status().isBadRequest()
                );

        verifyServiceWasNotCalled();
    }

    private void verifyServiceWasNotCalled() {

        verify(
                teamInvitationAcceptanceService,
                never()
        ).acceptInvitation(
                any(
                        AcceptTeamInvitationRequest.class
                )
        );
    }
}