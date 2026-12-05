package com.polet.panoltli.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(name = "DictionaryResponse", description = "Seña del diccionario")
public class DictionaryResponseDto {
    @Schema(description = "Identificador de la seña",
            example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID id;

    @Schema(description = "Palabra o seña", example = "Hola")
    private String word;

    @Schema(description = "Categoría gramatical", example = "SALUDOS",
            allowableValues = {"SALUDOS", "ALFABETO", "COMUNIDAD", "VERBOS", "NUMEROS", "OTROS"})
    private String category;

    @Schema(description = "URL del video demostrativo", example = "https://ejemplo.com/hola.mp4")
    private String videoUrl;

    public DictionaryResponseDto(UUID id, String word, String category, String videoUrl) {
        this.id = id;
        this.word = word;
        this.category = category;
        this.videoUrl = videoUrl;
    }

    public UUID getId() { return id; }
    public String getWord() { return word; }
    public String getCategory() { return category; }
    public String getVideoUrl() { return videoUrl; }
}