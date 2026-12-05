package com.polet.panoltli.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(name = "CustomErrorResponse",
        description = "Estructura estándar de error de la API (4xx y 5xx)")
public record CustomErrorResponse(
        @Schema(description = "Momento en que ocurrió el error",
                example = "2026-12-04T12:30:00")
        LocalDateTime timestamp,

        @Schema(description = "Código HTTP del error", example = "400")
        int status,

        @Schema(description = "Tipo o categoría del error", example = "Solicitud incorrecta")
        String error,

        @Schema(description = "Mensaje descriptivo del error",
                example = "El correo es obligatorio")
        String message,

        @Schema(description = "Errores de validación por campo (solo en 400 de validación)",
                example = "{\"email\":\"Debe ser un correo válido\"}")
        Map<String, String> messages
) {

    public static CustomErrorResponse of(HttpStatus status, String error, String message) {
        return new CustomErrorResponse(LocalDateTime.now(), status.value(), error, message, null);
    }

    public static CustomErrorResponse validation(HttpStatus status,
                                                 String error,
                                                 Map<String, String> messages) {
        return new CustomErrorResponse(LocalDateTime.now(), status.value(), error, null, messages);
    }
}
