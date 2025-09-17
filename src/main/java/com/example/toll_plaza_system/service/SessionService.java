package com.example.toll_plaza_system.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.entity.UserSession;
import com.example.toll_plaza_system.repository.UserSessionRepository;

@Service
public class SessionService {
    
    @Autowired
    private UserSessionRepository userSessionRepository;
    
    // Session duration constants
    private static final int SESSION_DURATION_HOURS = 24;
    private static final int REMEMBER_ME_DURATION_DAYS = 30;
    
    /**
     * Create a new session for a user
     */
    @Transactional
    public UserSession createSession(User user, boolean rememberMe, String ipAddress, String userAgent) {
        // Clean up expired sessions first
        cleanupExpiredSessions();
        
        // Generate unique session token
        String sessionToken = UUID.randomUUID().toString();
        
        // Calculate expiration time
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = rememberMe ? 
            now.plusDays(REMEMBER_ME_DURATION_DAYS) : 
            now.plusHours(SESSION_DURATION_HOURS);
        
        // Create new session
        UserSession session = new UserSession(user, sessionToken, now, expiresAt, rememberMe, ipAddress, userAgent);
        return userSessionRepository.save(session);
    }
    
    /**
     * Validate and update session
     */
    @Transactional
    public Optional<UserSession> validateAndUpdateSession(String sessionToken) {
        Optional<UserSession> sessionOpt = userSessionRepository.findBySessionTokenAndIsActiveTrue(sessionToken);
        
        if (sessionOpt.isPresent()) {
            UserSession session = sessionOpt.get();
            
            // Check if session is expired
            if (session.isExpired()) {
                session.setActive(false);
                userSessionRepository.save(session);
                return Optional.empty();
            }
            
            // Update last activity
            session.updateLastActivity();
            userSessionRepository.save(session);
            return Optional.of(session);
        }
        
        return Optional.empty();
    }
    
    /**
     * Get recent login sessions for a user (for auto-fill)
     */
    public List<UserSession> getRecentSessions(User user) {
        return userSessionRepository.findRecentActiveSessions(user, LocalDateTime.now());
    }
    
    /**
     * Get saved usernames for a user (from recent sessions)
     */
    public List<String> getSavedUsernames(User user) {
        List<UserSession> sessions = userSessionRepository.findByUserAndRememberMeTrueAndIsActiveTrueOrderByLoginTimeDesc(user);
        return sessions.stream()
                .map(session -> session.getUser().getUsername())
                .distinct()
                .limit(5) // Limit to 5 recent usernames
                .toList();
    }
    
    /**
     * Invalidate a session (logout)
     */
    @Transactional
    public void invalidateSession(String sessionToken) {
        userSessionRepository.deactivateSession(sessionToken);
    }
    
    /**
     * Invalidate all sessions for a user (logout from all devices)
     */
    @Transactional
    public void invalidateAllSessionsForUser(User user) {
        userSessionRepository.deactivateAllSessionsForUser(user);
    }
    
    /**
     * Clean up expired sessions
     */
    @Transactional
    public void cleanupExpiredSessions() {
        userSessionRepository.deactivateExpiredSessions(LocalDateTime.now());
    }
    
    /**
     * Check if user has active sessions
     */
    public boolean hasActiveSessions(User user) {
        return userSessionRepository.countByUserAndIsActiveTrue(user) > 0;
    }
    
    /**
     * Get session count for a user
     */
    public long getActiveSessionCount(User user) {
        return userSessionRepository.countByUserAndIsActiveTrue(user);
    }
}
