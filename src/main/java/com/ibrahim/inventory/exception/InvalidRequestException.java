package com.ibrahim.inventory.exception;

/**
 * Represents invalid business request data that cannot
 * be handled only through controller-level validation.
 *
 * Examples:
 * - missing required Supplier fields;
 * - blank business identifiers;
 * - values exceeding database column limits.
 */
public class InvalidRequestException
        extends RuntimeException {

    public InvalidRequestException(
            String message
    ) {
        super(message);
    }
}