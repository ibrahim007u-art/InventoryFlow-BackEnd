package com.ibrahim.inventory.onboarding.owner;

import com.ibrahim.inventory.common.enums.OwnerOnboardingRequestStatus;
import com.ibrahim.inventory.common.enums.RegistrationSource;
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
@Table(name = "owner_onboarding_requests")
@Getter
@Setter
public class OwnerOnboardingRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Public-safe registration reference.
     *
     * Example:
     * IF-REQ-8F4C21A9
     */
    @Column(
            name = "request_reference",
            nullable = false,
            unique = true,
            length = 30
    )
    private String requestReference;

    @Column(
            name = "shop_name",
            nullable = false,
            length = 150
    )
    private String shopName;

    @Column(
            name = "owner_name",
            nullable = false,
            length = 100
    )
    private String ownerName;

    @Column(
            name = "owner_email",
            nullable = false,
            length = 150
    )
    private String ownerEmail;

    @Column(
            nullable = false,
            length = 20
    )
    private String phone;

    @Column(
            name = "business_type",
            nullable = false,
            length = 100
    )
    private String businessType;

    @Column(
            nullable = false,
            length = 500
    )
    private String address;

    @Column(length = 1000)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "registration_source",
            nullable = false,
            length = 40
    )
    private RegistrationSource registrationSource;

    @Enumerated(EnumType.STRING)
    @Column(
            nullable = false,
            length = 30
    )
    private OwnerOnboardingRequestStatus status;

    /**
     * PLATFORM_ADMIN who approved or rejected
     * the registration request.
     *
     * Null while status is PENDING.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "reviewed_by_user_id"
    )
    private AppUser reviewedByUser;

    /**
     * Date and time when the founder reviewed
     * the registration request.
     */
    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    /**
     * Required only when the founder rejects
     * the registration request.
     */
    @Column(
            name = "rejection_reason",
            length = 500
    )
    private String rejectionReason;

    /**
     * Managed by MySQL.
     */
    @Column(
            name = "created_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private LocalDateTime createdAt;

    /**
     * Managed by MySQL.
     */
    @Column(
            name = "updated_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private LocalDateTime updatedAt;
}