package com.example.toll_plaza_system.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import com.example.toll_plaza_system.service.NotificationService;
import com.example.toll_plaza_system.service.NotificationService.AdminNotification;
import com.example.toll_plaza_system.repository.UserRepository;
import com.example.toll_plaza_system.entity.User;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/api/notifications")
@PreAuthorize("hasRole('ADMIN')")
public class AdminNotificationController {

    @Autowired
    private NotificationService notificationService;
    
    @Autowired
    private UserRepository userRepository;
    
    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            throw new RuntimeException("No authenticated user found");
        }
        return userRepository.findByUsername(auth.getName())
            .orElseThrow(() -> new RuntimeException("User not found"));
    }
    
    /**
     * Get unread notifications for current admin
     */
    @GetMapping("/unread")
    public ResponseEntity<List<AdminNotification>> getUnreadNotifications() {
        User currentUser = getCurrentUser();
        List<AdminNotification> notifications = notificationService.getUnreadNotifications(currentUser.getId());
        return ResponseEntity.ok(notifications);
    }
    
    /**
     * Get all notifications for current admin
     */
    @GetMapping
    public ResponseEntity<List<AdminNotification>> getAllNotifications(
            @RequestParam(defaultValue = "50") int limit) {
        User currentUser = getCurrentUser();
        List<AdminNotification> notifications = notificationService.getAllNotifications(currentUser.getId(), limit);
        return ResponseEntity.ok(notifications);
    }
    
    /**
     * Get unread count for current admin
     */
    @GetMapping("/count/unread")
    public ResponseEntity<Map<String, Long>> getUnreadCount() {
        User currentUser = getCurrentUser();
        long count = notificationService.getUnreadCount(currentUser.getId());
        return ResponseEntity.ok(Map.of("unreadCount", count));
    }
    
    /**
     * Mark notification as read
     */
    @PutMapping("/{notificationId}/read")
    public ResponseEntity<Map<String, String>> markAsRead(@PathVariable Long notificationId) {
        User currentUser = getCurrentUser();
        notificationService.markAsRead(currentUser.getId(), notificationId);
        return ResponseEntity.ok(Map.of("status", "success", "message", "Notification marked as read"));
    }
    
    /**
     * Mark all notifications as read for current admin
     */
    @PutMapping("/read-all")
    public ResponseEntity<Map<String, String>> markAllAsRead() {
        User currentUser = getCurrentUser();
        notificationService.markAllAsRead(currentUser.getId());
        return ResponseEntity.ok(Map.of("status", "success", "message", "All notifications marked as read"));
    }
    
    /**
     * Get transaction notifications (for admin dashboard)
     */
    @GetMapping("/transactions")
    public ResponseEntity<List<AdminNotification>> getTransactionNotifications(
            @RequestParam(defaultValue = "20") int limit) {
        User currentUser = getCurrentUser();
        List<AdminNotification> notifications = notificationService.getAllNotifications(currentUser.getId(), limit)
            .stream()
            .filter(notification -> notification.getTransactionId() != null)
            .toList();
        return ResponseEntity.ok(notifications);
    }
}
