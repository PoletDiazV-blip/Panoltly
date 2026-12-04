package com.polet.panoltli.dto;

import jakarta.validation.constraints.NotBlank;

public class TranslationHistoryRequestDto {

    @NotBlank(message = "El texto de entrada es requerido")
    private String inputText;

    @NotBlank(message = "La salida traducida es requerida")
    private String translatedOutput;

    public String getInputText() { return inputText; }
    public String getTranslatedOutput() { return translatedOutput; }
}