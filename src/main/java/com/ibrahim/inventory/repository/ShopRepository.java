package com.ibrahim.inventory.repository;

import com.ibrahim.inventory.entity.Shop;
import org.springframework.data.jpa.repository.JpaRepository;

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
    boolean existsByNameIgnoreCase(String name);
}