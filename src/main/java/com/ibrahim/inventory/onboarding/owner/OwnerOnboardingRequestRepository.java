package com.ibrahim.inventory.onboarding.owner;

import com.ibrahim.inventory.common.enums.OwnerOnboardingRequestStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OwnerOnboardingRequestRepository
        extends JpaRepository<OwnerOnboardingRequest, Long> {

    Optional<OwnerOnboardingRequest> findByRequestReference(
            String requestReference
    );

    boolean existsByRequestReference(
            String requestReference
    );

    boolean existsByOwnerEmailIgnoreCaseAndStatus(
            String ownerEmail,
            OwnerOnboardingRequestStatus status
    );

    boolean existsByOwnerEmailIgnoreCaseAndStatusIn(
            String ownerEmail,
            List<OwnerOnboardingRequestStatus> statuses
    );

    boolean existsByShopNameIgnoreCaseAndStatusIn(
            String shopName,
            List<OwnerOnboardingRequestStatus> statuses
    );

    @EntityGraph(attributePaths = "reviewedByUser")
    List<OwnerOnboardingRequest>
    findAllByStatusOrderByCreatedAtDesc(
            OwnerOnboardingRequestStatus status
    );

    @EntityGraph(attributePaths = "reviewedByUser")
    List<OwnerOnboardingRequest>
    findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = "reviewedByUser")
    @Query("""
            SELECT request
            FROM OwnerOnboardingRequest request
            WHERE request.id = :requestId
            """)
    Optional<OwnerOnboardingRequest> findWithReviewerById(
            @Param("requestId") Long requestId
    );
}