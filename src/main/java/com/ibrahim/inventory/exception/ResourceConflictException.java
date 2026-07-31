package com.ibrahim.inventory.exception;

/**
 * Represents a business-resource conflict.
 *
 * Examples:
 * - duplicate Category name inside one Shop;
 * - duplicate Product SKU inside one Shop;
 * - duplicate Invoice number inside one Shop.
 */
public class ResourceConflictException
        extends RuntimeException {

    public ResourceConflictException(
            String message
    ) {
        super(message);
    }
}