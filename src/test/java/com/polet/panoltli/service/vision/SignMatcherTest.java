package com.polet.panoltli.service.vision;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SignMatcherTest {

    private final SignMatcher matcher = new SignMatcher();
    private final SignVector hola = new SignVector("Hola", 0.14, 0.90, 0.50, 0.45, 0.18, 1, true);

    @Test
    void encuentraLaSenaMasCercana() {
        FrameFeatures frame = new FrameFeatures(0.14, 0.90, 0.50, 0.45, 0.18, 1);

        assertThat(matcher.match(frame, List.of(hola))).contains("Hola");
    }

    @Test
    void devuelveVacioSiLaDistanciaSuperaElUmbral() {
        FrameFeatures frame = new FrameFeatures(0.90, 2.90, 0.0, 0.0, 0.90, 10);

        assertThat(matcher.match(frame, List.of(hola))).isEmpty();
    }

    @Test
    void ignoraElScoreYLosContornos() {
        // Misma forma, score y contornos totalmente distintos: el matcher
        // debe comparar solo área, aspecto y centroide.
        FrameFeatures frame = new FrameFeatures(0.14, 0.90, 0.50, 0.45, 0.90, 10);

        assertThat(matcher.match(frame, List.of(hola))).contains("Hola");
    }

    @Test
    void devuelveVacioSinSenas() {
        FrameFeatures frame = new FrameFeatures(0.14, 0.90, 0.50, 0.45, 0.18, 1);

        assertThat(matcher.match(frame, List.of())).isEmpty();
    }
}
