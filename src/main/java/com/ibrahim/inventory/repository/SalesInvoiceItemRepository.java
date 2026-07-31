package com.ibrahim.inventory.repository;

import com.ibrahim.inventory.entity.SalesInvoiceItem;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SalesInvoiceItemRepository
        extends JpaRepository<SalesInvoiceItem, Long> {

    /**
     * Returns every Invoice Item belonging to one Shop.
     *
     * Both the parent Invoice and related Product must
     * belong to that Shop.
     */
    @EntityGraph(
            attributePaths = {
                    "invoice",
                    "product",
                    "product.category",
                    "product.supplier"
            }
    )
    @Query("""
            SELECT item
            FROM SalesInvoiceItem item
            WHERE item.invoice.shop.id = :shopId
              AND item.product.shop.id = :shopId
            ORDER BY item.invoice.createdAt DESC,
                     item.invoice.id DESC,
                     item.id ASC
            """)
    List<SalesInvoiceItem> findAllByInvoiceShopId(
            @Param("shopId")
            Long shopId
    );

    /**
     * Returns Invoice Items only when their Invoice and
     * Products belong to the specified Shop.
     */
    @EntityGraph(
            attributePaths = {
                    "invoice",
                    "product",
                    "product.category",
                    "product.supplier"
            }
    )
    @Query("""
            SELECT item
            FROM SalesInvoiceItem item
            WHERE item.invoice.id = :invoiceId
              AND item.invoice.shop.id = :shopId
              AND item.product.shop.id = :shopId
            ORDER BY item.id ASC
            """)
    List<SalesInvoiceItem>
    findAllByInvoice_IdAndInvoice_Shop_IdOrderByIdAsc(
            @Param("invoiceId")
            Long invoiceId,

            @Param("shopId")
            Long shopId
    );

    /**
     * Finds one Invoice Item only when its parent Invoice
     * and Product belong to the specified Shop.
     */
    @EntityGraph(
            attributePaths = {
                    "invoice",
                    "product",
                    "product.category",
                    "product.supplier"
            }
    )
    @Query("""
            SELECT item
            FROM SalesInvoiceItem item
            WHERE item.id = :invoiceItemId
              AND item.invoice.shop.id = :shopId
              AND item.product.shop.id = :shopId
            """)
    Optional<SalesInvoiceItem>
    findByIdAndInvoice_Shop_Id(
            @Param("invoiceItemId")
            Long invoiceItemId,

            @Param("shopId")
            Long shopId
    );

    /**
     * Checks whether one Invoice belonging to a Shop has
     * at least one Invoice Item.
     */
    boolean existsByInvoice_IdAndInvoice_Shop_Id(
            Long invoiceId,
            Long shopId
    );
}