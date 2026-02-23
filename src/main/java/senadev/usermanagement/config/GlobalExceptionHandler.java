package senadev.usermanagement.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import senadev.usermanagement.dto.ApiResponse;
import senadev.usermanagement.dto.ValidationErrorResponse;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<ValidationErrorResponse>> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex) {

        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();

            if (errors.containsKey(fieldName)) {
                errors.put(fieldName, errors.get(fieldName) + "; " + errorMessage);
            } else {
                errors.put(fieldName, errorMessage);
            }
        });

        log.warn("Validation error: {}", errors);

        ValidationErrorResponse errorResponse = ValidationErrorResponse.builder()
                .errors(errors)
                .timestamp(System.currentTimeMillis())
                .build();

        ApiResponse<ValidationErrorResponse> response = ApiResponse.<ValidationErrorResponse>builder()
                .success(false)
                .message("Validasi input gagal. Periksa field yang bermasalah.")
                .data(errorResponse)
                .timestamp(System.currentTimeMillis())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<String>> handleIllegalArgument(IllegalArgumentException ex) {
        String message = ex.getMessage();

        log.warn("Illegal argument error: {}", message);

        HttpStatus status = HttpStatus.BAD_REQUEST;
        if (message != null && message.contains("sudah terdaftar")) {
            status = HttpStatus.CONFLICT;
        }

        ApiResponse<String> response = ApiResponse.error(message != null ? message : "Input tidak valid");
        return ResponseEntity.status(status).body(response);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<String>> handleAccessDenied(AccessDeniedException ex) {
        log.warn("Access denied: {}", ex.getMessage());

        ApiResponse<String> response = ApiResponse.error(
                ex.getMessage() != null ? ex.getMessage() : "Akses ditolak");
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ApiResponse<String>> handleRuntimeException(RuntimeException ex) {
        log.error("Runtime exception: ", ex);

        ApiResponse<String> response = ApiResponse.error(
                "Terjadi kesalahan pada server. Hubungi administrator.");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<String>> handleGenericException(Exception ex) {
        log.error("Unexpected exception: ", ex);

        ApiResponse<String> response = ApiResponse.error(
                "Terjadi kesalahan yang tidak terduga. Hubungi administrator.");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}
