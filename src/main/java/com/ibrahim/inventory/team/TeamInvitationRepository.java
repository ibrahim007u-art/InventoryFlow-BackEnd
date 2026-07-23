package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TeamInvitationRepository
        extends JpaRepository<TeamInvitation, Long> {

    /**
     * Loads one invitation and all relations required
     * for manager-facing responses.
     */
    @EntityGraph(
            attributePaths = {
                    "shop",
                    "invitedByUser",
                    "createdUser"
            }
    )
    Optional<TeamInvitation> findWithRelationsById(
            Long invitationId
    );

    /**
     * Loads one invitation only when it belongs to the
     * authenticated manager's Shop.
     */
    @EntityGraph(
            attributePaths = {
                    "shop",
                    "invitedByUser",
                    "createdUser"
            }
    )
    Optional<TeamInvitation>
    findWithRelationsByIdAndShop_Id(
            Long invitationId,
            Long shopId
    );

    /**
     * Resolves a public invitation from its stored
     * SHA-256 token hash.
     */
    @EntityGraph(
            attributePaths = {
                    "shop",
                    "invitedByUser",
                    "createdUser"
            }
    )
    Optional<TeamInvitation>
    findWithRelationsByTokenHash(
            String tokenHash
    );

    /**
     * OWNER invitation list without filters.
     */
    @EntityGraph(
            attributePaths = {
                    "shop",
                    "invitedByUser",
                    "createdUser"
            }
    )
    List<TeamInvitation>
    findAllByShop_IdOrderByCreatedAtDesc(
            Long shopId
    );

    /**
     * OWNER invitation list filtered by status.
     */
    @EntityGraph(
            attributePaths = {
                    "shop",
                    "invitedByUser",
                    "createdUser"
            }
    )
    List<TeamInvitation>
    findAllByShop_IdAndStatusOrderByCreatedAtDesc(
            Long shopId,
            TeamInvitationStatus status
    );

    /**
     * OWNER or ADMIN invitation list filtered by role.
     */
    @EntityGraph(
            attributePaths = {
                    "shop",
                    "invitedByUser",
                    "createdUser"
            }
    )
    List<TeamInvitation>
    findAllByShop_IdAndInvitedRoleOrderByCreatedAtDesc(
            Long shopId,
            Role invitedRole
    );

    /**
     * Invitation list filtered by both role and status.
     */
    @EntityGraph(
            attributePaths = {
                    "shop",
                    "invitedByUser",
                    "createdUser"
            }
    )
    List<TeamInvitation>
    findAllByShop_IdAndInvitedRoleAndStatusOrderByCreatedAtDesc(
            Long shopId,
            Role invitedRole,
            TeamInvitationStatus status
    );

    /**
     * Prevents a second active PENDING invitation for
     * the same normalized email in the same Shop.
     */
    boolean existsByShop_IdAndInvitedEmailIgnoreCaseAndStatus(
            Long shopId,
            String invitedEmail,
            TeamInvitationStatus status
    );

    /**
     * Loads elapsed PENDING invitations.
     */
    List<TeamInvitation>
    findAllByStatusAndExpiresAtLessThanEqualOrderByExpiresAtAsc(
            TeamInvitationStatus status,
            LocalDateTime currentTime
    );

    /**
     * Finds elapsed PENDING invitations belonging only
     * to one Shop.
     *
     * OWNER and ADMIN operations must not update another
     * tenant's invitation records.
     */
    List<TeamInvitation>
    findAllByShop_IdAndStatusAndExpiresAtLessThanEqualOrderByExpiresAtAsc(
            Long shopId,
            TeamInvitationStatus status,
            LocalDateTime currentTime
    );

    /*
     * Summary-count queries.
     */

    long countByShop_Id(
            Long shopId
    );

    long countByShop_IdAndStatus(
            Long shopId,
            TeamInvitationStatus status
    );

    long countByShop_IdAndInvitedRole(
            Long shopId,
            Role invitedRole
    );

    /**
     * Counts invitations by Shop, role and lifecycle status.
     *
     * ADMIN invitation summaries use this query to count
     * STAFF invitations only.
     */

    long countByShop_IdAndInvitedRoleAndStatus(
            Long shopId,
            Role invitedRole,
            TeamInvitationStatus status
    );
}