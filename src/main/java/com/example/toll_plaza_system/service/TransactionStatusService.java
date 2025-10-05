package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Service to handle transaction status changes with proper business logic
 * Manages when to show PENDING vs FAILED/SUCCESS based on the nature of the status change
 */
@Service
@Transactional
public class TransactionStatusService {

    private static final Logger logger = LoggerFactory.getLogger(TransactionStatusService.class);

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private EmailService emailService;

    @Autowired
    private SmsService smsService;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    /**
     * Handle user-initiated payment cancellation
     * This should show as FAILED, not PENDING
     */
    public void handleUserCancellation(Long transactionId, String reason) {
        try {
            Transaction transaction = transactionRepository.findById(transactionId)
                    .orElseThrow(() -> new IllegalArgumentException("Transaction not found: " + transactionId));

            // User cancellation is treated as FAILED, not CANCELLED or PENDING
            transaction.setPaymentStatus(Transaction.PaymentStatus.FAILED);
            transaction.setFailureReason("Cancelled by user: " + reason);
            transactionRepository.save(transaction);

            // Send failure notification
            sendPaymentStatusNotification(transaction, "FAILED");

            // Publish event for admin dashboard updates
            publishTransactionStatusChangeEvent(transaction, "USER_CANCELLATION");

            logger.info("User cancelled payment - Transaction {} marked as FAILED", transactionId);

        } catch (Exception e) {
            logger.error("Error handling user cancellation for transaction: {}", transactionId, e);
        }
    }

    /**
     * Handle system/network issues
     * These should show as PENDING initially, then resolve to SUCCESS or FAILED
     */
    public void handleSystemNetworkIssue(Long transactionId, String issueDescription) {
        try {
            Transaction transaction = transactionRepository.findById(transactionId)
                    .orElseThrow(() -> new IllegalArgumentException("Transaction not found: " + transactionId));

            // System issues keep status as PENDING
            transaction.setPaymentStatus(Transaction.PaymentStatus.PENDING);
            transaction.setFailureReason("System/Network issue: " + issueDescription);
            transactionRepository.save(transaction);

            logger.info("System/Network issue for transaction {} - status remains PENDING", transactionId);

        } catch (Exception e) {
            logger.error("Error handling system issue for transaction: {}", transactionId, e);
        }
    }

    /**
     * Handle successful payment completion
     */
    public void handlePaymentSuccess(Long transactionId, String gatewayTransactionId) {
        try {
            Transaction transaction = transactionRepository.findById(transactionId)
                    .orElseThrow(() -> new IllegalArgumentException("Transaction not found: " + transactionId));

            transaction.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
            transaction.setPaymentGatewayTransactionId(gatewayTransactionId);
            transaction.setTransactionTime(LocalDateTime.now());
            transactionRepository.save(transaction);

            // Send success notification
            sendPaymentStatusNotification(transaction, "SUCCESS");

            // Publish event for admin dashboard updates
            publishTransactionStatusChangeEvent(transaction, "PAYMENT_SUCCESS");

            logger.info("Payment completed successfully - Transaction {} marked as COMPLETED", transactionId);

        } catch (Exception e) {
            logger.error("Error handling payment success for transaction: {}", transactionId, e);
        }
    }

    /**
     * Handle payment failure (not user cancellation)
     */
    public void handlePaymentFailure(Long transactionId, String failureReason) {
        try {
            Transaction transaction = transactionRepository.findById(transactionId)
                    .orElseThrow(() -> new IllegalArgumentException("Transaction not found: " + transactionId));

            transaction.setPaymentStatus(Transaction.PaymentStatus.FAILED);
            transaction.setFailureReason("Payment processing failed: " + failureReason);
            transactionRepository.save(transaction);

            // Send failure notification
            sendPaymentStatusNotification(transaction, "FAILED");

            // Publish event for admin dashboard updates
            publishTransactionStatusChangeEvent(transaction, "PAYMENT_FAILURE");

            logger.info("Payment failed - Transaction {} marked as FAILED", transactionId);

        } catch (Exception e) {
            logger.error("Error handling payment failure for transaction: {}", transactionId, e);
        }
    }

    /**
     * Resolve pending transaction to final status
     * Used when system/network issues are resolved
     */
    public void resolvePendingTransaction(Long transactionId, boolean success, String resolution) {
        try {
            Transaction transaction = transactionRepository.findById(transactionId)
                    .orElseThrow(() -> new IllegalArgumentException("Transaction not found: " + transactionId));

            if (transaction.getPaymentStatus() != Transaction.PaymentStatus.PENDING) {
                logger.warn("Attempting to resolve non-pending transaction: {}", transactionId);
                return;
            }

            if (success) {
                transaction.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
                sendPaymentStatusNotification(transaction, "SUCCESS");
                publishTransactionStatusChangeEvent(transaction, "PENDING_RESOLVED_SUCCESS");
            } else {
                transaction.setPaymentStatus(Transaction.PaymentStatus.FAILED);
                transaction.setFailureReason("Resolved from pending: " + resolution);
                sendPaymentStatusNotification(transaction, "FAILED");
                publishTransactionStatusChangeEvent(transaction, "PENDING_RESOLVED_FAILURE");
            }

            transactionRepository.save(transaction);
            logger.info("Pending transaction {} resolved to {}", transactionId, 
                       success ? "SUCCESS" : "FAILED");

        } catch (Exception e) {
            logger.error("Error resolving pending transaction: {}", transactionId, e);
        }
    }

