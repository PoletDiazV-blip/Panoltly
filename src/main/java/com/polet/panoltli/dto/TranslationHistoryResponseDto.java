package com.polet.panoltli.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(name = "TranslationHistoryResponse", description = "Entrada del historial de traducciones")
public class TranslationHistoryResponseDto {
    @Schema(description = "Identificador de la entrada",
            example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID id;

    @Schema(description = "Usuario propietario",
            example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID userId;

    @Schema(description = "Texto de entrada", example = "Hola")
    private String inputText;

    @Schema(description = "Salida traducida", example = "Hola")
    private String translatedOutput;

    @Schema(description = "Estado de la traducción", example = "SUCCESS")
    private String status;

    @Schema(description = "Fecha de creación", example = "2026-12-04T12:30:00-06:00")
    private OffsetDateTime createdAt;

    public TranslationHistoryResponseDto(UUID id, UUID userId, String inputText, String translatedOutput, String status, OffsetDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.inputText = inputText;
        this.translatedOutput = translatedOutput;
        this.status = status;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getInputText() { return inputText; }
    public String getTranslatedOutput() { return translatedOutput; }
    public String getStatus() { return status; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}