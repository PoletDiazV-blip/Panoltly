package com.polet.panoltli.service.impl;

import com.polet.panoltli.dto.TranslationHistoryRequestDto;
import com.polet.panoltli.service.TranslationHistoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Guarda en el historial las señas reconocidas.
 *
 * El WebSocket es anónimo si el front no manda token: en ese caso no se
 * guarda nada. Si el handshake autenticó al usuario, se guarda una entrada
 * por palabra nueva, con una ventana de deduplicación para no insertar
 * 2 filas por segundo mientras la seña se mantiene.
 */
@Component
public class TranslationHistoryRecorder {

    private static final Logger log = LoggerFactory.getLogger(TranslationHistoryRecorder.class);
    private static final long DEDUP_WINDOW_MS = 5_000L;

    private final TranslationHistoryService historyService;
    private final Map<String, SaveState> states = new ConcurrentHashMap<>();

    public TranslationHistoryRecorder(TranslationHistoryService historyService) {
        this.historyService = historyService;
    }

    public void record(String sessionId, UUID userId, String word) {
        if (userId == null) {
            log.debug("Historial omitido: sesión {} sin usuario autenticado", sessionId);
            return;
        }
        if (word == null || word.isBlank()) {
            return;
        }

        SaveState state = states.computeIfAbsent(sessionId, id -> new SaveState());
        synchronized (state) {
            long now = System.currentTimeMillis();
            if (word.equals(state.lastWord) && now - state.lastSavedAt < DEDUP_WINDOW_MS) {
                return;
            }

            try {
                TranslationHistoryRequestDto request = new TranslationHistoryRequestDto();
                request.setInputText(word);
                request.setTranslatedOutput(word);
                historyService.saveTranslation(userId, request);

                state.lastWord = word;
                state.lastSavedAt = now;
                log.info("Historial guardado: sesión={} usuario={} palabra={}", sessionId, userId, word);
            } catch (Exception e) {
                log.error("No se pudo guardar el historial: sesión={} usuario={} error={}",
                        sessionId, userId, e.getMessage(), e);
            }
        }
    }

    public void clear(String sessionId) {
        states.remove(sessionId);
    }

    private static final class SaveState {
        private String lastWord;
        private long lastSavedAt;
    }
}
