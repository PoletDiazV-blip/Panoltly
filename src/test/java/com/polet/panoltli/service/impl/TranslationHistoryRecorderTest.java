package com.polet.panoltli.service.impl;

import com.polet.panoltli.dto.TranslationHistoryRequestDto;
import com.polet.panoltli.service.TranslationHistoryService;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class TranslationHistoryRecorderTest {

    @Test
    void noGuardaSiNoHayUsuario() {
        TranslationHistoryService service = mock(TranslationHistoryService.class);
        TranslationHistoryRecorder recorder = new TranslationHistoryRecorder(service);

        recorder.record("sesion-1", null, "Hola");

        verifyNoInteractions(service);
    }

    @Test
    void guardaUnaVezLaMismaPalabraDentroDeLaVentana() {
        TranslationHistoryService service = mock(TranslationHistoryService.class);
        TranslationHistoryRecorder recorder = new TranslationHistoryRecorder(service);
        UUID userId = UUID.randomUUID();

        recorder.record("sesion-1", userId, "Hola");
        recorder.record("sesion-1", userId, "Hola");

        verify(service, times(1))
                .saveTranslation(eq(userId), any(TranslationHistoryRequestDto.class));
    }

    @Test
    void guardaPalabrasDistintas() {
        TranslationHistoryService service = mock(TranslationHistoryService.class);
        TranslationHistoryRecorder recorder = new TranslationHistoryRecorder(service);
        UUID userId = UUID.randomUUID();

        recorder.record("sesion-1", userId, "Hola");
        recorder.record("sesion-1", userId, "Gracias");

        verify(service, times(2))
                .saveTranslation(eq(userId), any(TranslationHistoryRequestDto.class));
    }
}
