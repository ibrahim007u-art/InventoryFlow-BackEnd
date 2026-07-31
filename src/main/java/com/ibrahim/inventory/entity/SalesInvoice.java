package com.ibrahim.inventory.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "sales_invoice",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_sales_invoice_shop_number",
                        columnNames = {
                                "shop_id",
                                "invoice_number"
                        }
                )
        }
)
@Getter
@Setter
public class SalesInvoice {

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
                    name = "fk_sales_invoice_shop"
            )
    )
    @JsonIgnore
    private Shop shop;

    @Column(
            name = "invoice_number",
            nullable = false,
            length = 50
    )
    private String invoiceNumber;

    @Column(
            name = "customer_name",
            length = 255
    )
    private String customerName;

    @Column(
            name = "total_amount",
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal totalAmount;

    @Column(name = "created_at")
    private LocalDateTime createdAt;
}