package com.ibrahim.inventory.demo.auth;

import com.ibrahim.inventory.exception.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(
        assignableTypes =
                DemoSessionController.class
)
public class DemoSessionExceptionHandler {

    @ExceptionHandler(
            DemoSessionUnavailableException.class
    )
    public ResponseEntity<ApiErrorResponse>
    handleDemoUnavailable(
            DemoSessionUnavailableException exception,
            HttpServletRequest request
    ) {
        ApiErrorResponse response =
                new ApiErrorResponse(
                        LocalDateTime.now(),
                        HttpStatus
                                .SERVICE_UNAVAILABLE
                                .value(),
                        "Service Unavailable",
                        exception.getMessage(),
                        request.getRequestURI(),
                        new HashMap<>()
                );

        return ResponseEntity
                .status(
                        HttpStatus
                                .SERVICE_UNAVAILABLE
                )
                .body(response);
    }
}