    /**
     * Send email/SMS notification for payment status changes
     */
    private void sendPaymentStatusNotification(Transaction transaction, String status) {
        try {
            User user = transaction.getUser();
            if (user == null || user.getEmail() == null) return;

            String transactionDate = transaction.getTransactionTime().format(
                    DateTimeFormatter.ofPattern("MMMM dd, yyyy 'at' hh:mm a"));

            String tollPlazaName = transaction.getTollPlaza() != null ?
                    transaction.getTollPlaza().getName() : "N/A";
            String vehicleNumber = transaction.getVehicle() != null ?
                    transaction.getVehicle().getLicensePlate() : "N/A";
            String location = transaction.getTollPlaza() != null ?
                    transaction.getTollPlaza().getLocation() : "N/A";
            String state = transaction.getTollPlaza() != null ?
                    transaction.getTollPlaza().getState() : "N/A";

            if ("SUCCESS".equals(status)) {
                emailService.sendPaymentSuccessEmail(
                        user.getEmail(),
                        user.getFullName(),
                        transaction.getId().toString(),
                        transactionDate,
                        transaction.getAmount().doubleValue(),
                        tollPlazaName,
                        location,
                        state,
                        vehicleNumber
                );

                // SMS notification
                if (user.getPhoneNumber() != null && smsService != null) {
                    String message = String.format(
                            "Payment successful! Transaction %s for ₹%.2f at %s. Thank you!",
                            transaction.getId(),
                            transaction.getAmount(),
                            tollPlazaName
                    );
                    smsService.sendSms(user.getPhoneNumber(), message);
                }

            } else if ("FAILED".equals(status)) {
                emailService.sendPaymentFailureEmail(
                        user.getEmail(),
                        user.getFullName(),
                        transaction.getId().toString(),
                        transactionDate,
                        transaction.getAmount().doubleValue(),
                        tollPlazaName,
                        location,
                        state,
                        vehicleNumber,
                        transaction.getFailureReason(),
                        "No refund required - Payment was not processed"
                );

                // SMS notification
                if (user.getPhoneNumber() != null && smsService != null) {
                    String message = String.format(
                            "Payment failed for transaction %s. Amount: ₹%.2f. Reason: %s",
                            transaction.getId(),
                            transaction.getAmount(),
                            transaction.getFailureReason()
                    );
                    smsService.sendSms(user.getPhoneNumber(), message);
                }
            }

        } catch (Exception e) {
            logger.error("Failed to send payment status notification for transaction: {}",
                    transaction.getId(), e);
        }
    }

    /**
     * Publish event for admin dashboard real-time updates
     */
    private void publishTransactionStatusChangeEvent(Transaction transaction, String eventType) {
        try {
            TransactionStatusChangeEvent event = new TransactionStatusChangeEvent(
                    transaction.getId(),
                    transaction.getPaymentStatus(),
                    eventType,
                    transaction.getUser().getId(),
                    transaction.getAmount(),
                    LocalDateTime.now()
            );
            eventPublisher.publishEvent(event);
        } catch (Exception e) {
            logger.error("Failed to publish transaction status change event: {}", 
                        transaction.getId(), e);
        }
    }

    /**
     * Get display-friendly transaction status for frontend
     */
    public String getDisplayStatus(Transaction transaction) {
        if (transaction == null) return "UNKNOWN";

        Transaction.PaymentStatus status = transaction.getPaymentStatus();
        String failureReason = transaction.getFailureReason();

        switch (status) {
            case COMPLETED:
                return "SUCCESS";
            case FAILED:
                // If failed due to user cancellation, still show as FAILED
                return "FAILED";
            case PENDING:
                // Only show PENDING for genuine system/network issues
                if (failureReason != null && 
                    (failureReason.contains("System") || failureReason.contains("Network"))) {
                    return "PENDING";
                }
                // If no system issue reason, treat as FAILED
                return "FAILED";
            case CANCELLED:
                // Legacy status - should be treated as FAILED now
                return "FAILED";
            default:
                return status.toString();
        }
    }

    /**
     * Event class for transaction status changes
     */
    public static class TransactionStatusChangeEvent {
        private final Long transactionId;
        private final Transaction.PaymentStatus status;
        private final String eventType;
        private final Long userId;
        private final java.math.BigDecimal amount;
        private final LocalDateTime timestamp;

        public TransactionStatusChangeEvent(Long transactionId, Transaction.PaymentStatus status, 
                                          String eventType, Long userId, java.math.BigDecimal amount, 
                                          LocalDateTime timestamp) {
            this.transactionId = transactionId;
            this.status = status;
            this.eventType = eventType;
            this.userId = userId;
            this.amount = amount;
            this.timestamp = timestamp;
        }

        // Getters
        public Long getTransactionId() { return transactionId; }
        public Transaction.PaymentStatus getStatus() { return status; }
        public String getEventType() { return eventType; }
        public Long getUserId() { return userId; }
        public java.math.BigDecimal getAmount() { return amount; }
        public LocalDateTime getTimestamp() { return timestamp; }
    }
}