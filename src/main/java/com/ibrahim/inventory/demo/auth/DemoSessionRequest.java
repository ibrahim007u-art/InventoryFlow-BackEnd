package com.ibrahim.inventory.demo.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DemoSessionRequest(

        @NotBlank(
                message =
                        "Demo Shop code is required"
        )
        @Size(
                max = 50,
                message =
                        "Demo Shop code must not exceed 50 characters"
        )
        String shopCode,

        @NotBlank(
                message =
                        "Demo role is required"
        )
        @Size(
                max = 30,
                message =
                        "Demo role must not exceed 30 characters"
        )
        String role
) {
}