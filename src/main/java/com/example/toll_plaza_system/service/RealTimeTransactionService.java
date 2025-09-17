package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.event.DashboardStatsEvent;
import com.example.toll_plaza_system.event.TransactionEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Service for handling real-time transaction events and broadcasting
 * Manages WebSocket connections and event publishing
 */
@Service
public class RealTimeTransactionService {
    
    private static final Logger logger = LoggerFactory.getLogger(RealTimeTransactionService.class);
    
    @Autowired
    private SimpMessagingTemplate messagingTemplate;
    
    @Autowired
    private AdminTransactionService adminTransactionService;
    
    @Autowired
    private TransactionService transactionService;
    
    // In-memory counters for real-time statistics
    private final AtomicLong activeConnections = new AtomicLong(0);
    private final Map<String, Object> realTimeStats = new ConcurrentHashMap<>();
    
    /**
     * Broadcast transaction created event
     */
    public void broadcastTransactionCreated(Transaction transaction) {
        try {
            TransactionEvent event = TransactionEvent.created(transaction);
            
            // Broadcast to all admin dashboard subscribers
            messagingTemplate.convertAndSend("/topic/admin/transactions", event);
            
            // Broadcast to general transaction subscribers
            messagingTemplate.convertAndSend("/topic/transactions/created", event);
            
            // Send to specific user if they're connected
            if (transaction.getUser() != null) {
                messagingTemplate.convertAndSend("/topic/user/" + transaction.getUser().getId() + "/transactions", event);
            }
            
            // Update and broadcast dashboard statistics
            broadcastDashboardStatsUpdate("TRANSACTION_CREATED");
            
            logger.info("Broadcasted transaction created event: {}", event);
        } catch (Exception e) {
            logger.error("Error broadcasting transaction created event", e);
        }
    }
    
    /**
     * Broadcast transaction updated event
     */
    public void broadcastTransactionUpdated(Transaction transaction) {
        try {
            TransactionEvent event = TransactionEvent.updated(transaction);
            
            messagingTemplate.convertAndSend("/topic/admin/transactions", event);
            messagingTemplate.convertAndSend("/topic/transactions/updated", event);
            
            if (transaction.getUser() != null) {
                messagingTemplate.convertAndSend("/topic/user/" + transaction.getUser().getId() + "/transactions", event);
            }
            
            broadcastDashboardStatsUpdate("TRANSACTION_UPDATED");
            
            logger.info("Broadcasted transaction updated event: {}", event);
        } catch (Exception e) {
            logger.error("Error broadcasting transaction updated event", e);
        }
    }
    
    /**
     * Broadcast transaction status change event
     */
    public void broadcastTransactionStatusChanged(Transaction transaction, 
                                                 Transaction.PaymentStatus oldStatus, 
                                                 Transaction.PaymentStatus newStatus) {
        try {
            TransactionEvent event = TransactionEvent.statusChanged(transaction, oldStatus, newStatus);
            
            // Broadcast to admin dashboard
            messagingTemplate.convertAndSend("/topic/admin/transactions", event);
            messagingTemplate.convertAndSend("/topic/transactions/status-changed", event);
            
            // Send to specific user
            if (transaction.getUser() != null) {
                messagingTemplate.convertAndSend("/topic/user/" + transaction.getUser().getId() + "/transactions", event);
            }
            
            // Send specific event based on new status
            switch (newStatus) {
                case COMPLETED:
                    TransactionEvent completedEvent = TransactionEvent.completed(transaction);
                    messagingTemplate.convertAndSend("/topic/admin/transactions/completed", completedEvent);
                    messagingTemplate.convertAndSend("/topic/transactions/completed", completedEvent);
                    break;
                case FAILED:
                    TransactionEvent failedEvent = TransactionEvent.failed(transaction);
                    messagingTemplate.convertAndSend("/topic/admin/transactions/failed", failedEvent);
                    messagingTemplate.convertAndSend("/topic/transactions/failed", failedEvent);
                    break;
                case REFUNDED:
                    TransactionEvent refundedEvent = TransactionEvent.refunded(transaction);
                    messagingTemplate.convertAndSend("/topic/admin/transactions/refunded", refundedEvent);
                    messagingTemplate.convertAndSend("/topic/transactions/refunded", refundedEvent);
                    break;
            }
            
            broadcastDashboardStatsUpdate("TRANSACTION_STATUS_CHANGED");
            
            logger.info("Broadcasted transaction status change: {} -> {}", oldStatus, newStatus);
        } catch (Exception e) {
            logger.error("Error broadcasting transaction status change", e);
        }
    }
    
