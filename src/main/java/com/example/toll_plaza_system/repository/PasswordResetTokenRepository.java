package com.example.toll_plaza_system.repository;

import com.example.toll_plaza_system.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    
    /**
     * Find a password reset token by token string
     */
    Optional<PasswordResetToken> findByToken(String token);
    
    /**
     * Find all password reset tokens for a specific email
     */
    List<PasswordResetToken> findByEmailOrderByCreatedAtDesc(String email);
    
    /**
     * Find all password reset tokens for a specific user ID
     */
    List<PasswordResetToken> findByUserIdOrderByCreatedAtDesc(Long userId);
    
    /**
     * Find valid (unused and not expired) tokens for a specific email
     */
    @Query("SELECT prt FROM PasswordResetToken prt WHERE prt.email = :email AND prt.used = false AND prt.expiresAt > :now ORDER BY prt.createdAt DESC")
    List<PasswordResetToken> findValidTokensByEmail(@Param("email") String email, @Param("now") LocalDateTime now);
    
    /**
     * Find valid (unused and not expired) tokens for a specific user
     */
    @Query("SELECT prt FROM PasswordResetToken prt WHERE prt.userId = :userId AND prt.used = false AND prt.expiresAt > :now ORDER BY prt.createdAt DESC")
    List<PasswordResetToken> findValidTokensByUserId(@Param("userId") Long userId, @Param("now") LocalDateTime now);
    
    /**
     * Check if there's a valid token for the given email
     */
    @Query("SELECT COUNT(prt) > 0 FROM PasswordResetToken prt WHERE prt.email = :email AND prt.used = false AND prt.expiresAt > :now")
    boolean hasValidTokenForEmail(@Param("email") String email, @Param("now") LocalDateTime now);
    
    /**
     * Mark all tokens for a user as used (for security when password is successfully reset)
     */
    @Modifying
    @Transactional
    @Query("UPDATE PasswordResetToken prt SET prt.used = true, prt.usedAt = :usedAt WHERE prt.userId = :userId AND prt.used = false")
    void markAllTokensUsedForUser(@Param("userId") Long userId, @Param("usedAt") LocalDateTime usedAt);
    
    /**
     * Mark all tokens for an email as used
     */
    @Modifying
    @Transactional
    @Query("UPDATE PasswordResetToken prt SET prt.used = true, prt.usedAt = :usedAt WHERE prt.email = :email AND prt.used = false")
    void markAllTokensUsedForEmail(@Param("email") String email, @Param("usedAt") LocalDateTime usedAt);
    
    /**
     * Delete expired tokens (cleanup job)
     */
    @Modifying
    @Transactional
    @Query("DELETE FROM PasswordResetToken prt WHERE prt.expiresAt < :now")
    void deleteExpiredTokens(@Param("now") LocalDateTime now);
    
    /**
     * Delete old used tokens (cleanup job)
     */
    @Modifying
    @Transactional
    @Query("DELETE FROM PasswordResetToken prt WHERE prt.used = true AND prt.usedAt < :cutoffDate")
    void deleteOldUsedTokens(@Param("cutoffDate") LocalDateTime cutoffDate);
    
    /**
     * Count tokens created in the last hour for an email (rate limiting)
     */
    @Query("SELECT COUNT(prt) FROM PasswordResetToken prt WHERE prt.email = :email AND prt.createdAt > :oneHourAgo")
    long countRecentTokensForEmail(@Param("email") String email, @Param("oneHourAgo") LocalDateTime oneHourAgo);
    
    /**
     * Count tokens created in the last hour from an IP address (rate limiting)
     */
    @Query("SELECT COUNT(prt) FROM PasswordResetToken prt WHERE prt.ipAddress = :ipAddress AND prt.createdAt > :oneHourAgo")
    long countRecentTokensForIpAddress(@Param("ipAddress") String ipAddress, @Param("oneHourAgo") LocalDateTime oneHourAgo);
}