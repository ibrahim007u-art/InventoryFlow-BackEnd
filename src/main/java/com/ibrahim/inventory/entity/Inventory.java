package com.ibrahim.inventory.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "inventory")
@Getter
@Setter
public class Inventory {

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    private Long id;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "shop_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_inventory_shop"
            )
    )
    @JsonIgnore
    private Shop shop;

    /*
     * Keep Product eagerly available.
     *
     * Existing inventory list and report operations access
     * Product fields after repository execution, including:
     * - product name
     * - product price
     * - product minimum stock
     *
     * One-to-one relationships are EAGER by default, but
     * the fetch mode is stated explicitly here to preserve
     * the established InventoryFlow behaviour.
     */
    @OneToOne(
            fetch = FetchType.EAGER,
            optional = false
    )
    @JoinColumn(
            name = "product_id",
            nullable = false,
            unique = true,
            foreignKey = @ForeignKey(
                    name = "fk_inventory_product"
            )
    )
    @JsonIgnoreProperties({
            "createdAt",
            "updatedAt"
    })
    private Product product;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}