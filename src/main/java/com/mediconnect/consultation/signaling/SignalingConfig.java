package com.mediconnect.consultation.signaling;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.socket.config.annotation.*;

@Configuration
@EnableScheduling
@EnableWebSocket
public class SignalingConfig implements WebSocketConfigurer {
    private final SignalingHandler handler;
    private final String[] origins;

    public SignalingConfig(SignalingHandler handler,
            @Value("${CORS_ALLOWED_ORIGINS:http://localhost:5173}") String[] origins) {
        this.handler = handler;
        this.origins = origins;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/ws/signaling").setAllowedOrigins(origins);
    }
}
