package com.ibrahim.inventory.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "sales_invoice_item")
@Getter
@Setter
public class SalesInvoiceItem {

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(
            name = "invoice_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_sales_invoice_item_invoice"
            )
    )
    @JsonIgnore
    private SalesInvoice invoice;

    @ManyToOne(optional = false)
    @JoinColumn(
            name = "product_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_sales_invoice_item_product"
            )
    )
    @JsonIgnoreProperties({
            "createdAt",
            "updatedAt",
            "description"
    })
    private Product product;

    @Column(nullable = false)
    private Integer quantity;

    @Column(
            name = "unit_price",
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal unitPrice;

    @Column(
            name = "line_total",
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal lineTotal;
}