package com.ibrahim.inventory.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "product",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_product_shop_sku",
                        columnNames = {
                                "shop_id",
                                "sku"
                        }
                )
        }
)
@Getter
@Setter
public class Product {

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
                    name = "fk_product_shop"
            )
    )
    @JsonIgnore
    private Shop shop;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private String sku;

    @Column(
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal price;

    @Column(nullable = false)
    private Integer minimumStock;

    @ManyToOne
    @JoinColumn(
            name = "category_id",
            nullable = false
    )
    @JsonIgnoreProperties({
            "createdAt",
            "updatedAt",
            "description"
    })
    private Category category;

    @ManyToOne
    @JoinColumn(
            name = "supplier_id",
            nullable = false
    )
    @JsonIgnoreProperties({
            "createdAt",
            "updatedAt",
            "address",
            "email",
            "phone"
    })
    private Supplier supplier;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}