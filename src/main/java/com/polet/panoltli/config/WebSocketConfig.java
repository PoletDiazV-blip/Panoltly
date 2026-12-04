package com.polet.panoltli.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final FrameWebSocketHandler frameWebSocketHandler;

    public WebSocketConfig(FrameWebSocketHandler frameWebSocketHandler) {
        this.frameWebSocketHandler = frameWebSocketHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // Permitimos conexiones desde cualquier origen (útil para pruebas locales)
        registry.addHandler(frameWebSocketHandler, "/ws/frames").setAllowedOrigins("*");
    }
}