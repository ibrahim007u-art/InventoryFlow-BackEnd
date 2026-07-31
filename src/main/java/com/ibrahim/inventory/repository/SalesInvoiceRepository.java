package com.ibrahim.inventory.repository;

import com.ibrahim.inventory.entity.SalesInvoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SalesInvoiceRepository
        extends JpaRepository<SalesInvoice, Long> {

    /**
     * Returns only invoices owned by the specified Shop.
     *
     * Newest invoices are returned first. The ID provides
     * deterministic ordering when two invoices have the
     * same creation timestamp.
     */
    List<SalesInvoice>
    findAllByShop_IdOrderByCreatedAtDescIdDesc(
            Long shopId
    );

    /**
     * Finds an invoice only when both the invoice ID and
     * Shop ownership match.
     *
     * An invoice belonging to another Shop is treated as
     * not found.
     */
    Optional<SalesInvoice> findByIdAndShop_Id(
            Long invoiceId,
            Long shopId
    );

    /**
     * Finds an invoice using its tenant-scoped invoice
     * number.
     *
     * Invoice-number uniqueness is:
     *
     * shop_id + invoice_number
     */
    Optional<SalesInvoice>
    findByShop_IdAndInvoiceNumberIgnoreCase(
            Long shopId,
            String invoiceNumber
    );

    /**
     * Checks whether an invoice number already exists
     * inside the specified Shop.
     */
    boolean existsByShop_IdAndInvoiceNumberIgnoreCase(
            Long shopId,
            String invoiceNumber
    );

    /**
     * Returns the most recently created invoice row for
     * the specified Shop based on its database ID.
     *
     * This can support safe Shop-specific invoice-number
     * generation in the upcoming SalesService update.
     */
    Optional<SalesInvoice>
    findTopByShop_IdOrderByIdDesc(
            Long shopId
    );
}