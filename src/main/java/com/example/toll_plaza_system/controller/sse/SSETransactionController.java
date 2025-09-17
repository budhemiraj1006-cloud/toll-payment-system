package com.example.toll_plaza_system.controller.sse;

import com.example.toll_plaza_system.service.AdminTransactionService;
import com.example.toll_plaza_system.service.RealTimeTransactionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.Map;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Server-Sent Events controller for real-time transaction updates
 * Provides backup for browsers that don't support WebSockets
 */
@RestController
@RequestMapping("/api/sse")
@CrossOrigin(origins = "*")
public class SSETransactionController {

    private static final Logger logger = LoggerFactory.getLogger(SSETransactionController.class);
    private static final long TIMEOUT = 30_000L; // 30 seconds
    private static final long HEARTBEAT_INTERVAL = 10_000L; // 10 seconds

    @Autowired
    private AdminTransactionService adminTransactionService;

    @Autowired
    private RealTimeTransactionService realTimeTransactionService;

    @Autowired
    private ObjectMapper objectMapper;

    // Store active SSE connections
    private final CopyOnWriteArrayList<SseEmitter> adminEmitters = new CopyOnWriteArrayList<>();
    private final ConcurrentHashMap<String, CopyOnWriteArrayList<SseEmitter>> userEmitters = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduledExecutor = Executors.newScheduledThreadPool(2);

