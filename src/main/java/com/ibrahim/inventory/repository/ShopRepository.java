package com.ibrahim.inventory.repository;

import com.ibrahim.inventory.entity.Shop;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ShopRepository
        extends JpaRepository<Shop, Long> {

    /**
     * Prevents duplicate Shop names regardless
     * of upper/lowercase differences.
     *
     * Examples treated as duplicates:
     * - Ibrahim Stores
     * - ibrahim stores
     * - IBRAHIM STORES
     */
    boolean existsByNameIgnoreCase(
            String name
    );

    /**
     * Finds one authoritative public-demo Shop using
     * its stable demo code.
     *
     * Both conditions must match:
     * - demo_code equals the requested code
     * - is_demo is true
     *
     * Normal customer Shops can never be returned by
     * this method.
     */
    Optional<Shop> findByDemoCodeAndDemoTrue(
            String demoCode
    );

    /**
     * Checks whether a demo code is already assigned.
     *
     * Used by the idempotent demo-Shop and account
     * bootstrap before creating a permanent demo Shop.
     */
    boolean existsByDemoCode(
            String demoCode
    );

    /**
     * Loads and locks one approved demo Shop for
     * deterministic business-data bootstrap.
     *
     * The PESSIMISTIC_WRITE lock serializes bootstrap
     * execution for this Shop when multiple application
     * instances start simultaneously.
     *
     * The method must be called inside an active
     * transaction.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT shop
            FROM Shop shop
            WHERE shop.demoCode = :demoCode
              AND shop.demo = true
            """)
    Optional<Shop> findDemoShopForUpdateByDemoCode(
            @Param("demoCode")
            String demoCode
    );
}