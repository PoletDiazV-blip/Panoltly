package com.polet.panoltli.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public class TranslationHistoryResponseDto {
    private UUID id;
    private UUID userId;
    private String inputText;
    private String translatedOutput;
    private String status;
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