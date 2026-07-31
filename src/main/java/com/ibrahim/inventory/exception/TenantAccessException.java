package com.ibrahim.inventory.exception;

import org.springframework.http.HttpStatus;

public class TenantAccessException
        extends RuntimeException {

    private final HttpStatus status;

    public TenantAccessException(
            HttpStatus status,
            String message
    ) {
        super(message);

        if (status == null) {
            throw new IllegalArgumentException(
                    "HTTP status is required"
            );
        }

        if (message == null
                || message.isBlank()) {

            throw new IllegalArgumentException(
                    "Tenant access error message is required"
            );
        }

        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static TenantAccessException unauthorized(
            String message
    ) {
        return new TenantAccessException(
                HttpStatus.UNAUTHORIZED,
                message
        );
    }

    public static TenantAccessException forbidden(
            String message
    ) {
        return new TenantAccessException(
                HttpStatus.FORBIDDEN,
                message
        );
    }
}