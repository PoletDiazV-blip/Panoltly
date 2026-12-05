package com.polet.panoltli.exception;

import com.polet.panoltli.dto.CustomErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<CustomErrorResponse> handleResourceNotFoundException(ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(CustomErrorResponse.of(HttpStatus.NOT_FOUND, "No encontrado", ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<CustomErrorResponse> handleValidationExceptions(MethodArgumentNotValidException ex) {
        return ResponseEntity.badRequest().body(
                CustomErrorResponse.validation(
                        HttpStatus.BAD_REQUEST,
                        "Error de validacion",
                        collectFieldErrors(ex.getBindingResult().getFieldErrors())));
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<CustomErrorResponse> handleBindException(BindException ex) {
        return ResponseEntity.badRequest().body(
                CustomErrorResponse.validation(
                        HttpStatus.BAD_REQUEST,
                        "Error de validacion",
                        collectFieldErrors(ex.getBindingResult().getFieldErrors())));
    }

    @ExceptionHandler(InvalidGoogleTokenException.class)
    public ResponseEntity<CustomErrorResponse> handleInvalidGoogleToken(InvalidGoogleTokenException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(CustomErrorResponse.of(HttpStatus.UNAUTHORIZED, "No autorizado", ex.getMessage()));
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<CustomErrorResponse> handleRuntimeException(RuntimeException ex) {
        return ResponseEntity.badRequest().body(
                CustomErrorResponse.of(HttpStatus.BAD_REQUEST, "Solicitud incorrecta", ex.getMessage()));
    }

    private Map<String, String> collectFieldErrors(List<FieldError> fieldErrors) {
        Map<String, String> errors = new LinkedHashMap<>();
        fieldErrors.forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));
        return errors;
    }
}
