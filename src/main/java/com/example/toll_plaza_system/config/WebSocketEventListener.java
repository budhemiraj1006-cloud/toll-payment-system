package com.example.toll_plaza_system.config;

import com.example.toll_plaza_system.service.RealTimeTransactionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;
import org.springframework.web.socket.messaging.SessionUnsubscribeEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WebSocket event listener for handling connection lifecycle events
 */
@Component
public class WebSocketEventListener {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketEventListener.class);

    @Autowired
    private RealTimeTransactionService realTimeTransactionService;

    /**
     * Handle WebSocket connection established
     */
    @EventListener
    public void handleWebSocketConnectListener(SessionConnectedEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = headerAccessor.getSessionId();
        
        logger.info("WebSocket connection established: {}", sessionId);
        realTimeTransactionService.incrementConnections();
        
        // Send welcome message to admin alerts if it's an admin connection
        try {
            realTimeTransactionService.sendAdminAlert(
                "New WebSocket connection established: " + sessionId,
                "CONNECTION",
                "INFO"
            );
        } catch (Exception e) {
            logger.debug("Could not send connection alert", e);
        }
    }

    /**
     * Handle WebSocket disconnection
     */
    @EventListener
    public void handleWebSocketDisconnectListener(SessionDisconnectEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = headerAccessor.getSessionId();
        
        logger.info("WebSocket connection closed: {}", sessionId);
        realTimeTransactionService.decrementConnections();
        
        // Send disconnect notification to admin
        try {
            realTimeTransactionService.sendAdminAlert(
                "WebSocket connection closed: " + sessionId,
                "CONNECTION",
                "INFO"
            );
        } catch (Exception e) {
            logger.debug("Could not send disconnection alert", e);
        }
    }

    /**
     * Handle subscription events
     */
    @EventListener
    public void handleSubscriptionEvent(SessionSubscribeEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = headerAccessor.getSessionId();
        String destination = headerAccessor.getDestination();
        
        logger.info("WebSocket subscription: {} -> {}", sessionId, destination);
        
        // Log admin subscriptions
        if (destination != null && destination.startsWith("/topic/admin")) {
            try {
                realTimeTransactionService.sendAdminAlert(
                    "Admin subscribed to: " + destination,
                    "SUBSCRIPTION",
                    "INFO"
                );
            } catch (Exception e) {
                logger.debug("Could not send subscription alert", e);
            }
        }
    }

    /**
     * Handle unsubscription events
     */
    @EventListener
    public void handleUnsubscriptionEvent(SessionUnsubscribeEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = headerAccessor.getSessionId();
        
        logger.info("WebSocket unsubscription: {}", sessionId);
    }
}
