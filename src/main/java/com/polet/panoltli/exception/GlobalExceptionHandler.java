package com.polet.panoltli.exception;

import com.polet.panoltli.dto.CustomErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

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

    /**
     * JSON malformado o tipos incompatibles en el cuerpo. No se expone el
     * mensaje del parser para no filtrar detalles internos de la aplicacion.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<CustomErrorResponse> handleMessageNotReadable(HttpMessageNotReadableException ex) {
        log.warn("Cuerpo de solicitud invalido: {}", ex.getMessage());
        return ResponseEntity.badRequest().body(
                CustomErrorResponse.of(HttpStatus.BAD_REQUEST,
                        "Solicitud incorrecta",
                        "El cuerpo de la solicitud no es un JSON valido"));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<CustomErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String parameter = ex.getName();
        return ResponseEntity.badRequest().body(
                CustomErrorResponse.of(HttpStatus.BAD_REQUEST,
                        "Solicitud incorrecta",
                        "El parametro '" + parameter + "' tiene un formato invalido"));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<CustomErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(CustomErrorResponse.of(HttpStatus.METHOD_NOT_ALLOWED,
                        "Metodo no permitido",
                        "El metodo HTTP " + ex.getMethod() + " no esta soportado en este recurso"));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<CustomErrorResponse> handleNoResourceFound(NoResourceFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(CustomErrorResponse.of(HttpStatus.NOT_FOUND,
                        "No encontrado",
                        "El recurso solicitado no existe"));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<CustomErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Conflicto de integridad de datos: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(CustomErrorResponse.of(HttpStatus.CONFLICT,
                        "Conflicto de datos",
                        "La operacion entra en conflicto con datos existentes"));
    }

    /**
     * Errores de negocio controlados que hoy se expresan como RuntimeException
     * (credenciales invalidas, correo duplicado, OTP expirado, etc.).
     */
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<CustomErrorResponse> handleRuntimeException(RuntimeException ex) {
        return ResponseEntity.badRequest().body(
                CustomErrorResponse.of(HttpStatus.BAD_REQUEST, "Solicitud incorrecta", ex.getMessage()));
    }

    /**
     * Ultimo recurso: nunca se devuelve la traza ni el mensaje original.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<CustomErrorResponse> handleUnexpected(Exception ex) {
        log.error("Error interno no controlado", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(CustomErrorResponse.of(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Error interno",
                        "Ocurrio un error interno. Intente mas tarde."));
    }

    private Map<String, String> collectFieldErrors(List<FieldError> fieldErrors) {
        Map<String, String> errors = new LinkedHashMap<>();
        fieldErrors.forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));
        return errors;
    }
}
