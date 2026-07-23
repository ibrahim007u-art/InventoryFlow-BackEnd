package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TeamInvitationExpiryServiceTest {

    private TeamInvitationRepository repository;

    private TeamInvitationExpiryService expiryService;

    @BeforeEach
    void setUp() {
        repository =
                mock(
                        TeamInvitationRepository.class
                );

        expiryService =
                new TeamInvitationExpiryService(
                        repository
                );
    }

    @Test
    void markExpiredShouldExpireElapsedPendingInvitation() {

        TeamInvitation invitation =
                createInvitation(
                        TeamInvitationStatus.PENDING,
                        LocalDateTime.now()
                                .minusMinutes(5)
                );

        when(
                repository.findById(1L)
        ).thenReturn(
                Optional.of(invitation)
        );

        boolean changed =
                expiryService.markExpired(
                        1L
                );

        assertTrue(
                changed
        );

        assertEquals(
                TeamInvitationStatus.EXPIRED,
                invitation.getStatus()
        );

        verify(
                repository
        ).save(
                invitation
        );
    }

    @Test
    void markExpiredShouldExpirePendingInvitationWithNullExpiry() {

        TeamInvitation invitation =
                createInvitation(
                        TeamInvitationStatus.PENDING,
                        null
                );

        when(
                repository.findById(1L)
        ).thenReturn(
                Optional.of(invitation)
        );

        boolean changed =
                expiryService.markExpired(
                        1L
                );

        assertTrue(
                changed
        );

        assertEquals(
                TeamInvitationStatus.EXPIRED,
                invitation.getStatus()
        );

        verify(
                repository
        ).save(
                invitation
        );
    }

    @Test
    void markExpiredShouldReturnFalseForNullInvitationId() {

        boolean changed =
                expiryService.markExpired(
                        null
                );

        assertFalse(
                changed
        );

        verify(
                repository,
                never()
        ).findById(
                any()
        );
    }

    @Test
    void markExpiredShouldReturnFalseForUnknownInvitation() {

        when(
                repository.findById(
                        99L
                )
        ).thenReturn(
                Optional.empty()
        );

        boolean changed =
                expiryService.markExpired(
                        99L
                );

        assertFalse(
                changed
        );

        verify(
                repository,
                never()
        ).save(
                any(TeamInvitation.class)
        );
    }

    @Test
    void markExpiredShouldNotExpireFutureInvitation() {

        TeamInvitation invitation =
                createInvitation(
                        TeamInvitationStatus.PENDING,
                        LocalDateTime.now()
                                .plusHours(2)
                );

        when(
                repository.findById(1L)
        ).thenReturn(
                Optional.of(invitation)
        );

        boolean changed =
                expiryService.markExpired(
                        1L
                );

        assertFalse(
                changed
        );

        assertEquals(
                TeamInvitationStatus.PENDING,
                invitation.getStatus()
        );

        verify(
                repository,
                never()
        ).save(
                any(TeamInvitation.class)
        );
    }

    @Test
    void markExpiredShouldNotChangeAcceptedInvitation() {

        TeamInvitation invitation =
                createInvitation(
                        TeamInvitationStatus.ACCEPTED,
                        LocalDateTime.now()
                                .minusHours(1)
                );

        when(
                repository.findById(1L)
        ).thenReturn(
                Optional.of(invitation)
        );

        boolean changed =
                expiryService.markExpired(
                        1L
                );

        assertFalse(
                changed
        );

        assertEquals(
                TeamInvitationStatus.ACCEPTED,
                invitation.getStatus()
        );

        verify(
                repository,
                never()
        ).save(
                any(TeamInvitation.class)
        );
    }

    @Test
    void expireElapsedPendingInvitationsShouldReturnZeroWhenNoMatchesExist() {

        when(
                repository
                        .findAllByStatusAndExpiresAtLessThanEqualOrderByExpiresAtAsc(
                                eq(
                                        TeamInvitationStatus.PENDING
                                ),
                                any(LocalDateTime.class)
                        )
        ).thenReturn(
                List.of()
        );

        int expiredCount =
                expiryService
                        .expireElapsedPendingInvitations();

        assertEquals(
                0,
                expiredCount
        );

        verify(
                repository,
                never()
        ).saveAll(
                any()
        );
    }

    @Test
    void expireElapsedPendingInvitationsShouldUpdateAllMatches() {

        TeamInvitation first =
                createInvitation(
                        TeamInvitationStatus.PENDING,
                        LocalDateTime.now()
                                .minusHours(2)
                );

        TeamInvitation second =
                createInvitation(
                        TeamInvitationStatus.PENDING,
                        LocalDateTime.now()
                                .minusHours(1)
                );

        when(
                repository
                        .findAllByStatusAndExpiresAtLessThanEqualOrderByExpiresAtAsc(
                                eq(
                                        TeamInvitationStatus.PENDING
                                ),
                                any(LocalDateTime.class)
                        )
        ).thenReturn(
                List.of(
                        first,
                        second
                )
        );

        int expiredCount =
                expiryService
                        .expireElapsedPendingInvitations();

        assertEquals(
                2,
                expiredCount
        );

        assertEquals(
                TeamInvitationStatus.EXPIRED,
                first.getStatus()
        );

        assertEquals(
                TeamInvitationStatus.EXPIRED,
                second.getStatus()
        );

        verify(
                repository
        ).saveAll(
                List.of(
                        first,
                        second
                )
        );
    }

    @Test
    void isElapsedPendingInvitationShouldReturnFalseForNullInvitation() {

        assertFalse(
                expiryService
                        .isElapsedPendingInvitation(
                                null
                        )
        );
    }

    @Test
    void isElapsedPendingInvitationShouldReturnTrueForNullExpiry() {

        TeamInvitation invitation =
                createInvitation(
                        TeamInvitationStatus.PENDING,
                        null
                );

        assertTrue(
                expiryService
                        .isElapsedPendingInvitation(
                                invitation
                        )
        );
    }

    @Test
    void isElapsedPendingInvitationShouldReturnTrueForElapsedPendingInvitation() {

        TeamInvitation invitation =
                createInvitation(
                        TeamInvitationStatus.PENDING,
                        LocalDateTime.now()
                                .minusMinutes(1)
                );

        assertTrue(
                expiryService
                        .isElapsedPendingInvitation(
                                invitation
                        )
        );
    }

    @Test
    void isElapsedPendingInvitationShouldReturnFalseForFuturePendingInvitation() {

        TeamInvitation invitation =
                createInvitation(
                        TeamInvitationStatus.PENDING,
                        LocalDateTime.now()
                                .plusHours(1)
                );

        assertFalse(
                expiryService
                        .isElapsedPendingInvitation(
                                invitation
                        )
        );
    }

    @Test
    void isElapsedPendingInvitationShouldReturnFalseForAcceptedInvitation() {

        TeamInvitation invitation =
                createInvitation(
                        TeamInvitationStatus.ACCEPTED,
                        LocalDateTime.now()
                                .minusHours(1)
                );

        assertFalse(
                expiryService
                        .isElapsedPendingInvitation(
                                invitation
                        )
        );
    }

    @Test
    void expireElapsedPendingInvitationsForShopShouldReturnZeroForNullShopId() {

        int expiredCount =
                expiryService
                        .expireElapsedPendingInvitationsForShop(
                                null
                        );

        assertEquals(
                0,
                expiredCount
        );

        verify(
                repository,
                never()
        ).findAllByShop_IdAndStatusAndExpiresAtLessThanEqualOrderByExpiresAtAsc(
                any(),
                any(),
                any()
        );
    }

    @Test
    void expireElapsedPendingInvitationsForShopShouldReturnZeroWhenNoMatchesExist() {

        when(
                repository
                        .findAllByShop_IdAndStatusAndExpiresAtLessThanEqualOrderByExpiresAtAsc(
                                eq(10L),
                                eq(
                                        TeamInvitationStatus.PENDING
                                ),
                                any(LocalDateTime.class)
                        )
        ).thenReturn(
                List.of()
        );

        int expiredCount =
                expiryService
                        .expireElapsedPendingInvitationsForShop(
                                10L
                        );

        assertEquals(
                0,
                expiredCount
        );

        verify(
                repository,
                never()
        ).saveAll(
                any()
        );
    }

    @Test
    void expireElapsedPendingInvitationsForShopShouldUpdateOnlyShopMatches() {

        TeamInvitation first =
                createInvitation(
                        TeamInvitationStatus.PENDING,
                        LocalDateTime.now()
                                .minusHours(2)
                );

        TeamInvitation second =
                createInvitation(
                        TeamInvitationStatus.PENDING,
                        LocalDateTime.now()
                                .minusMinutes(30)
                );

        when(
                repository
                        .findAllByShop_IdAndStatusAndExpiresAtLessThanEqualOrderByExpiresAtAsc(
                                eq(10L),
                                eq(
                                        TeamInvitationStatus.PENDING
                                ),
                                any(LocalDateTime.class)
                        )
        ).thenReturn(
                List.of(
                        first,
                        second
                )
        );

        int expiredCount =
                expiryService
                        .expireElapsedPendingInvitationsForShop(
                                10L
                        );

        assertEquals(
                2,
                expiredCount
        );

        assertEquals(
                TeamInvitationStatus.EXPIRED,
                first.getStatus()
        );

        assertEquals(
                TeamInvitationStatus.EXPIRED,
                second.getStatus()
        );

        verify(
                repository
        ).saveAll(
                List.of(
                        first,
                        second
                )
        );
    }

    private TeamInvitation createInvitation(
            TeamInvitationStatus status,
            LocalDateTime expiresAt
    ) {
        TeamInvitation invitation =
                new TeamInvitation();

        invitation.setId(1L);
        invitation.setStatus(status);
        invitation.setExpiresAt(expiresAt);

        return invitation;
    }
}