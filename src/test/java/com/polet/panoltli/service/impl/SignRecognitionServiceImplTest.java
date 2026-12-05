package com.polet.panoltli.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.polet.panoltli.dto.MotionResponseDto;
import com.polet.panoltli.service.SignDictionaryCache;
import com.polet.panoltli.service.vision.FrameFeatureExtractor;
import com.polet.panoltli.service.vision.SignMatcher;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SignRecognitionServiceImplTest {

    private final SignCalibrationRecorder calibrationRecorder = mock(SignCalibrationRecorder.class);

    private final SignRecognitionServiceImpl service = new SignRecognitionServiceImpl(
            mock(SignDictionaryCache.class),
            mock(SignMatcher.class),
            mock(FrameFeatureExtractor.class),
            mock(TranslationHistoryRecorder.class),
            calibrationRecorder,
            new ObjectMapper()
    );

    @Test
    void respondeErrorSiElPayloadNoEsJpeg() {
        MotionResponseDto response = service.recognize("sesion-1", null, new byte[]{1, 2, 3});

        assertThat(response.status()).isEqualTo("ERROR");
        assertThat(response.message()).isEqualTo("Frame inválido");
        assertThat(response.detectedSign()).isNull();
    }

    @Test
    void respondeErrorSiElPayloadEsNulo() {
        MotionResponseDto response = service.recognize("sesion-1", null, null);

        assertThat(response.status()).isEqualTo("ERROR");
    }

    @Test
    void iniciaCalibracionDeUnaSeñaExistente() {
        when(calibrationRecorder.findCanonicalWord("hola")).thenReturn(Optional.of("Hola"));

        MotionResponseDto response = service.handleTextCommand(
                "sesion-1", java.util.UUID.randomUUID(),
                "{\"command\":\"calibrate\",\"word\":\"hola\"}");

        assertThat(response.status()).isEqualTo("CALIBRANDO");
        assertThat(response.detectedSign()).isEqualTo("Hola");
        assertThat(response.message()).contains("0/10");
    }

    @Test
    void rechazaCalibracionDeUnaSeñaInexistente() {
        when(calibrationRecorder.findCanonicalWord("xyz")).thenReturn(Optional.empty());

        MotionResponseDto response = service.handleTextCommand(
                "sesion-1", java.util.UUID.randomUUID(),
                "{\"command\":\"calibrate\",\"word\":\"xyz\"}");

        assertThat(response.status()).isEqualTo("ERROR");
        assertThat(response.message()).contains("no existe");
    }

    @Test
    void rechazaCalibracionSinSesionAutenticada() {
        MotionResponseDto response = service.handleTextCommand(
                "sesion-1", null, "{\"command\":\"calibrate\",\"word\":\"hola\"}");

        assertThat(response.status()).isEqualTo("ERROR");
        assertThat(response.message()).contains("Inicia sesión");
    }

    @Test
    void rechazaComandoDesconocido() {
        MotionResponseDto response = service.handleTextCommand(
                "sesion-1", null, "{\"command\":\"otro\"}");

        assertThat(response.status()).isEqualTo("ERROR");
        assertThat(response.message()).contains("desconocido");
    }

    @Test
    void rechazaComandoQueNoEsJson() {
        MotionResponseDto response = service.handleTextCommand(
                "sesion-1", null, "hola mundo");

        assertThat(response.status()).isEqualTo("ERROR");
    }

    @Test
    void inicIaCalibracionConUnSoloFrameCuandoLoPide() {
        when(calibrationRecorder.findCanonicalWord("amor")).thenReturn(Optional.of("Amor"));

        MotionResponseDto response = service.handleTextCommand(
                "sesion-1", java.util.UUID.randomUUID(),
                "{\"command\":\"calibrate\",\"word\":\"amor\",\"frames\":1}");

        assertThat(response.status()).isEqualTo("CALIBRANDO");
        assertThat(response.message()).contains("0/5");
    }

    @Test
    void cancelarCalibracionNoFalla() {
        MotionResponseDto response = service.handleTextCommand(
                "sesion-1", null, "{\"command\":\"cancel\"}");

        assertThat(response.status()).isEqualTo("AJUSTANDO");
        assertThat(response.message()).contains("cancelada");
    }
}
