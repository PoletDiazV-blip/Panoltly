package com.polet.panoltli.config;

import com.polet.panoltli.service.MotionService;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.BinaryWebSocketHandler;

import java.io.IOException;
import java.nio.ByteBuffer;

@Component
public class FrameWebSocketHandler extends BinaryWebSocketHandler {

    private final MotionService motionService;

    public FrameWebSocketHandler(MotionService motionService) {
        this.motionService = motionService;
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) {
        ByteBuffer buffer = message.getPayload();
        byte[] imageBytes = new byte[buffer.remaining()];
        buffer.get(imageBytes);

        // Procesamos la imagen con JavaCV (MOG2)
        String jsonResponse = motionService.processFrame(imageBytes);

        // Si hay respuesta, la enviamos de vuelta al teléfono
        if (jsonResponse != null) {
            try {
                session.sendMessage(new org.springframework.web.socket.TextMessage(jsonResponse));
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
}