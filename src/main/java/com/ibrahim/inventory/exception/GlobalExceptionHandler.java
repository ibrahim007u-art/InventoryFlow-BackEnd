package com.ibrahim.inventory.exception;


import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.web.bind.MethodArgumentNotValidException;
import java.util.HashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.validation.FieldError;
import java.time.LocalDateTime;
import com.ibrahim.inventory.exception.PasswordChangeException;





@RestControllerAdvice
public class GlobalExceptionHandler {

    private ApiErrorResponse buildErrorResponse(
            HttpStatus status,
            String error,
            String message,
            HttpServletRequest request
    ) {
        return new ApiErrorResponse(
                LocalDateTime.now(),
                status.value(),
                error,
                message,
                request.getRequestURI(),
                new HashMap<>()
        );
    }

    @ExceptionHandler(
            ResourceNotFoundException.class)

    public ResponseEntity<?> handleResourceNotFound(

            ResourceNotFoundException ex){

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(
                        Map.of(
                                "message",
                                ex.getMessage()
                        )
                );
    }
    @ExceptionHandler(
            InsufficientStockException.class)
    public ResponseEntity<Map<String,String>>
    handleInsufficientStockException(
            InsufficientStockException ex){

        Map<String,String> error =
                new HashMap<>();

        error.put(
                "message",
                ex.getMessage());

        return ResponseEntity
                .badRequest()
                .body(error);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidationException(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        Map<String, String> fieldErrors = new HashMap<>();

        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(fieldError.getField(), fieldError.getDefaultMessage());
        }

        ApiErrorResponse response = new ApiErrorResponse(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST.value(),
                "Validation Failed",
                "Invalid request data",
                request.getRequestURI(),
                fieldErrors
        );

        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<ApiErrorResponse> handleEmailAlreadyExistsException(
            EmailAlreadyExistsException ex,
            HttpServletRequest request
    ) {
        ApiErrorResponse response = buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "Bad Request",
                ex.getMessage(),
                request
        );

        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidCredentialsException(
            InvalidCredentialsException ex,
            HttpServletRequest request
    ) {
        ApiErrorResponse response = buildErrorResponse(
                HttpStatus.UNAUTHORIZED,
                "Unauthorized",
                ex.getMessage(),
                request
        );

        return new ResponseEntity<>(response, HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler(ResourceConflictException.class)
    public ResponseEntity<ApiErrorResponse>
    handleResourceConflictException(
            ResourceConflictException exception,
            HttpServletRequest request
    ) {
        HttpStatus status =
                HttpStatus.CONFLICT;

        ApiErrorResponse response =
                buildErrorResponse(
                        status,
                        status.getReasonPhrase(),
                        exception.getMessage(),
                        request
                );

        return new ResponseEntity<>(
                response,
                status
        );
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ApiErrorResponse>
    handleInvalidRequestException(
            InvalidRequestException exception,
            HttpServletRequest request
    ) {
        HttpStatus status =
                HttpStatus.BAD_REQUEST;

        ApiErrorResponse response =
                buildErrorResponse(
                        status,
                        status.getReasonPhrase(),
                        exception.getMessage(),
                        request
                );

        return new ResponseEntity<>(
                response,
                status
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> handleDataIntegrityViolation(
            DataIntegrityViolationException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(Map.of(
                        "message",
                        "Cannot delete this record because it is used by related data."
                ));
    }

    @ExceptionHandler(PasswordChangeException.class)
    public ResponseEntity<ApiErrorResponse> handlePasswordChangeException(
            PasswordChangeException ex,
            HttpServletRequest request
    ) {
        ApiErrorResponse response = buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "Bad Request",
                ex.getMessage(),
                request
        );

        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(PasswordResetException.class)
    public ResponseEntity<ApiErrorResponse> handlePasswordResetException(
            PasswordResetException ex,
            HttpServletRequest request
    ) {
        ApiErrorResponse response = buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "Bad Request",
                ex.getMessage(),
                request
        );

        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }
    @ExceptionHandler(EmailSendException.class)
    public ResponseEntity<ApiErrorResponse> handleEmailSendException(
            EmailSendException ex,
            HttpServletRequest request
    ) {
        ApiErrorResponse response = buildErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal Server Error",
                ex.getMessage(),
                request
        );

        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(RefreshTokenException.class)
    public ResponseEntity<ApiErrorResponse> handleRefreshTokenException(
            RefreshTokenException exception,
            HttpServletRequest request
    ) {
        ApiErrorResponse response = buildErrorResponse(
                HttpStatus.UNAUTHORIZED,
                "Unauthorized",
                exception.getMessage(),
                request
        );

        return new ResponseEntity<>(
                response,
                HttpStatus.UNAUTHORIZED
        );
    }

    @ExceptionHandler(OwnerOnboardingException.class)
    public ResponseEntity<ApiErrorResponse>
    handleOwnerOnboardingException(
            OwnerOnboardingException exception,
            HttpServletRequest request
    ) {
        HttpStatus status =
                exception.getStatus();

        ApiErrorResponse response =
                buildErrorResponse(
                        status,
                        status.getReasonPhrase(),
                        exception.getMessage(),
                        request
                );

        return new ResponseEntity<>(
                response,
                status
        );
    }

    @ExceptionHandler(TeamInvitationException.class)
    public ResponseEntity<ApiErrorResponse>
    handleTeamInvitationException(
            TeamInvitationException exception,
            HttpServletRequest request
    ) {
        HttpStatus status =
                exception.getStatus();

        ApiErrorResponse response =
                buildErrorResponse(
                        status,
                        status.getReasonPhrase(),
                        exception.getMessage(),
                        request
                );

        return new ResponseEntity<>(
                response,
                status
        );
    }

    @ExceptionHandler(TenantAccessException.class)
    public ResponseEntity<ApiErrorResponse>
    handleTenantAccessException(
            TenantAccessException exception,
            HttpServletRequest request
    ) {
        HttpStatus status =
                exception.getStatus();

        ApiErrorResponse response =
                buildErrorResponse(
                        status,
                        status.getReasonPhrase(),
                        exception.getMessage(),
                        request
                );

        return new ResponseEntity<>(
                response,
                status
        );
    }


    @ExceptionHandler(ShopLifecycleException.class)
    public ResponseEntity<ApiErrorResponse>
    handleShopLifecycleException(
            ShopLifecycleException exception,
            HttpServletRequest request
    ) {
        HttpStatus status =
                exception.getStatus();

        ApiErrorResponse response =
                buildErrorResponse(
                        status,
                        status.getReasonPhrase(),
                        exception.getMessage(),
                        request
                );

        return new ResponseEntity<>(
                response,
                status
        );
    }



}