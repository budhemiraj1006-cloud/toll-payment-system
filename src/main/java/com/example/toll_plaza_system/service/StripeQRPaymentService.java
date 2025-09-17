package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.config.StripeConfig;
import com.example.toll_plaza_system.entity.PaymentStatus;
import com.example.toll_plaza_system.entity.QRPaymentSession;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.repository.QRPaymentSessionRepository;
import com.google.zxing.WriterException;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class StripeQRPaymentService {

    private static final Logger logger = LoggerFactory.getLogger(StripeQRPaymentService.class);

    @Autowired
    private StripeConfig stripeConfig;

    @Autowired
    private QRCodeService qrCodeService;

    @Autowired
    private QRPaymentSessionRepository qrPaymentSessionRepository;

    @Value("${app.base.url}")
    private String baseUrl;

    /**
     * Create a QR payment session with Stripe
     * @param user The user making the payment
     * @param amount Payment amount
     * @param description Payment description
     * @return Created QR payment session
     * @throws StripeException if Stripe API call fails
     * @throws WriterException if QR code generation fails
     * @throws IOException if QR code generation fails
     */
    @Transactional
    public QRPaymentSession createQRPaymentSession(User user, BigDecimal amount, String description) 
            throws StripeException, WriterException, IOException {
        
        // Generate unique session ID
        String sessionId = UUID.randomUUID().toString();
        
        // Convert amount to Stripe's smallest currency unit (paise for INR)
        long stripeAmount = stripeConfig.convertToStripeAmount(amount.doubleValue());
        
        // Create Stripe checkout session
        SessionCreateParams params = SessionCreateParams.builder()
                .addPaymentMethodType(SessionCreateParams.PaymentMethodType.CARD)
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(baseUrl + "/qr-payment/success?session_id={CHECKOUT_SESSION_ID}")
                .setCancelUrl(baseUrl + "/qr-payment/cancel?session_id=" + sessionId)
                .addLineItem(
                    SessionCreateParams.LineItem.builder()
                        .setQuantity(1L)
                        .setPriceData(
                            SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency(stripeConfig.getCurrency())
                                .setUnitAmount(stripeAmount)
                                .setProductData(
                                    SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                        .setName(description != null ? description : "Toll Payment")
                                        .setDescription("QR Code Payment for Toll Plaza")
                                        .build()
                                )
                                .build()
                        )
                        .build()
                )
                .setCustomerEmail(user.getEmail())
                .putMetadata("user_id", user.getId().toString())
                .putMetadata("session_id", sessionId)
                .putMetadata("amount", amount.toString())
                .build();

        Session stripeSession = Session.create(params);
        
        // Create QR payment session entity
        QRPaymentSession qrPaymentSession = new QRPaymentSession(
            sessionId, user, amount, stripeSession.getUrl(), description
        );
        qrPaymentSession.setStripeSessionId(stripeSession.getId());
        qrPaymentSession.setCustomerEmail(user.getEmail());
        
        // Store the payment URL for QR code generation on demand
        // This avoids database column size issues with large Base64 images
        qrPaymentSession.setQrCodeData(stripeSession.getUrl());
        
        // Save to database
        QRPaymentSession savedSession = qrPaymentSessionRepository.save(qrPaymentSession);
        
        logger.info("Created QR payment session {} for user {} with amount {}", 
                   sessionId, user.getId(), amount);
        
        return savedSession;
    }

    /**
     * Get QR payment session by session ID
     * @param sessionId Session ID
     * @return QR payment session if found
     */
    public QRPaymentSession getPaymentSession(String sessionId) {
        return qrPaymentSessionRepository.findBySessionId(sessionId).orElse(null);
    }

    /**
     * Get QR payment session by Stripe session ID
     * @param stripeSessionId Stripe session ID
     * @return QR payment session if found
     */
    public QRPaymentSession getPaymentSessionByStripeId(String stripeSessionId) {
        return qrPaymentSessionRepository.findByStripeSessionId(stripeSessionId).orElse(null);
    }

    /**
     * Update payment session status
     * @param sessionId Session ID
     * @param status New status
     * @param failureReason Failure reason if applicable
     * @return Updated session
     */
    @Transactional
    public QRPaymentSession updatePaymentStatus(String sessionId, PaymentStatus status, String failureReason) {
        QRPaymentSession session = qrPaymentSessionRepository.findBySessionId(sessionId).orElse(null);
        if (session != null) {
            session.setStatus(status);
            if (failureReason != null) {
                session.setFailureReason(failureReason);
            }
            if (status == PaymentStatus.COMPLETED) {
                session.setPaidAt(LocalDateTime.now());
            }
            return qrPaymentSessionRepository.save(session);
        }
        return null;
    }

    /**
     * Get user's recent QR payment sessions
     * @param user User
     * @param limit Maximum number of sessions to return
     * @return List of recent sessions
     */
    public List<QRPaymentSession> getUserRecentSessions(User user, int limit) {
        List<QRPaymentSession> sessions = qrPaymentSessionRepository.findByUserOrderByCreatedAtDesc(user);
        return sessions.stream().limit(limit).toList();
    }

    /**
     * Process successful payment from Stripe webhook
     * @param stripeSessionId Stripe session ID
     * @return Updated payment session
     */
    @Transactional
    public QRPaymentSession processSuccessfulPayment(String stripeSessionId) {
        QRPaymentSession session = getPaymentSessionByStripeId(stripeSessionId);
        if (session != null && session.getStatus() == PaymentStatus.PENDING) {
            session.setStatus(PaymentStatus.COMPLETED);
            session.setPaidAt(LocalDateTime.now());
            
            QRPaymentSession updatedSession = qrPaymentSessionRepository.save(session);
            
            logger.info("Processed successful QR payment for session {} (Stripe: {})", 
                       session.getSessionId(), stripeSessionId);
            
            return updatedSession;
        }
        return session;
    }

    /**
     * Process failed payment
     * @param sessionId Session ID
     * @param reason Failure reason
     * @return Updated payment session
     */
    @Transactional
    public QRPaymentSession processFailedPayment(String sessionId, String reason) {
        return updatePaymentStatus(sessionId, PaymentStatus.FAILED, reason);
    }

    /**
     * Process cancelled payment
     * @param sessionId Session ID
     * @return Updated payment session
     */
    @Transactional
    public QRPaymentSession processCancelledPayment(String sessionId) {
        return updatePaymentStatus(sessionId, PaymentStatus.CANCELLED, "Payment cancelled by user");
    }

    /**
     * Clean up expired payment sessions
     * @return Number of cleaned up sessions
     */
    @Transactional
    public int cleanupExpiredSessions() {
        List<QRPaymentSession> expiredSessions = qrPaymentSessionRepository
            .findExpiredPendingSessions(LocalDateTime.now());
        
        int count = expiredSessions.size();
        for (QRPaymentSession session : expiredSessions) {
            session.setStatus(PaymentStatus.EXPIRED);
            qrPaymentSessionRepository.save(session);
        }
        
        logger.info("Cleaned up {} expired QR payment sessions", count);
        return count;
    }
}
