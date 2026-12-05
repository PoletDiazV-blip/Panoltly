package com.polet.panoltli.dto;

import jakarta.validation.constraints.NotBlank;

public class TranslationHistoryRequestDto {

    @NotBlank(message = "El texto de entrada es requerido")
    private String inputText;

    @NotBlank(message = "La salida traducida es requerida")
    private String translatedOutput;

    public TranslationHistoryRequestDto() {
    }

    public String getInputText() {
        return inputText;
    }

    public void setInputText(String inputText) {
        this.inputText = inputText;
    }

    public String getTranslatedOutput() {
        return translatedOutput;
    }

    public void setTranslatedOutput(String translatedOutput) {
        this.translatedOutput = translatedOutput;
    }
}
