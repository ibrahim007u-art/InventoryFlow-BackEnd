package com.ibrahim.inventory.exception;

import org.springframework.http.HttpStatus;

public class OwnerOnboardingException
        extends RuntimeException {

    private final HttpStatus status;

    public OwnerOnboardingException(
            HttpStatus status,
            String message
    ) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static OwnerOnboardingException badRequest(
            String message
    ) {
        return new OwnerOnboardingException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }

    public static OwnerOnboardingException conflict(
            String message
    ) {
        return new OwnerOnboardingException(
                HttpStatus.CONFLICT,
                message
        );
    }

    public static OwnerOnboardingException notFound(
            String message
    ) {
        return new OwnerOnboardingException(
                HttpStatus.NOT_FOUND,
                message
        );
    }

    public static OwnerOnboardingException forbidden(
            String message
    ) {
        return new OwnerOnboardingException(
                HttpStatus.FORBIDDEN,
                message
        );
    }
}