    /**
     * SSE endpoint for admin dashboard updates
     */
    @GetMapping(value = "/admin/dashboard", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter adminDashboardStream() {
        logger.info("Admin SSE connection established for dashboard updates");
        
        SseEmitter emitter = new SseEmitter(TIMEOUT);
        adminEmitters.add(emitter);
        
        emitter.onCompletion(() -> {
            adminEmitters.remove(emitter);
            logger.info("Admin SSE connection completed");
        });
        
        emitter.onTimeout(() -> {
            adminEmitters.remove(emitter);
            logger.info("Admin SSE connection timed out");
        });
        
        emitter.onError((ex) -> {
            adminEmitters.remove(emitter);
            logger.warn("Admin SSE connection error", ex);
        });
        
        // Send initial connection message
        try {
            Map<String, Object> initialData = new HashMap<>();
            initialData.put("type", "connection");
            initialData.put("message", "SSE connection established for admin dashboard");
            initialData.put("timestamp", LocalDateTime.now());
            initialData.put("activeConnections", realTimeTransactionService.getActiveConnections());
            
            emitter.send(SseEmitter.event()
                .name("connection")
                .data(objectMapper.writeValueAsString(initialData)));
                
            // Send current statistics
            Map<String, Object> currentStats = adminTransactionService.getTransactionSummary();
            emitter.send(SseEmitter.event()
                .name("dashboard-stats")
                .data(objectMapper.writeValueAsString(currentStats)));
                
        } catch (Exception e) {
            logger.error("Error sending initial SSE data", e);
        }
        
        // Start heartbeat for this connection
        startHeartbeat(emitter, adminEmitters);
        
        return emitter;
    }

    /**
     * SSE endpoint for admin transaction updates
     */
    @GetMapping(value = "/admin/transactions", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter adminTransactionStream() {
        logger.info("Admin SSE connection established for transaction updates");
        
        SseEmitter emitter = new SseEmitter(TIMEOUT);
        adminEmitters.add(emitter);
        
        emitter.onCompletion(() -> adminEmitters.remove(emitter));
        emitter.onTimeout(() -> adminEmitters.remove(emitter));
        emitter.onError((ex) -> adminEmitters.remove(emitter));
        
        // Send initial connection message
        try {
            Map<String, Object> initialData = new HashMap<>();
            initialData.put("type", "connection");
            initialData.put("message", "SSE connection established for transaction updates");
            initialData.put("timestamp", LocalDateTime.now());
            
            emitter.send(SseEmitter.event()
                .name("connection")
                .data(objectMapper.writeValueAsString(initialData)));
        } catch (Exception e) {
            logger.error("Error sending initial transaction SSE data", e);
        }
        
        return emitter;
    }

    /**
     * SSE endpoint for user-specific transaction updates
     */
    @GetMapping(value = "/user/{userId}/transactions", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter userTransactionStream(@PathVariable String userId) {
        logger.info("User SSE connection established for user: {}", userId);
        
        SseEmitter emitter = new SseEmitter(TIMEOUT);
        userEmitters.computeIfAbsent(userId, k -> new CopyOnWriteArrayList<>()).add(emitter);
        
        emitter.onCompletion(() -> {
            CopyOnWriteArrayList<SseEmitter> emitters = userEmitters.get(userId);
            if (emitters != null) {
                emitters.remove(emitter);
                if (emitters.isEmpty()) {
                    userEmitters.remove(userId);
                }
            }
            logger.info("User SSE connection completed for user: {}", userId);
        });
        
        emitter.onTimeout(() -> {
            CopyOnWriteArrayList<SseEmitter> emitters = userEmitters.get(userId);
            if (emitters != null) {
                emitters.remove(emitter);
                if (emitters.isEmpty()) {
                    userEmitters.remove(userId);
                }
            }
            logger.info("User SSE connection timed out for user: {}", userId);
        });
        
        emitter.onError((ex) -> {
            CopyOnWriteArrayList<SseEmitter> emitters = userEmitters.get(userId);
            if (emitters != null) {
                emitters.remove(emitter);
                if (emitters.isEmpty()) {
                    userEmitters.remove(userId);
                }
            }
            logger.warn("User SSE connection error for user: {}", userId, ex);
        });
        
        // Send initial connection message
        try {
            Map<String, Object> initialData = new HashMap<>();
            initialData.put("type", "connection");
            initialData.put("message", "SSE connection established for user transactions");
            initialData.put("userId", userId);
            initialData.put("timestamp", LocalDateTime.now());
            
            emitter.send(SseEmitter.event()
                .name("connection")
                .data(objectMapper.writeValueAsString(initialData)));
        } catch (Exception e) {
            logger.error("Error sending initial user SSE data", e);
        }
        
        return emitter;
    }

    /**
     * Broadcast transaction event to all admin SSE connections
     */
    public void broadcastToAdmins(String eventType, Object data) {
        if (adminEmitters.isEmpty()) {
            return;
        }
        
        try {
            String jsonData = objectMapper.writeValueAsString(data);
            adminEmitters.removeIf(emitter -> {
                try {
                    emitter.send(SseEmitter.event()
                        .name(eventType)
                        .data(jsonData));
                    return false; // Keep emitter
                } catch (Exception e) {
                    logger.debug("Removing failed admin SSE emitter", e);
                    return true; // Remove emitter
                }
            });
        } catch (Exception e) {
            logger.error("Error broadcasting to admin SSE connections", e);
        }
    }

    /**
     * Broadcast transaction event to specific user SSE connections
     */
    public void broadcastToUser(String userId, String eventType, Object data) {
        CopyOnWriteArrayList<SseEmitter> emitters = userEmitters.get(userId);
        if (emitters == null || emitters.isEmpty()) {
            return;
        }
        
        try {
            String jsonData = objectMapper.writeValueAsString(data);
            emitters.removeIf(emitter -> {
                try {
                    emitter.send(SseEmitter.event()
                        .name(eventType)
                        .data(jsonData));
                    return false; // Keep emitter
                } catch (Exception e) {
                    logger.debug("Removing failed user SSE emitter for user: {}", userId, e);
                    return true; // Remove emitter
                }
            });
            
            // Clean up empty user emitter lists
            if (emitters.isEmpty()) {
                userEmitters.remove(userId);
            }
        } catch (Exception e) {
            logger.error("Error broadcasting to user SSE connections", e);
        }
    }

    /**
     * Start heartbeat to keep connections alive
     */
    private void startHeartbeat(SseEmitter emitter, CopyOnWriteArrayList<SseEmitter> emitterList) {
        scheduledExecutor.scheduleAtFixedRate(() -> {
            if (!emitterList.contains(emitter)) {
                return; // Connection already closed
            }
            
            try {
                Map<String, Object> heartbeat = new HashMap<>();
                heartbeat.put("type", "heartbeat");
                heartbeat.put("timestamp", LocalDateTime.now());
                heartbeat.put("activeConnections", realTimeTransactionService.getActiveConnections());
                
                emitter.send(SseEmitter.event()
                    .name("heartbeat")
                    .data(objectMapper.writeValueAsString(heartbeat)));
            } catch (Exception e) {
                logger.debug("Heartbeat failed, removing SSE connection", e);
                emitterList.remove(emitter);
            }
        }, HEARTBEAT_INTERVAL, HEARTBEAT_INTERVAL, TimeUnit.MILLISECONDS);
    }

    /**
     * Get current connection statistics
     */
    @GetMapping("/stats")
    public Map<String, Object> getConnectionStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("adminConnections", adminEmitters.size());
        stats.put("userConnections", userEmitters.values().stream().mapToInt(List::size).sum());
        stats.put("totalConnections", adminEmitters.size() + userEmitters.values().stream().mapToInt(List::size).sum());
        stats.put("timestamp", LocalDateTime.now());
        return stats;
    }

    /**
     * Test endpoint to trigger a sample event
     */
    @PostMapping("/test/broadcast")
    public Map<String, Object> testBroadcast(@RequestParam(defaultValue = "Test message") String message) {
        Map<String, Object> testData = new HashMap<>();
        testData.put("type", "test");
        testData.put("message", message);
        testData.put("timestamp", LocalDateTime.now());
        
        // Broadcast to all admin connections
        broadcastToAdmins("test-event", testData);
        
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Test broadcast sent");
        response.put("adminConnections", adminEmitters.size());
        response.put("userConnections", userEmitters.values().stream().mapToInt(List::size).sum());
        
        return response;
    }
}
