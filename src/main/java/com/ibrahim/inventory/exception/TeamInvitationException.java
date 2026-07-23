package com.ibrahim.inventory.exception;

import org.springframework.http.HttpStatus;

public class TeamInvitationException
        extends RuntimeException {

    private final HttpStatus status;

    public TeamInvitationException(
            HttpStatus status,
            String message
    ) {
        super(message);

        if (status == null) {
            throw new IllegalArgumentException(
                    "HTTP status is required"
            );
        }

        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static TeamInvitationException badRequest(
            String message
    ) {
        return new TeamInvitationException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }

    public static TeamInvitationException forbidden(
            String message
    ) {
        return new TeamInvitationException(
                HttpStatus.FORBIDDEN,
                message
        );
    }

    public static TeamInvitationException notFound(
            String message
    ) {
        return new TeamInvitationException(
                HttpStatus.NOT_FOUND,
                message
        );
    }

    public static TeamInvitationException conflict(
            String message
    ) {
        return new TeamInvitationException(
                HttpStatus.CONFLICT,
                message
        );
    }

    public static TeamInvitationException gone(
            String message
    ) {
        return new TeamInvitationException(
                HttpStatus.GONE,
                message
        );
    }
}