package com.polet.panoltli.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final FrameWebSocketHandler frameWebSocketHandler;
    private final JwtHandshakeInterceptor jwtHandshakeInterceptor;

    public WebSocketConfig(FrameWebSocketHandler frameWebSocketHandler,
                           JwtHandshakeInterceptor jwtHandshakeInterceptor) {
        this.frameWebSocketHandler = frameWebSocketHandler;
        this.jwtHandshakeInterceptor = jwtHandshakeInterceptor;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(frameWebSocketHandler, "/ws/frames")
                .addInterceptors(jwtHandshakeInterceptor)
                .setAllowedOrigins("*");
    }

    // Los límites de buffer (16 MB binario / 64 KB texto) se aplican por sesión
    // en FrameWebSocketHandler#afterConnectionEstablished. No se usa
    // ServletServerContainerFactoryBean porque rompe el contexto de test
    // (@SpringBootTest con MockServletContext no expone ServerContainer).
}
