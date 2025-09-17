package com.example.toll_plaza_system.repository;

import com.example.toll_plaza_system.entity.QRPaymentSession;
import com.example.toll_plaza_system.entity.PaymentStatus;
import com.example.toll_plaza_system.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface QRPaymentSessionRepository extends JpaRepository<QRPaymentSession, Long> {

    Optional<QRPaymentSession> findBySessionId(String sessionId);

    Optional<QRPaymentSession> findByStripePaymentIntentId(String stripePaymentIntentId);

    Optional<QRPaymentSession> findByStripeSessionId(String stripeSessionId);

    List<QRPaymentSession> findByUserOrderByCreatedAtDesc(User user);

    List<QRPaymentSession> findByUserAndStatusOrderByCreatedAtDesc(User user, PaymentStatus status);

    @Query("SELECT q FROM QRPaymentSession q WHERE q.expiresAt < :currentTime AND q.status = 'PENDING'")
    List<QRPaymentSession> findExpiredPendingSessions(@Param("currentTime") LocalDateTime currentTime);

    @Query("SELECT q FROM QRPaymentSession q WHERE q.user = :user AND q.createdAt >= :startTime ORDER BY q.createdAt DESC")
    List<QRPaymentSession> findRecentSessionsByUser(@Param("user") User user, @Param("startTime") LocalDateTime startTime);

    long countByUserAndStatus(User user, PaymentStatus status);

    void deleteByExpiresAtBeforeAndStatus(LocalDateTime expiryTime, PaymentStatus status);
}