    /**
     * Broadcast dashboard statistics update
     */
    public void broadcastDashboardStatsUpdate(String triggerEvent) {
        try {
            // Get current statistics
            Map<String, Object> currentStats = adminTransactionService.getTransactionSummary();
            
            // Create dashboard stats event
            DashboardStatsEvent statsEvent = new DashboardStatsEvent.Builder(triggerEvent)
                .totalTransactions((Long) currentStats.getOrDefault("totalTransactions", 0L))
                .todayRevenue((BigDecimal) currentStats.getOrDefault("totalRevenue", BigDecimal.ZERO))
                .statusBreakdown((Map<String, Long>) currentStats.getOrDefault("statusCounts", new HashMap<>()))
                .build();
            
            // Broadcast to admin dashboard
            messagingTemplate.convertAndSend("/topic/admin/stats", statsEvent);
            messagingTemplate.convertAndSend("/topic/dashboard/stats", statsEvent);
            
            logger.debug("Broadcasted dashboard stats update: {}", triggerEvent);
        } catch (Exception e) {
            logger.error("Error broadcasting dashboard stats", e);
        }
    }
    
    /**
     * Send real-time transaction count update
     */
    public void broadcastTransactionCount() {
        try {
            long totalTransactions = transactionService.countOriginalUserTransactions();
            Map<String, Object> countUpdate = new HashMap<>();
            countUpdate.put("totalTransactions", totalTransactions);
            countUpdate.put("timestamp", LocalDateTime.now());
            
            messagingTemplate.convertAndSend("/topic/admin/transaction-count", countUpdate);
        } catch (Exception e) {
            logger.error("Error broadcasting transaction count", e);
        }
    }
    
    /**
     * Send real-time revenue update
     */
    public void broadcastRevenueUpdate() {
        try {
            // Calculate today's revenue
            LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
            LocalDateTime endOfDay = LocalDate.now().atTime(LocalTime.MAX);
            
            List<Transaction> todayTransactions = transactionService.findOriginalUserTransactions();
            BigDecimal todayRevenue = todayTransactions.stream()
                .filter(t -> t.getTransactionTime().isAfter(startOfDay) && 
                           t.getTransactionTime().isBefore(endOfDay) &&
                           t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            
            Map<String, Object> revenueUpdate = new HashMap<>();
            revenueUpdate.put("todayRevenue", todayRevenue);
            revenueUpdate.put("timestamp", LocalDateTime.now());
            
            messagingTemplate.convertAndSend("/topic/admin/revenue", revenueUpdate);
        } catch (Exception e) {
            logger.error("Error broadcasting revenue update", e);
        }
    }
    
    /**
     * Send notification to specific user about their transaction
     */
    public void sendUserNotification(Long userId, String message, String type) {
        try {
            Map<String, Object> notification = new HashMap<>();
            notification.put("message", message);
            notification.put("type", type);
            notification.put("timestamp", LocalDateTime.now());
            
            messagingTemplate.convertAndSend("/topic/user/" + userId + "/notifications", notification);
            
            logger.info("Sent notification to user {}: {}", userId, message);
        } catch (Exception e) {
            logger.error("Error sending user notification", e);
        }
    }
    
    /**
     * Send alert to admin dashboard
     */
    public void sendAdminAlert(String message, String alertType, String severity) {
        try {
            Map<String, Object> alert = new HashMap<>();
            alert.put("message", message);
            alert.put("alertType", alertType);
            alert.put("severity", severity); // INFO, WARNING, ERROR, CRITICAL
            alert.put("timestamp", LocalDateTime.now());
            
            messagingTemplate.convertAndSend("/topic/admin/alerts", alert);
            
            logger.info("Sent admin alert [{}]: {}", severity, message);
        } catch (Exception e) {
            logger.error("Error sending admin alert", e);
        }
    }
    
    /**
     * Track active WebSocket connections
     */
    public void incrementConnections() {
        long count = activeConnections.incrementAndGet();
        logger.info("WebSocket connection established. Active connections: {}", count);
    }
    
    public void decrementConnections() {
        long count = activeConnections.decrementAndGet();
        logger.info("WebSocket connection closed. Active connections: {}", count);
    }
    
    public long getActiveConnections() {
        return activeConnections.get();
    }
    
    /**
     * Get current real-time statistics
     */
    public Map<String, Object> getRealTimeStats() {
        Map<String, Object> stats = new HashMap<>(realTimeStats);
        stats.put("activeConnections", getActiveConnections());
        stats.put("timestamp", LocalDateTime.now());
        return stats;
    }
}
