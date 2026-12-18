
package com.mathan.nimbusvault.exception;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // Common JSON error response
    private ResponseEntity<Map<String, String>> error(
            HttpStatus status, String message) {

        return ResponseEntity
                .status(status)
                .body(Map.of("message", message));
    }

    // Validation errors
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationException(
            MethodArgumentNotValidException ex) {

        String errorMessage = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .findFirst()
                .map(fieldError -> fieldError.getDefaultMessage())
                .orElse("Validation failed");

        return error(HttpStatus.BAD_REQUEST, errorMessage);
    }

    // Missing multipart file
    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<Map<String, String>> handleMissingPart(
            MissingServletRequestPartException ex) {

        return error(
                HttpStatus.BAD_REQUEST,
                "Missing required field: " + ex.getRequestPartName()
        );
    }

    // Missing request parameter
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, String>> handleMissingParameter(
            MissingServletRequestParameterException ex) {

        return error(
                HttpStatus.BAD_REQUEST,
                "Missing required parameter: " + ex.getParameterName()
        );
    }

    // Unsupported content type
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, String>> handleUnsupportedMediaType(
            HttpMediaTypeNotSupportedException ex) {

        return error(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Unsupported content type. Please upload using multipart/form-data."
        );
    }

    // File too large
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, String>> handleTooLarge(
            MaxUploadSizeExceededException ex) {

        return error(
                HttpStatus.CONTENT_TOO_LARGE,
                "File is too large"
        );
    }

    // Invalid credentials
    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<Map<String, String>> handleInvalidCredentials(
            InvalidCredentialsException ex) {

        return error(
                HttpStatus.UNAUTHORIZED,
                ex.getMessage()
        );
    }

    // Resource not found
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleResourceNotFound(
            ResourceNotFoundException ex) {

        return error(
                HttpStatus.NOT_FOUND,
                ex.getMessage()
        );
    }

    // Public link expired
    @ExceptionHandler(PublicLinkExpiredException.class)
    public ResponseEntity<Map<String, String>> handlePublicLinkExpired(
            PublicLinkExpiredException ex) {

        return error(
                HttpStatus.GONE,
                ex.getMessage()
        );
    }

    // Rate limit exceeded
    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<Map<String, String>> handleRateLimitExceeded(
            RateLimitExceededException ex) {

        return error(
                HttpStatus.TOO_MANY_REQUESTS,
                ex.getMessage()
        );
    }

    // Access denied
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> handleAccessDenied(
            AccessDeniedException ex) {

        log.warn("Access denied: {}", ex.getMessage());

        return error(
                HttpStatus.FORBIDDEN,
                "You do not have permission to access this resource"
        );
    }

    // Storage errors
    @ExceptionHandler(StorageException.class)
    public ResponseEntity<Map<String, String>> handleStorageException(
            StorageException ex) {

        log.error("Storage operation failed:", ex);

        return error(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "File storage operation failed"
        );
    }

    // Other runtime errors
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, String>> handleRuntimeException(
            RuntimeException ex) {

        log.error("Runtime exception occurred:", ex);

        String message = ex.getMessage() != null
                ? ex.getMessage()
                : "Something went wrong";

        return error(HttpStatus.BAD_REQUEST, message);
    }

    // Unexpected errors
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGeneralException(
            Exception ex) {

        log.error("Unexpected exception occurred:", ex);

        return error(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Something went wrong. Please try again later."
        );
    }
}
