package com.polet.panoltli.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class MotionResponseDtoTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void serializaTodasLasClavesConPuntoDecimal() throws Exception {
        Locale original = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("es-MX"));
        try {
            String json = objectMapper.writeValueAsString(MotionResponseDto.success(0.18, "Hola"));

            assertThat(json)
                    .contains("\"motion\":true")
                    .contains("\"score\":0.18")
                    .contains("\"status\":\"EXITO\"")
                    .contains("\"message\":\"¡Seña detectada!\"")
                    .contains("\"detectedSign\":\"Hola\"")
                    .doesNotContain("0,18");
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    void incluyeDetectedSignNuloEnError() throws Exception {
        String json = objectMapper.writeValueAsString(MotionResponseDto.error("Frame inválido"));

        assertThat(json)
                .contains("\"motion\":false")
                .contains("\"score\":0.0")
                .contains("\"status\":\"ERROR\"")
                .contains("\"message\":\"Frame inválido\"")
                .contains("\"detectedSign\":null");
    }
}
