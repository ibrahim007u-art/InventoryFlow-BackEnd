package com.ibrahim.inventory.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "stock_movement")
@Getter
@Setter
public class StockMovement {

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
                    name = "fk_stock_movement_shop"
            )
    )
    @JsonIgnore
    private Shop shop;

    @ManyToOne(optional = false)
    @JoinColumn(
            name = "product_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_stock_movement_product"
            )
    )
    private Product product;

    @Column(
            name = "type",
            nullable = false,
            length = 20
    )
    private String type;

    @Column(nullable = false)
    private Integer quantity;

    @Column(length = 255)
    private String note;

    @Column(
            name = "movement_date",
            nullable = false
    )
    private LocalDateTime movementDate;

    @Column(name = "created_at")
    private LocalDateTime createdAt;
}