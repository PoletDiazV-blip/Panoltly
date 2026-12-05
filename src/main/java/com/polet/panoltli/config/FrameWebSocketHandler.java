package com.polet.panoltli.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.polet.panoltli.dto.MotionResponseDto;
import com.polet.panoltli.service.SignRecognitionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.BinaryWebSocketHandler;

import java.util.UUID;

/**
 * Adaptador WebSocket: lifecycle, límites de buffer, logs y envío de la
 * respuesta JSON. Toda la lógica de visión vive en SignRecognitionService.
 */
@Component
public class FrameWebSocketHandler extends BinaryWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(FrameWebSocketHandler.class);

    private static final int MAX_BINARY_MESSAGE_SIZE = 16 * 1024 * 1024; // 16 MB
    private static final int MAX_TEXT_MESSAGE_SIZE = 64 * 1024;
    private static final long SLOW_FRAME_MS = 2_000L;
    private static final String FIRST_FRAME_ATTRIBUTE = "firstFrameReceived";

    private final SignRecognitionService recognitionService;
    private final ObjectMapper objectMapper;

    public FrameWebSocketHandler(SignRecognitionService recognitionService, ObjectMapper objectMapper) {
        this.recognitionService = recognitionService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        session.setBinaryMessageSizeLimit(MAX_BINARY_MESSAGE_SIZE);
        session.setTextMessageSizeLimit(MAX_TEXT_MESSAGE_SIZE);

        Object userId = session.getAttributes().get(JwtHandshakeInterceptor.USER_ID_ATTRIBUTE);
        log.info("WebSocket conectado: id={} remoto={} userId={}",
                session.getId(), session.getRemoteAddress(), userId);
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) {
        int length = message.getPayloadLength();
        byte[] jpegBytes = new byte[length];
        message.getPayload().get(jpegBytes);

        String format = detectFormat(jpegBytes);
        boolean firstFrame = session.getAttributes().putIfAbsent(FIRST_FRAME_ATTRIBUTE, Boolean.TRUE) == null;

        if (firstFrame) {
            log.info("Primer frame recibido: sesión={} bytes={} formato={}",
                    session.getId(), length, format);
        } else {
            log.debug("Frame recibido: sesión={} bytes={} formato={}",
                    session.getId(), length, format);
        }

        long start = System.currentTimeMillis();
        UUID userId = (UUID) session.getAttributes().get(JwtHandshakeInterceptor.USER_ID_ATTRIBUTE);

        try {
            MotionResponseDto response = recognitionService.recognize(session.getId(), userId, jpegBytes);
            send(session, response);
        } catch (VirtualMachineError error) {
            // OOM/StackOverflow: no se debe intentar responder, se propaga.
            throw error;
        } catch (Throwable error) {
            // Incluye UnsatisfiedLinkError de OpenCV: nunca dejar caer el socket.
            log.error("Error no controlado procesando frame: sesión={} formato={} bytes={}",
                    session.getId(), format, length, error);
            send(session, MotionResponseDto.error("Error procesando frame"));
        } finally {
            long elapsed = System.currentTimeMillis() - start;
            if (elapsed > SLOW_FRAME_MS) {
                log.warn("Frame lento: sesión={} bytes={} formato={} tiempo={} ms",
                        session.getId(), length, format, elapsed);
            }
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        log.info("Comando de texto recibido: sesión={} bytes={}",
                session.getId(), message.getPayloadLength());

        UUID userId = (UUID) session.getAttributes().get(JwtHandshakeInterceptor.USER_ID_ATTRIBUTE);

        try {
            MotionResponseDto response = recognitionService.handleTextCommand(
                    session.getId(), userId, message.getPayload());
            send(session, response);
        } catch (VirtualMachineError error) {
            throw error;
        } catch (Throwable error) {
            log.error("Error no controlado procesando comando: sesión={}",
                    session.getId(), error);
            send(session, MotionResponseDto.error("Error procesando comando"));
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.warn("Error de transporte WebSocket: sesión={} error={}",
                session.getId(), exception.toString());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        recognitionService.closeSession(session.getId());
        log.info("WebSocket cerrado: id={} código={} razón={}",
                session.getId(), status.getCode(), status.getReason());
    }

    private void send(WebSocketSession session, MotionResponseDto response) {
        if (!session.isOpen()) {
            log.debug("Respuesta descartada: sesión {} ya está cerrada", session.getId());
            return;
        }

        try {
            String json = objectMapper.writeValueAsString(response);
            synchronized (session) {
                session.sendMessage(new TextMessage(json));
            }
            log.debug("Respuesta enviada: sesión={} status={} seña={}",
                    session.getId(), response.status(), response.detectedSign());
        } catch (Exception e) {
            log.warn("No se pudo enviar la respuesta: sesión={} error={}",
                    session.getId(), e.toString());
        }
    }

    private String detectFormat(byte[] bytes) {
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF) {
            return "JPEG";
        }
        if (bytes.length >= 4
                && (bytes[0] & 0xFF) == 0x1A
                && (bytes[1] & 0xFF) == 0x45
                && (bytes[2] & 0xFF) == 0xDF
                && (bytes[3] & 0xFF) == 0xA3) {
            return "WEBM";
        }
        if (bytes.length >= 8
                && bytes[4] == 'f' && bytes[5] == 't'
                && bytes[6] == 'y' && bytes[7] == 'p') {
            return "MP4";
        }
        return "DESCONOCIDO";
    }
}
