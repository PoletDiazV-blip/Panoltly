package com.polet.panoltli.config;

import com.polet.panoltli.entity.UserEntity;
import com.polet.panoltli.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

/**
 * Valida el JWT en el handshake del WebSocket.
 *
 * - Header Authorization: Bearer <jwt>  (recomendado)
 * - Query param ?token=<jwt>            (fallback)
 *
 * Si no hay token, la conexión se acepta como anónima para no romper al
 * front actual. Si hay token y es inválido, se rechaza con 401.
 */
@Component
public class JwtHandshakeInterceptor implements HandshakeInterceptor {

    public static final String USER_ID_ATTRIBUTE = "userId";

    private static final Logger log = LoggerFactory.getLogger(JwtHandshakeInterceptor.class);

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    public JwtHandshakeInterceptor(JwtUtil jwtUtil, UserRepository userRepository) {
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request,
                                   ServerHttpResponse response,
                                   WebSocketHandler wsHandler,
                                   Map<String, Object> attributes) {
        String token = extractToken(request);

        if (token == null || token.isBlank()) {
            attributes.put(USER_ID_ATTRIBUTE, null);
            log.debug("WebSocket anónimo: {}", request.getURI());
            return true;
        }

        try {
            String email = jwtUtil.extractUsername(token);
            UserEntity user = userRepository.findByEmail(email).orElse(null);

            if (user == null || !user.isEnabled()) {
                log.warn("WebSocket rechazado: usuario no válido o deshabilitado ({})", email);
                response.setStatusCode(HttpStatus.UNAUTHORIZED);
                return false;
            }

            UUID userId = user.getId();
            attributes.put(USER_ID_ATTRIBUTE, userId);
            log.info("WebSocket autenticado: usuario={} userId={}", email, userId);
            return true;
        } catch (Exception e) {
            log.warn("WebSocket rechazado: token inválido ({})", e.getMessage());
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request,
                               ServerHttpResponse response,
                               WebSocketHandler wsHandler,
                               Exception exception) {
        // Nada que hacer después del handshake.
    }

    private String extractToken(ServerHttpRequest request) {
        String authorization = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authorization != null && authorization.startsWith("Bearer ")) {
            return authorization.substring(7).trim();
        }

        String query = request.getURI().getQuery();
        if (query == null) {
            return null;
        }

        for (String parameter : query.split("&")) {
            String[] keyValue = parameter.split("=", 2);
            if (keyValue.length == 2 && "token".equals(keyValue[0])) {
                return URLDecoder.decode(keyValue[1], StandardCharsets.UTF_8);
            }
        }
        return null;
    }
}
