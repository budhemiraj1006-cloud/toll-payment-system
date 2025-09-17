package com.example.toll_plaza_system.controller.websocket;

import com.example.toll_plaza_system.service.AdminTransactionService;
import com.example.toll_plaza_system.service.RealTimeTransactionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.messaging.simp.annotation.SubscribeMapping;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.HashMap;
import java.time.LocalDateTime;

/**
 * WebSocket controller for admin dashboard real-time updates
 */
@Controller
@CrossOrigin(origins = "*")
public class AdminWebSocketController {

    private static final Logger logger = LoggerFactory.getLogger(AdminWebSocketController.class);

    @Autowired
    private RealTimeTransactionService realTimeTransactionService;

    @Autowired
    private AdminTransactionService adminTransactionService;

    /**
     * Handle admin dashboard subscription
     */
    @SubscribeMapping("/topic/admin/dashboard")
    public Map<String, Object> subscribeToAdminDashboard(SimpMessageHeaderAccessor headerAccessor) {
        logger.info("Admin subscribed to dashboard updates: {}", headerAccessor.getSessionId());
        
        // Track connection
        realTimeTransactionService.incrementConnections();
        
        // Send initial dashboard data
        Map<String, Object> initialData = new HashMap<>();
        initialData.put("message", "Connected to admin dashboard");
        initialData.put("timestamp", LocalDateTime.now());
        initialData.put("activeConnections", realTimeTransactionService.getActiveConnections());
        
        // Send current statistics
        try {
            Map<String, Object> currentStats = adminTransactionService.getTransactionSummary();
            initialData.put("currentStats", currentStats);
        } catch (Exception e) {
            logger.warn("Failed to get initial stats for admin dashboard", e);
        }
        
        return initialData;
    }

    /**
     * Handle admin transaction updates subscription
     */
    @SubscribeMapping("/topic/admin/transactions")
    public Map<String, Object> subscribeToAdminTransactions(SimpMessageHeaderAccessor headerAccessor) {
        logger.info("Admin subscribed to transaction updates: {}", headerAccessor.getSessionId());
        
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Subscribed to transaction updates");
        response.put("timestamp", LocalDateTime.now());
        
        return response;
    }

    /**
     * Handle admin statistics subscription
     */
    @SubscribeMapping("/topic/admin/stats")
    public Map<String, Object> subscribeToAdminStats(SimpMessageHeaderAccessor headerAccessor) {
        logger.info("Admin subscribed to stats updates: {}", headerAccessor.getSessionId());
        
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Subscribed to statistics updates");
        response.put("timestamp", LocalDateTime.now());
        
        // Send current real-time stats
        try {
            Map<String, Object> realTimeStats = realTimeTransactionService.getRealTimeStats();
            response.put("currentStats", realTimeStats);
        } catch (Exception e) {
            logger.warn("Failed to get real-time stats", e);
        }
        
        return response;
    }

    /**
     * Handle admin alerts subscription
     */
    @SubscribeMapping("/topic/admin/alerts")
    public Map<String, Object> subscribeToAdminAlerts(SimpMessageHeaderAccessor headerAccessor) {
        logger.info("Admin subscribed to alert updates: {}", headerAccessor.getSessionId());
        
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Subscribed to admin alerts");
        response.put("timestamp", LocalDateTime.now());
        
        return response;
    }

    /**
     * Handle admin command to refresh dashboard
     */
    @MessageMapping("/admin.refreshDashboard")
    @SendTo("/topic/admin/dashboard")
    public Map<String, Object> refreshDashboard() {
        logger.info("Admin requested dashboard refresh");
        
        try {
            // Broadcast updated statistics
            realTimeTransactionService.broadcastDashboardStatsUpdate("MANUAL_REFRESH");
            realTimeTransactionService.broadcastTransactionCount();
            realTimeTransactionService.broadcastRevenueUpdate();
            
            Map<String, Object> response = new HashMap<>();
            response.put("message", "Dashboard refreshed");
            response.put("timestamp", LocalDateTime.now());
            response.put("stats", realTimeTransactionService.getRealTimeStats());
            
            return response;
        } catch (Exception e) {
            logger.error("Error refreshing admin dashboard", e);
            
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "Failed to refresh dashboard");
            errorResponse.put("timestamp", LocalDateTime.now());
            
            return errorResponse;
        }
    }

    /**
     * Handle admin request for current statistics
     */
    @MessageMapping("/admin.getStats")
    @SendTo("/topic/admin/stats")
    public Map<String, Object> getCurrentStats() {
        logger.info("Admin requested current statistics");
        
        try {
            Map<String, Object> stats = adminTransactionService.getTransactionSummary();
            stats.put("timestamp", LocalDateTime.now());
            stats.put("realTimeStats", realTimeTransactionService.getRealTimeStats());
            
            return stats;
        } catch (Exception e) {
            logger.error("Error getting current stats", e);
            
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "Failed to get statistics");
            errorResponse.put("timestamp", LocalDateTime.now());
            
            return errorResponse;
        }
    }

    /**
     * Handle admin alert sending
     */
    @MessageMapping("/admin.sendAlert")
    public void sendAdminAlert(Map<String, Object> alertData) {
        try {
            String message = (String) alertData.getOrDefault("message", "System Alert");
            String alertType = (String) alertData.getOrDefault("alertType", "SYSTEM");
            String severity = (String) alertData.getOrDefault("severity", "INFO");
            
            realTimeTransactionService.sendAdminAlert(message, alertType, severity);
            
            logger.info("Admin alert sent: {} [{}]", message, severity);
        } catch (Exception e) {
            logger.error("Error sending admin alert", e);
        }
    }

    /**
     * Handle connection status check
     */
    @MessageMapping("/admin.connectionStatus")
    @SendTo("/topic/admin/status")
    public Map<String, Object> getConnectionStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("activeConnections", realTimeTransactionService.getActiveConnections());
        status.put("timestamp", LocalDateTime.now());
        status.put("status", "CONNECTED");
        
        return status;
    }
}
