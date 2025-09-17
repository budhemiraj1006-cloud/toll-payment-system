package com.example.toll_plaza_system.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.entity.UserSession;

@Repository
public interface UserSessionRepository extends JpaRepository<UserSession, Long> {
    
    // Find active session by token
    Optional<UserSession> findBySessionTokenAndIsActiveTrue(String sessionToken);
    
    // Find all active sessions for a user
    List<UserSession> findByUserAndIsActiveTrueOrderByLoginTimeDesc(User user);
    
    // Find recent login sessions for a user (for auto-fill)
    @Query("SELECT us FROM UserSession us WHERE us.user = :user AND us.isActive = true AND us.expiresAt > :now ORDER BY us.loginTime DESC")
    List<UserSession> findRecentActiveSessions(@Param("user") User user, @Param("now") LocalDateTime now);
    
    // Find sessions by user and remember me flag
    List<UserSession> findByUserAndRememberMeTrueAndIsActiveTrueOrderByLoginTimeDesc(User user);
    
    // Deactivate all sessions for a user (logout from all devices)
    @Modifying
    @Transactional
    @Query("UPDATE UserSession us SET us.isActive = false WHERE us.user = :user")
    void deactivateAllSessionsForUser(@Param("user") User user);
    
    // Deactivate a specific session
    @Modifying
    @Transactional
    @Query("UPDATE UserSession us SET us.isActive = false WHERE us.sessionToken = :sessionToken")
    void deactivateSession(@Param("sessionToken") String sessionToken);
    
    // Clean up expired sessions
    @Modifying
    @Transactional
    @Query("UPDATE UserSession us SET us.isActive = false WHERE us.expiresAt < :now AND us.isActive = true")
    void deactivateExpiredSessions(@Param("now") LocalDateTime now);
    
    // Count active sessions for a user
    long countByUserAndIsActiveTrue(User user);
    
    // Find sessions by IP address (for security monitoring)
    List<UserSession> findByIpAddressAndIsActiveTrueOrderByLoginTimeDesc(String ipAddress);
}
