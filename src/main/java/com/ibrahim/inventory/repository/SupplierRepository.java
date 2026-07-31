package com.ibrahim.inventory.repository;

import com.ibrahim.inventory.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SupplierRepository
        extends JpaRepository<Supplier, Long> {

    /**
     * Returns only the Suppliers owned by the specified
     * Shop.
     *
     * Results are ordered alphabetically for stable
     * frontend display.
     */
    List<Supplier> findAllByShop_IdOrderByNameAsc(
            Long shopId
    );

    /**
     * Finds one Supplier only when both its ID and Shop
     * ownership match.
     *
     * This prevents one Shop from accessing another
     * Shop's Supplier by guessing or modifying the
     * Supplier ID.
     */
    Optional<Supplier> findByIdAndShop_Id(
            Long supplierId,
            Long shopId
    );

    /**
     * Loads one Supplier using its tenant-scoped
     * deterministic name.
     *
     * Used by the demo business-data bootstrap to reuse
     * an existing Supplier safely during repeated
     * application startups.
     */
    Optional<Supplier> findByShop_IdAndNameIgnoreCase(
            Long shopId,
            String name
    );

    /**
     * Returns the number of Suppliers belonging only to
     * the specified Shop.
     *
     * Used by the tenant-scoped Dashboard.
     */
    long countByShop_Id(
            Long shopId
    );
}