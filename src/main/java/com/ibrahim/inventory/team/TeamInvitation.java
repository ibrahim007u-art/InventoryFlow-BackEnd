package com.ibrahim.inventory.team;

import com.ibrahim.inventory.common.enums.Role;
import com.ibrahim.inventory.common.enums.TeamInvitationStatus;
import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "team_invitations")
@Getter
@Setter
public class TeamInvitation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Shop into which the ADMIN or STAFF user
     * is being invited.
     *
     * This Shop must always come from the
     * authenticated OWNER or ADMIN.
     */
    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "shop_id",
            nullable = false
    )
    private Shop shop;

    /**
     * Name supplied by the inviting manager.
     *
     * This becomes the initial AppUser name
     * when the invitation is accepted.
     */
    @Column(
            name = "invited_name",
            nullable = false,
            length = 100
    )
    private String invitedName;

    /**
     * Normalized lowercase email address.
     */
    @Column(
            name = "invited_email",
            nullable = false,
            length = 150
    )
    private String invitedEmail;

    /**
     * OWNER may invite ADMIN or STAFF.
     *
     * ADMIN invitations are always forced to STAFF
     * by the backend service.
     */
    @Enumerated(EnumType.STRING)
    @Column(
            name = "invited_role",
            nullable = false,
            length = 30
    )
    private Role invitedRole;

    /**
     * SHA-256 hash of the raw invitation token.
     *
     * The raw token is sent through email and is
     * never stored in the database.
     */
    @Column(
            name = "token_hash",
            nullable = false,
            unique = true,
            length = 64
    )
    private String tokenHash;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            length = 30
    )
    private TeamInvitationStatus status;

    /**
     * OWNER or ADMIN who created the invitation.
     */
    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "invited_by_user_id",
            nullable = false
    )
    private AppUser invitedByUser;

    /**
     * Optional personal message sent with the
     * invitation email.
     */
    @Column(
            name = "message",
            length = 500
    )
    private String message;

    @Column(
            name = "expires_at",
            nullable = false
    )
    private LocalDateTime expiresAt;

    @Column(name = "accepted_at")
    private LocalDateTime acceptedAt;

    @Column(name = "declined_at")
    private LocalDateTime declinedAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    /**
     * ADMIN or STAFF AppUser created after the
     * invitation is accepted.
     *
     * It remains null until successful acceptance.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_user_id")
    private AppUser createdUser;

    /**
     * Managed automatically by MySQL.
     */
    @Column(
            name = "created_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private LocalDateTime createdAt;

    /**
     * Managed automatically by MySQL.
     */
    @Column(
            name = "updated_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private LocalDateTime updatedAt;
}