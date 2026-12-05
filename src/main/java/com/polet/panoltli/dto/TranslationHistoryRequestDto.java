package com.polet.panoltli.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "TranslationHistoryRequest", description = "Datos para guardar una traducción")
public class TranslationHistoryRequestDto {

    @Schema(description = "Texto de entrada (seña reconocida)", example = "Hola",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "El texto de entrada es requerido")
    @Size(max = 500, message = "El texto de entrada no puede superar los 500 caracteres")
    private String inputText;

    @Schema(description = "Salida traducida", example = "Hola",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "La salida traducida es requerida")
    @Size(max = 1000, message = "La salida traducida no puede superar los 1000 caracteres")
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
