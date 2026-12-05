package com.polet.panoltli.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(name = "WelcomeResponse", description = "Estado y bienvenida de la API")
public record WelcomeResponseDto(
        @Schema(description = "Nombre de la aplicación", example = "Panoltli API")
        String app,

        @Schema(description = "Estado del servicio", example = "ONLINE",
                allowableValues = {"ONLINE", "OFFLINE"})
        String status,

        @Schema(description = "Mensaje de bienvenida",
                example = "Bienvenido a la API de Panoltli. El servicio está corriendo correctamente.")
        String message,

        @Schema(description = "Marca de tiempo del servidor", example = "2026-12-04T12:30:00")
        LocalDateTime timestamp
) {
}
