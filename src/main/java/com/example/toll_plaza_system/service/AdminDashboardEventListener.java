package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.service.TransactionStatusService.TransactionStatusChangeEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * Event listener for admin dashboard real-time updates
 * Listens to transaction status changes and broadcasts them to admin users via WebSocket
 */
@Service
public class AdminDashboardEventListener {

    private static final Logger logger = LoggerFactory.getLogger(AdminDashboardEventListener.class);

    @Autowired(required = false)
    private SimpMessagingTemplate messagingTemplate;

    /**
     * Handle transaction status change events
     */
    @EventListener
    public void handleTransactionStatusChange(TransactionStatusChangeEvent event) {
        try {
            logger.info("Processing transaction status change event: {} for transaction: {}", 
                       event.getEventType(), event.getTransactionId());

            // Create notification data for admin dashboard
            Map<String, Object> notification = new HashMap<>();
            notification.put("type", "TRANSACTION_STATUS_UPDATE");
            notification.put("transactionId", event.getTransactionId());
            notification.put("status", event.getStatus().toString());
            notification.put("eventType", event.getEventType());
            notification.put("userId", event.getUserId());
            notification.put("amount", event.getAmount());
            notification.put("timestamp", event.getTimestamp().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            
            // Add user-friendly status message
            String statusMessage = getStatusMessage(event);
            notification.put("message", statusMessage);

            // Broadcast to admin dashboard via WebSocket (if available)
            if (messagingTemplate != null) {
                messagingTemplate.convertAndSend("/topic/admin/transactions", notification);
                logger.debug("Sent transaction update to admin dashboard: {}", event.getTransactionId());
            } else {
                logger.debug("WebSocket messaging not available - transaction update logged only");
            }

            // Update dashboard counters
            updateDashboardCounters(event);

        } catch (Exception e) {
            logger.error("Error handling transaction status change event: {}", event.getTransactionId(), e);
        }
    }

    /**
     * Generate user-friendly status message for admin dashboard
     */
    private String getStatusMessage(TransactionStatusChangeEvent event) {
        switch (event.getEventType()) {
            case "USER_CANCELLATION":
                return String.format("Payment cancelled by user for transaction %d", event.getTransactionId());
            case "PAYMENT_SUCCESS":
                return String.format("Payment completed successfully for transaction %d", event.getTransactionId());
            case "PAYMENT_FAILURE":
                return String.format("Payment failed for transaction %d", event.getTransactionId());
            case "PENDING_RESOLVED_SUCCESS":
                return String.format("Pending transaction %d resolved to SUCCESS", event.getTransactionId());
            case "PENDING_RESOLVED_FAILURE":
                return String.format("Pending transaction %d resolved to FAILED", event.getTransactionId());
            default:
                return String.format("Transaction %d status updated to %s", event.getTransactionId(), event.getStatus());
        }
    }

    /**
     * Update real-time dashboard counters
     */
    private void updateDashboardCounters(TransactionStatusChangeEvent event) {
        try {
            Map<String, Object> counterUpdate = new HashMap<>();
            counterUpdate.put("type", "DASHBOARD_COUNTER_UPDATE");
            counterUpdate.put("eventType", event.getEventType());
            counterUpdate.put("status", event.getStatus().toString());
            counterUpdate.put("amount", event.getAmount());
            counterUpdate.put("timestamp", event.getTimestamp().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

            // Send counter updates to admin dashboard
            if (messagingTemplate != null) {
                messagingTemplate.convertAndSend("/topic/admin/counters", counterUpdate);
            }

        } catch (Exception e) {
            logger.error("Error updating dashboard counters: {}", e.getMessage());
        }
    }
}