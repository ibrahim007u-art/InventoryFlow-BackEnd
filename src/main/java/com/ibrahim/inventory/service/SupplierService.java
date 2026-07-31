package com.ibrahim.inventory.service;

import com.ibrahim.inventory.entity.Shop;
import com.ibrahim.inventory.entity.Supplier;
import com.ibrahim.inventory.exception.InvalidRequestException;
import com.ibrahim.inventory.exception.ResourceNotFoundException;
import com.ibrahim.inventory.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class SupplierService {

    private static final String SUPPLIER_NOT_FOUND =
            "Supplier Not Found";

    /*
     * These limits match the current MySQL Supplier
     * column definitions.
     */
    private static final int NAME_MAX_LENGTH =
            255;

    private static final int EMAIL_MAX_LENGTH =
            255;

    private static final int PHONE_MAX_LENGTH =
            20;

    private static final int ADDRESS_MAX_LENGTH =
            255;

    private final SupplierRepository
            supplierRepository;

    private final CurrentShopService
            currentShopService;

    public SupplierService(
            SupplierRepository supplierRepository,
            CurrentShopService currentShopService
    ) {
        this.supplierRepository =
                supplierRepository;

        this.currentShopService =
                currentShopService;
    }

    /**
     * Returns only Suppliers owned by the authenticated
     * user's authoritative Shop.
     */
    public List<Supplier> getAllSuppliers() {

        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        return supplierRepository
                .findAllByShop_IdOrderByNameAsc(
                        currentShopId
                );
    }

    /**
     * Returns one Supplier only when it belongs to the
     * authenticated user's Shop.
     *
     * A Supplier belonging to another Shop is treated
     * as not found.
     */
    public Supplier getSupplierById(
            Long supplierId
    ) {
        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        return requireSupplier(
                supplierId,
                currentShopId
        );
    }

    /**
     * Creates a Supplier inside the authenticated user's
     * authoritative Shop.
     *
     * The incoming request object is never saved directly.
     * This prevents clients from controlling:
     * - Supplier ID;
     * - Shop;
     * - creation timestamp;
     * - update timestamp.
     */
    @Transactional
    public Supplier createSupplier(
            Supplier request
    ) {
        validateRequestExists(
                request
        );

        CurrentShopService.CurrentShopContext
                currentContext =
                currentShopService
                        .requireCurrentContext();

        Shop currentShop =
                currentContext.shop();

        LocalDateTime now =
                LocalDateTime.now();

        Supplier supplier =
                new Supplier();

        supplier.setShop(
                currentShop
        );

        applyEditableFields(
                supplier,
                request
        );

        supplier.setCreatedAt(
                now
        );

        supplier.setUpdatedAt(
                now
        );

        return supplierRepository
                .saveAndFlush(
                        supplier
                );
    }

    /**
     * Updates only a Supplier owned by the authenticated
     * user's Shop.
     *
     * ID, Shop and creation timestamp are preserved.
     */
    @Transactional
    public Supplier updateSupplier(
            Long supplierId,
            Supplier request
    ) {
        validateRequestExists(
                request
        );

        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        Supplier supplier =
                requireSupplier(
                        supplierId,
                        currentShopId
                );

        applyEditableFields(
                supplier,
                request
        );

        supplier.setUpdatedAt(
                LocalDateTime.now()
        );

        return supplierRepository
                .saveAndFlush(
                        supplier
                );
    }

    /**
     * Deletes only a Supplier owned by the authenticated
     * user's Shop.
     *
     * flush() forces product foreign-key violations to
     * occur before the transaction finishes, allowing
     * the existing global handler to return 409 Conflict.
     */
    @Transactional
    public void deleteSupplier(
            Long supplierId
    ) {
        Long currentShopId =
                currentShopService
                        .requireCurrentShopId();

        Supplier supplier =
                requireSupplier(
                        supplierId,
                        currentShopId
                );

        supplierRepository.delete(
                supplier
        );

        supplierRepository.flush();
    }

    /**
     * Centralised tenant-scoped Supplier lookup.
     */
    private Supplier requireSupplier(
            Long supplierId,
            Long shopId
    ) {
        return supplierRepository
                .findByIdAndShop_Id(
                        supplierId,
                        shopId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                SUPPLIER_NOT_FOUND
                        )
                );
    }

    /**
     * Copies only fields that the Supplier API is allowed
     * to create or update.
     *
     * Client-provided ID, Shop and timestamps are ignored.
     */
    private void applyEditableFields(
            Supplier target,
            Supplier request
    ) {
        target.setName(
                normalizeRequiredText(
                        request.getName(),
                        "Supplier name",
                        NAME_MAX_LENGTH
                )
        );

        target.setPhone(
                normalizeRequiredText(
                        request.getPhone(),
                        "Supplier phone",
                        PHONE_MAX_LENGTH
                )
        );

        target.setEmail(
                normalizeOptionalText(
                        request.getEmail(),
                        "Supplier email",
                        EMAIL_MAX_LENGTH
                )
        );

        target.setAddress(
                normalizeOptionalText(
                        request.getAddress(),
                        "Supplier address",
                        ADDRESS_MAX_LENGTH
                )
        );
    }

    private void validateRequestExists(
            Supplier request
    ) {
        if (request == null) {
            throw new InvalidRequestException(
                    "Supplier request is required"
            );
        }
    }

    /**
     * Normalises and validates a required text field.
     */
    private String normalizeRequiredText(
            String value,
            String fieldName,
            int maximumLength
    ) {
        if (value == null
                || value.isBlank()) {

            throw new InvalidRequestException(
                    fieldName + " is required"
            );
        }

        String normalizedValue =
                value.trim();

        validateMaximumLength(
                normalizedValue,
                fieldName,
                maximumLength
        );

        return normalizedValue;
    }

    /**
     * Converts null or blank optional values to null,
     * avoiding meaningless empty-string persistence.
     */
    private String normalizeOptionalText(
            String value,
            String fieldName,
            int maximumLength
    ) {
        if (value == null
                || value.isBlank()) {

            return null;
        }

        String normalizedValue =
                value.trim();

        validateMaximumLength(
                normalizedValue,
                fieldName,
                maximumLength
        );

        return normalizedValue;
    }

    private void validateMaximumLength(
            String value,
            String fieldName,
            int maximumLength
    ) {
        if (value.length()
                > maximumLength) {

            throw new InvalidRequestException(
                    fieldName
                            + " must not exceed "
                            + maximumLength
                            + " characters"
            );
        }
    }
}