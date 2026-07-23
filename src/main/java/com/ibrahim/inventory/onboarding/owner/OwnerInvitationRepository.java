package com.ibrahim.inventory.onboarding.owner;

import com.ibrahim.inventory.common.enums.OwnerInvitationStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OwnerInvitationRepository
        extends JpaRepository<OwnerInvitation, Long> {

    /**
     * Used for secure invitation-token validation.
     */
    @EntityGraph(attributePaths = {
            "onboardingRequest",
            "shop",
            "ownerUser",
            "ownerUser.shop",
            "createdByUser"
    })
    @Query("""
            SELECT invitation
            FROM OwnerInvitation invitation
            WHERE invitation.tokenHash = :tokenHash
            """)
    Optional<OwnerInvitation> findWithRelationsByTokenHash(
            @Param("tokenHash") String tokenHash
    );

    /**
     * Used by PLATFORM_ADMIN invitation details.
     */
    @EntityGraph(attributePaths = {
            "onboardingRequest",
            "shop",
            "ownerUser",
            "ownerUser.shop",
            "createdByUser"
    })
    @Query("""
            SELECT invitation
            FROM OwnerInvitation invitation
            WHERE invitation.id = :invitationId
            """)
    Optional<OwnerInvitation> findWithRelationsById(
            @Param("invitationId") Long invitationId
    );

    /**
     * Ensures one approved request cannot create
     * multiple invitation records.
     */
    boolean existsByOnboardingRequest_Id(
            Long requestId
    );

    /**
     * Retrieves the invitation created for one request.
     */
    @EntityGraph(attributePaths = {
            "onboardingRequest",
            "shop",
            "ownerUser",
            "ownerUser.shop",
            "createdByUser"
    })
    Optional<OwnerInvitation> findByOnboardingRequest_Id(
            Long requestId
    );

    /**
     * Prevents another pending invitation for
     * the same owner email.
     */
    boolean existsByInvitedEmailIgnoreCaseAndStatus(
            String invitedEmail,
            OwnerInvitationStatus status
    );

    /**
     * PLATFORM_ADMIN listing by invitation status.
     */
    @EntityGraph(attributePaths = {
            "onboardingRequest",
            "shop",
            "ownerUser",
            "createdByUser"
    })
    List<OwnerInvitation>
    findAllByStatusOrderByCreatedAtDesc(
            OwnerInvitationStatus status
    );

    /**
     * Complete PLATFORM_ADMIN invitation listing.
     */
    @EntityGraph(attributePaths = {
            "onboardingRequest",
            "shop",
            "ownerUser",
            "createdByUser"
    })
    List<OwnerInvitation>
    findAllByOrderByCreatedAtDesc();

    /**
     * Loads the accepted OWNER invitation belonging
     * to one Shop.
     *
     * Required before PLATFORM_ADMIN can start a trial
     * or directly activate a newly onboarded Shop.
     */
    @EntityGraph(attributePaths = {
            "shop",
            "ownerUser",
            "ownerUser.shop",
            "onboardingRequest",
            "createdByUser"
    })
    Optional<OwnerInvitation>
    findFirstByShop_IdAndStatusOrderByCreatedAtDesc(
            Long shopId,
            OwnerInvitationStatus status
    );
}