package com.ibrahim.inventory.exception;

import org.springframework.http.HttpStatus;

public class ShopLifecycleException
        extends RuntimeException {

    private final HttpStatus status;

    public ShopLifecycleException(
            HttpStatus status,
            String message
    ) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static ShopLifecycleException badRequest(
            String message
    ) {
        return new ShopLifecycleException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }

    public static ShopLifecycleException notFound(
            String message
    ) {
        return new ShopLifecycleException(
                HttpStatus.NOT_FOUND,
                message
        );
    }

    public static ShopLifecycleException conflict(
            String message
    ) {
        return new ShopLifecycleException(
                HttpStatus.CONFLICT,
                message
        );
    }

    public static ShopLifecycleException forbidden(
            String message
    ) {
        return new ShopLifecycleException(
                HttpStatus.FORBIDDEN,
                message
        );
    }
}