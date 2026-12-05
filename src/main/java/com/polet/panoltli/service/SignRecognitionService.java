package com.polet.panoltli.service;

import com.polet.panoltli.dto.MotionResponseDto;

import java.util.UUID;

/**
 * Puerto de entrada del traductor. El adaptador WebSocket no conoce OpenCV,
 * ni la base de datos, ni cómo se serializa la respuesta.
 */
public interface SignRecognitionService {

    MotionResponseDto recognize(String sessionId, UUID userId, byte[] jpegBytes);

    /**
     * Procesa un comando de texto (por ejemplo, iniciar la calibración de
     * una seña). El transporte no interpreta el JSON: eso es del servicio.
     */
    MotionResponseDto handleTextCommand(String sessionId, UUID userId, String payload);

    void closeSession(String sessionId);
}
