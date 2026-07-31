package com.ibrahim.inventory.entity;

import com.ibrahim.inventory.common.enums.ShopStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "shops")
@Getter
@Setter
public class Shop {

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    private Long id;

    @Column(
            nullable = false,
            length = 150
    )
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(
            nullable = false,
            length = 30
    )
    private ShopStatus status;

    /*
     * Authoritative marker for permanent fictional
     * public-demo Shops.
     *
     * Normal customer Shops always remain false.
     */
    @Column(
            name = "is_demo",
            nullable = false
    )
    private boolean demo;

    /*
     * Stable public selector used only for approved
     * demo Shops.
     *
     * Examples:
     * - NOVA_RETAIL
     * - METRO_MOBILE
     * - GREENCARE_WELLNESS
     *
     * Normal customer Shops keep this value null.
     */
    @Column(
            name = "demo_code",
            length = 50,
            unique = true
    )
    private String demoCode;

    @Column(
            name = "created_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private LocalDateTime createdAt;

    @Column(
            name = "updated_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private LocalDateTime updatedAt;
}