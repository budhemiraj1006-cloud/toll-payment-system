package com.example.toll_plaza_system.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * WebSocket configuration for real-time communication
 * Enables STOMP messaging for real-time transaction updates
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    /**
     * Configure message broker for handling WebSocket messages
     * - /topic for broadcasting to subscribers (admin dashboard)
     * - /app for application-specific messages
     */
    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // Enable a simple memory-based message broker to carry messages to clients
        config.enableSimpleBroker("/topic", "/queue");
        
        // Set prefix for messages that are bound for @MessageMapping methods
        config.setApplicationDestinationPrefixes("/app");
        
        // Set prefix for user-specific destinations
        config.setUserDestinationPrefix("/user");
    }

    /**
     * Register STOMP endpoints for WebSocket connections
     * Includes fallback options for browsers that don't support WebSocket
     */
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Admin dashboard WebSocket endpoint
        registry.addEndpoint("/ws/admin")
                .setAllowedOriginPatterns("*")
                .withSockJS(); // SockJS fallback for browsers without WebSocket support
        
        // General transaction updates endpoint
        registry.addEndpoint("/ws/transactions")
                .setAllowedOriginPatterns("*")
                .withSockJS();
        
        // User-specific transaction updates
        registry.addEndpoint("/ws/user")
                .setAllowedOriginPatterns("*")
                .withSockJS();
        
        // Real-time dashboard statistics
        registry.addEndpoint("/ws/stats")
                .setAllowedOriginPatterns("*")
                .withSockJS();
    }
}
