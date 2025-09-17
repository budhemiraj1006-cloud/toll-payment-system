package com.example.toll_plaza_system.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.repository.UserRepository;
import com.example.toll_plaza_system.entity.Role;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Service for handling real-time notifications to admins
 */
@Service
public class NotificationService {

    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private ApplicationEventPublisher eventPublisher;

    // In-memory storage for admin notifications (in production, use Redis or database)
    private final ConcurrentHashMap<String, CopyOnWriteArrayList<AdminNotification>> adminNotifications = new ConcurrentHashMap<>();
    
    /**
     * Send notification to all admin users
     */
    public void notifyAdmins(String title, String message, Long transactionId) {
        // Get all admin users
        List<User> adminUsers = userRepository.findAll().stream()
            .filter(user -> user.getRoles().stream()
                .anyMatch(role -> "ROLE_ADMIN".equals(role.getName())))
            .toList();
        
        if (adminUsers.isEmpty()) {
            System.out.println("No admin users found to notify");
            return;
        }
        
        // Create notification
        AdminNotification notification = new AdminNotification(
            System.currentTimeMillis(),
            title,
            message,
            transactionId,
            LocalDateTime.now(),
            false
        );
        
        // Store notification for each admin
        for (User admin : adminUsers) {
            String adminKey = "admin_" + admin.getId();
            adminNotifications.computeIfAbsent(adminKey, k -> new CopyOnWriteArrayList<>()).add(notification);
            
            // Keep only last 100 notifications per admin
            CopyOnWriteArrayList<AdminNotification> notifications = adminNotifications.get(adminKey);
            if (notifications.size() > 100) {
                notifications.subList(0, notifications.size() - 100).clear();
            }
        }
        
        // Publish event for real-time updates (can be used with WebSocket later)
        eventPublisher.publishEvent(new AdminNotificationEvent(notification));
        
        System.out.println("Admin notification sent: " + title + " - " + message);
    }
    
    /**
     * Get unread notifications for a specific admin
     */
    public List<AdminNotification> getUnreadNotifications(Long adminUserId) {
        String adminKey = "admin_" + adminUserId;
        return adminNotifications.getOrDefault(adminKey, new CopyOnWriteArrayList<>())
            .stream()
            .filter(notification -> !notification.isRead())
            .toList();
    }
    
    /**
     * Get all notifications for a specific admin (with pagination)
     */
    public List<AdminNotification> getAllNotifications(Long adminUserId, int limit) {
        String adminKey = "admin_" + adminUserId;
        CopyOnWriteArrayList<AdminNotification> notifications = adminNotifications.getOrDefault(adminKey, new CopyOnWriteArrayList<>());
        
        // Return most recent notifications first
        return notifications.stream()
            .sorted((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()))
            .limit(limit)
            .toList();
    }
    
    /**
     * Mark notification as read
     */
    public void markAsRead(Long adminUserId, Long notificationId) {
        String adminKey = "admin_" + adminUserId;
        CopyOnWriteArrayList<AdminNotification> notifications = adminNotifications.get(adminKey);
        if (notifications != null) {
            notifications.stream()
                .filter(notification -> notification.getId().equals(notificationId))
                .findFirst()
                .ifPresent(notification -> notification.setRead(true));
        }
    }
    
    /**
     * Mark all notifications as read for an admin
     */
    public void markAllAsRead(Long adminUserId) {
        String adminKey = "admin_" + adminUserId;
        CopyOnWriteArrayList<AdminNotification> notifications = adminNotifications.get(adminKey);
        if (notifications != null) {
            notifications.forEach(notification -> notification.setRead(true));
        }
    }
    
    /**
     * Get count of unread notifications for an admin
     */
    public long getUnreadCount(Long adminUserId) {
        String adminKey = "admin_" + adminUserId;
        return adminNotifications.getOrDefault(adminKey, new CopyOnWriteArrayList<>())
            .stream()
            .filter(notification -> !notification.isRead())
            .count();
    }
    
    /**
     * Notification data class
     */
    public static class AdminNotification {
        private final Long id;
        private final String title;
        private final String message;
        private final Long transactionId;
        private final LocalDateTime timestamp;
        private boolean read;
        
        public AdminNotification(Long id, String title, String message, Long transactionId, LocalDateTime timestamp, boolean read) {
            this.id = id;
            this.title = title;
            this.message = message;
            this.transactionId = transactionId;
            this.timestamp = timestamp;
            this.read = read;
        }
        
        // Getters and setters
        public Long getId() { return id; }
        public String getTitle() { return title; }
        public String getMessage() { return message; }
        public Long getTransactionId() { return transactionId; }
        public LocalDateTime getTimestamp() { return timestamp; }
        public boolean isRead() { return read; }
        public void setRead(boolean read) { this.read = read; }
    }
    
    /**
     * Send notification to a specific user
     */
    public void sendUserNotification(Long userId, String message, String type) {
        // For now, just log the user notification
        // In a full implementation, this could send push notifications, SMS, etc.
        System.out.println(String.format("User notification [%s] to user %d: %s", type, userId, message));
    }
    
    /**
     * Send admin alert
     */
    public void sendAdminAlert(String message, String type, String severity) {
        // Send alert to all admins
        notifyAdmins("Admin Alert: " + type, message + " (Severity: " + severity + ")", null);
    }
    
    /**
     * Event class for real-time notifications
     */
    public static class AdminNotificationEvent {
        private final AdminNotification notification;
        
        public AdminNotificationEvent(AdminNotification notification) {
            this.notification = notification;
        }
        
        public AdminNotification getNotification() {
            return notification;
        }
    }
}
