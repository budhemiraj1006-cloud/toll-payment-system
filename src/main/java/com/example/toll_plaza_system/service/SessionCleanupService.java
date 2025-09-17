package com.example.toll_plaza_system.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class SessionCleanupService {
    
    @Autowired
    private SessionService sessionService;
    
    /**
     * Clean up expired sessions every hour
     */
    @Scheduled(fixedRate = 3600000) // 1 hour in milliseconds
    public void cleanupExpiredSessions() {
        try {
            sessionService.cleanupExpiredSessions();
            System.out.println("Session cleanup completed at: " + LocalDateTime.now());
        } catch (Exception e) {
            System.err.println("Error during session cleanup: " + e.getMessage());
        }
    }
}
