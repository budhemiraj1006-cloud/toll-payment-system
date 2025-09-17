package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Payment state machine to handle all payment states and their valid transitions
 * with callbacks for state changes and comprehensive validation
 */
@Service
@Transactional
public class PaymentStateMachine {
    
    private static final Logger logger = LoggerFactory.getLogger(PaymentStateMachine.class);
    
    @Autowired
    private TransactionRepository transactionRepository;
    
    @Autowired
    private NotificationService notificationService;
    
    // State transition callbacks registry
    private final Map<String, List<StateTransitionCallback>> stateCallbacks = new ConcurrentHashMap<>();
    
    // Valid state transitions
    private final Map<PaymentState, Set<PaymentState>> validTransitions = new HashMap<>();
    
    public PaymentStateMachine() {
        initializeValidTransitions();
        registerDefaultCallbacks();
    }
    
    /**
     * Initialize valid state transitions
     */
    private void initializeValidTransitions() {
        // INITIATED can transition to multiple states
        validTransitions.put(PaymentState.INITIATED, Set.of(
            PaymentState.AUTHORIZED, PaymentState.VALIDATION_FAILED, PaymentState.CANCELLED
        ));
        
        // AUTHORIZED can proceed to confirmation or fail
        validTransitions.put(PaymentState.AUTHORIZED, Set.of(
            PaymentState.CONFIRMATION_REQUIRED, PaymentState.PROCESSING, 
            PaymentState.AUTHORIZATION_FAILED, PaymentState.CANCELLED
        ));
        
        // CONFIRMATION_REQUIRED states
        validTransitions.put(PaymentState.CONFIRMATION_REQUIRED, Set.of(
            PaymentState.AWAITING_OTP, PaymentState.AWAITING_3D_SECURE,
            PaymentState.AWAITING_GATEWAY, PaymentState.PROCESSING, PaymentState.CANCELLED
        ));
        
        // OTP verification states
        validTransitions.put(PaymentState.AWAITING_OTP, Set.of(
            PaymentState.OTP_VERIFIED, PaymentState.OTP_FAILED, PaymentState.OTP_EXPIRED, PaymentState.CANCELLED
        ));
        
        validTransitions.put(PaymentState.OTP_VERIFIED, Set.of(
            PaymentState.PROCESSING, PaymentState.CANCELLED
        ));
        
        validTransitions.put(PaymentState.OTP_FAILED, Set.of(
            PaymentState.AWAITING_OTP, PaymentState.FAILED, PaymentState.CANCELLED
        ));
        
        // 3D Secure states
        validTransitions.put(PaymentState.AWAITING_3D_SECURE, Set.of(
            PaymentState.SECURE_3D_VERIFIED, PaymentState.SECURE_3D_FAILED, PaymentState.CANCELLED
        ));
        
        validTransitions.put(PaymentState.SECURE_3D_VERIFIED, Set.of(
            PaymentState.PROCESSING, PaymentState.CANCELLED
        ));
        
        // Gateway states
        validTransitions.put(PaymentState.AWAITING_GATEWAY, Set.of(
            PaymentState.GATEWAY_REDIRECT_COMPLETED, PaymentState.GATEWAY_FAILED, PaymentState.CANCELLED
        ));
        
        validTransitions.put(PaymentState.GATEWAY_REDIRECT_COMPLETED, Set.of(
            PaymentState.PROCESSING, PaymentState.CANCELLED
        ));
        
        // Processing states
        validTransitions.put(PaymentState.PROCESSING, Set.of(
            PaymentState.COMPLETED, PaymentState.FAILED, PaymentState.TIMEOUT
        ));
        
        // Completed state (can only be refunded)
        validTransitions.put(PaymentState.COMPLETED, Set.of(
            PaymentState.REFUND_INITIATED
        ));
        
        // Refund states
        validTransitions.put(PaymentState.REFUND_INITIATED, Set.of(
            PaymentState.REFUND_PROCESSING, PaymentState.REFUND_FAILED
        ));
        
        validTransitions.put(PaymentState.REFUND_PROCESSING, Set.of(
            PaymentState.REFUNDED, PaymentState.REFUND_FAILED
        ));
        
        // Failed states can potentially be retried
        validTransitions.put(PaymentState.FAILED, Set.of(
            PaymentState.RETRY_INITIATED, PaymentState.CANCELLED
        ));
        
        validTransitions.put(PaymentState.RETRY_INITIATED, Set.of(
            PaymentState.AUTHORIZED, PaymentState.FAILED, PaymentState.CANCELLED
        ));
        
        // Terminal states (no transitions allowed)
        validTransitions.put(PaymentState.CANCELLED, Set.of());
        validTransitions.put(PaymentState.REFUNDED, Set.of());
        validTransitions.put(PaymentState.TIMEOUT, Set.of());
        validTransitions.put(PaymentState.VALIDATION_FAILED, Set.of());
        validTransitions.put(PaymentState.AUTHORIZATION_FAILED, Set.of());
        validTransitions.put(PaymentState.OTP_EXPIRED, Set.of());
        validTransitions.put(PaymentState.SECURE_3D_FAILED, Set.of());
        validTransitions.put(PaymentState.GATEWAY_FAILED, Set.of());
        validTransitions.put(PaymentState.REFUND_FAILED, Set.of());
    }
    
    /**
     * Register default callbacks for state transitions
     */
    private void registerDefaultCallbacks() {
        // Logging callbacks
        registerCallback("*", "*", (context) -> {
            logger.info("Payment state transition: {} -> {} for transaction {}", 
                       context.getFromState(), context.getToState(), context.getTransactionId());
        });
        
        // Notification callbacks for important state changes
        registerCallback("*", PaymentState.COMPLETED.name(), this::handlePaymentCompleted);
        registerCallback("*", PaymentState.FAILED.name(), this::handlePaymentFailed);
        registerCallback("*", PaymentState.CANCELLED.name(), this::handlePaymentCancelled);
        registerCallback("*", PaymentState.REFUNDED.name(), this::handlePaymentRefunded);
        
        // Timeout handling
        registerCallback("*", PaymentState.TIMEOUT.name(), this::handlePaymentTimeout);
        
        // Retry handling
        registerCallback(PaymentState.FAILED.name(), PaymentState.RETRY_INITIATED.name(), this::handleRetryInitiated);
    }
    
    /**
     * Transition payment to new state with validation and callbacks
     */
    public PaymentStateTransitionResult transitionState(Long transactionId, PaymentState newState, 
                                                       String reason, Map<String, Object> metadata) {
        try {
            logger.info("Attempting state transition for transaction {} to state {}", transactionId, newState);
            
            // Fetch transaction
            Optional<Transaction> transactionOpt = transactionRepository.findById(transactionId);
            if (transactionOpt.isEmpty()) {
                return PaymentStateTransitionResult.failure("Transaction not found: " + transactionId);
            }
            
            Transaction transaction = transactionOpt.get();
            PaymentState currentState = mapTransactionStatusToPaymentState(transaction.getPaymentStatus());
            
            // Validate transition
            if (!isValidTransition(currentState, newState)) {
                String error = String.format("Invalid state transition from %s to %s for transaction %s", 
                                           currentState, newState, transactionId);
                logger.warn(error);
                return PaymentStateTransitionResult.failure(error);
            }
            
            // Perform state transition
            PaymentState previousState = currentState;
            Transaction.PaymentStatus newTransactionStatus = mapPaymentStateToTransactionStatus(newState);
            transaction.setPaymentStatus(newTransactionStatus);
            
            // Update transaction metadata if provided
            if (metadata != null && !metadata.isEmpty()) {
                updateTransactionMetadata(transaction, metadata);
            }
            
            // Save transaction
            transaction = transactionRepository.save(transaction);
            
            // Create transition context
            StateTransitionContext context = new StateTransitionContext(
                transactionId, previousState, newState, reason, metadata, transaction
            );
            
            // Execute callbacks
            executeCallbacks(context);
            
            logger.info("Successfully transitioned transaction {} from {} to {}", 
                       transactionId, previousState, newState);
            
            return PaymentStateTransitionResult.success("State transition successful", newState, transaction);
            
        } catch (Exception e) {
            logger.error("Failed to transition state for transaction {}", transactionId, e);
            return PaymentStateTransitionResult.failure("State transition failed: " + e.getMessage());
        }
    }
    
    /**
     * Get current payment state for transaction
     */
    public PaymentState getCurrentState(Long transactionId) {
        return transactionRepository.findById(transactionId)
                .map(transaction -> mapTransactionStatusToPaymentState(transaction.getPaymentStatus()))
                .orElse(PaymentState.UNKNOWN);
    }
    
    /**
     * Check if transition is valid
     */
    public boolean isValidTransition(PaymentState fromState, PaymentState toState) {
        Set<PaymentState> allowedStates = validTransitions.get(fromState);
        return allowedStates != null && allowedStates.contains(toState);
    }
    
    /**
     * Get valid next states for current state
     */
    public Set<PaymentState> getValidNextStates(PaymentState currentState) {
        return validTransitions.getOrDefault(currentState, Set.of());
    }
    
    /**
     * Check if state is terminal (no further transitions allowed)
     */
    public boolean isTerminalState(PaymentState state) {
        return validTransitions.get(state) == null || validTransitions.get(state).isEmpty();
    }
    
    /**
     * Register callback for state transitions
     */
    public void registerCallback(String fromState, String toState, StateTransitionCallback callback) {
        String key = fromState + "->" + toState;
        stateCallbacks.computeIfAbsent(key, k -> new ArrayList<>()).add(callback);
    }
    
    /**
     * Execute callbacks for state transition
     */
    private void executeCallbacks(StateTransitionContext context) {
        // Execute specific transition callbacks
        String specificKey = context.getFromState().name() + "->" + context.getToState().name();
        executeCallbacksForKey(specificKey, context);
        
        // Execute wildcard callbacks for any -> specific state
        String toStateKey = "*->" + context.getToState().name();
        executeCallbacksForKey(toStateKey, context);
        
        // Execute wildcard callbacks for specific -> any state
        String fromStateKey = context.getFromState().name() + "->*";
        executeCallbacksForKey(fromStateKey, context);
        
        // Execute global callbacks for any -> any
        String globalKey = "*->*";
        executeCallbacksForKey(globalKey, context);
    }
    
    private void executeCallbacksForKey(String key, StateTransitionContext context) {
        List<StateTransitionCallback> callbacks = stateCallbacks.get(key);
        if (callbacks != null) {
            for (StateTransitionCallback callback : callbacks) {
                try {
                    callback.onTransition(context);
                } catch (Exception e) {
                    logger.error("Error executing state transition callback for key {}", key, e);
                }
            }
        }
    }
    
    // Default callback handlers
    
    private void handlePaymentCompleted(StateTransitionContext context) {
        try {
            if (notificationService != null) {
                notificationService.sendUserNotification(
                    context.getTransaction().getUser().getId(),
                    "Payment completed successfully! Transaction ID: " + context.getTransactionId(),
                    "PAYMENT_SUCCESS"
                );
            }
        } catch (Exception e) {
            logger.error("Error handling payment completion notification", e);
        }
    }
    
    private void handlePaymentFailed(StateTransitionContext context) {
        try {
            if (notificationService != null) {
                notificationService.sendUserNotification(
                    context.getTransaction().getUser().getId(),
                    "Payment failed. Reason: " + context.getReason(),
                    "PAYMENT_FAILED"
                );
            }
        } catch (Exception e) {
            logger.error("Error handling payment failure notification", e);
        }
    }
    
    private void handlePaymentCancelled(StateTransitionContext context) {
        try {
            if (notificationService != null) {
                notificationService.sendUserNotification(
                    context.getTransaction().getUser().getId(),
                    "Payment cancelled. Transaction ID: " + context.getTransactionId(),
                    "PAYMENT_CANCELLED"
                );
            }
        } catch (Exception e) {
            logger.error("Error handling payment cancellation notification", e);
        }
    }
    
    private void handlePaymentRefunded(StateTransitionContext context) {
        try {
            if (notificationService != null) {
                notificationService.sendUserNotification(
                    context.getTransaction().getUser().getId(),
                    "Refund processed successfully! Transaction ID: " + context.getTransactionId(),
                    "REFUND_SUCCESS"
                );
            }
        } catch (Exception e) {
            logger.error("Error handling refund notification", e);
        }
    }
    
    private void handlePaymentTimeout(StateTransitionContext context) {
        try {
            if (notificationService != null) {
                notificationService.sendAdminAlert(
                    "Payment timeout for transaction: " + context.getTransactionId(),
                    "PAYMENT_TIMEOUT",
                    "WARNING"
                );
            }
        } catch (Exception e) {
            logger.error("Error handling payment timeout alert", e);
        }
    }
    
    private void handleRetryInitiated(StateTransitionContext context) {
        logger.info("Payment retry initiated for transaction: {}", context.getTransactionId());
        // Additional retry logic can be added here
    }
    
    // Helper methods
    
    private PaymentState mapTransactionStatusToPaymentState(Transaction.PaymentStatus status) {
        return switch (status) {
            case PENDING -> PaymentState.INITIATED;
            case COMPLETED -> PaymentState.COMPLETED;
            case FAILED -> PaymentState.FAILED;
            case CANCELLED -> PaymentState.CANCELLED;
            case REFUNDED -> PaymentState.REFUNDED;
            default -> PaymentState.UNKNOWN;
        };
    }
    
    private Transaction.PaymentStatus mapPaymentStateToTransactionStatus(PaymentState state) {
        return switch (state) {
            case INITIATED, AUTHORIZED, CONFIRMATION_REQUIRED, AWAITING_OTP, AWAITING_3D_SECURE, 
                 AWAITING_GATEWAY, PROCESSING, OTP_VERIFIED, SECURE_3D_VERIFIED, 
                 GATEWAY_REDIRECT_COMPLETED -> Transaction.PaymentStatus.PENDING;
            case COMPLETED -> Transaction.PaymentStatus.COMPLETED;
            case FAILED, VALIDATION_FAILED, AUTHORIZATION_FAILED, OTP_FAILED, OTP_EXPIRED,
                 SECURE_3D_FAILED, GATEWAY_FAILED, TIMEOUT, REFUND_FAILED -> Transaction.PaymentStatus.FAILED;
            case CANCELLED -> Transaction.PaymentStatus.CANCELLED;
            case REFUNDED -> Transaction.PaymentStatus.REFUNDED;
            case RETRY_INITIATED -> Transaction.PaymentStatus.PENDING;
            case REFUND_INITIATED, REFUND_PROCESSING -> Transaction.PaymentStatus.PENDING;
            default -> Transaction.PaymentStatus.PENDING;
        };
    }
    
    private void updateTransactionMetadata(Transaction transaction, Map<String, Object> metadata) {
        // Implementation would depend on how you store metadata in Transaction entity
        // This is a placeholder for metadata update logic
        logger.debug("Updating transaction metadata for transaction: {}", transaction.getId());
    }
    
    // Enums and inner classes
    
    public enum PaymentState {
        // Initial states
        INITIATED, AUTHORIZED, VALIDATION_FAILED, AUTHORIZATION_FAILED,
        
        // Confirmation states
        CONFIRMATION_REQUIRED, AWAITING_OTP, AWAITING_3D_SECURE, AWAITING_GATEWAY,
        
        // Verification states
        OTP_VERIFIED, OTP_FAILED, OTP_EXPIRED,
        SECURE_3D_VERIFIED, SECURE_3D_FAILED,
        GATEWAY_REDIRECT_COMPLETED, GATEWAY_FAILED,
        
        // Processing states
        PROCESSING, COMPLETED, FAILED, TIMEOUT,
        
        // Cancellation states
        CANCELLED,
        
        // Refund states
        REFUND_INITIATED, REFUND_PROCESSING, REFUNDED, REFUND_FAILED,
        
        // Retry states
        RETRY_INITIATED,
        
        // Unknown state
        UNKNOWN
    }
    
    public static class StateTransitionContext {
        private final Long transactionId;
        private final PaymentState fromState;
        private final PaymentState toState;
        private final String reason;
        private final Map<String, Object> metadata;
        private final Transaction transaction;
        private final LocalDateTime timestamp;
        
        public StateTransitionContext(Long transactionId, PaymentState fromState, PaymentState toState,
                                    String reason, Map<String, Object> metadata, Transaction transaction) {
            this.transactionId = transactionId;
            this.fromState = fromState;
            this.toState = toState;
            this.reason = reason;
            this.metadata = metadata != null ? new HashMap<>(metadata) : new HashMap<>();
            this.transaction = transaction;
            this.timestamp = LocalDateTime.now();
        }
        
        // Getters
        public Long getTransactionId() { return transactionId; }
        public PaymentState getFromState() { return fromState; }
        public PaymentState getToState() { return toState; }
        public String getReason() { return reason; }
        public Map<String, Object> getMetadata() { return metadata; }
        public Transaction getTransaction() { return transaction; }
        public LocalDateTime getTimestamp() { return timestamp; }
    }
    
    @FunctionalInterface
    public interface StateTransitionCallback {
        void onTransition(StateTransitionContext context);
    }
    
    public static class PaymentStateTransitionResult {
        private final boolean success;
        private final String message;
        private final PaymentState newState;
        private final Transaction transaction;
        private final String errorCode;
        
        private PaymentStateTransitionResult(boolean success, String message, PaymentState newState, 
                                           Transaction transaction, String errorCode) {
            this.success = success;
            this.message = message;
            this.newState = newState;
            this.transaction = transaction;
            this.errorCode = errorCode;
        }
        
        public static PaymentStateTransitionResult success(String message, PaymentState newState, Transaction transaction) {
            return new PaymentStateTransitionResult(true, message, newState, transaction, null);
        }
        
        public static PaymentStateTransitionResult failure(String message) {
            return new PaymentStateTransitionResult(false, message, null, null, "STATE_TRANSITION_FAILED");
        }
        
        public static PaymentStateTransitionResult failure(String message, String errorCode) {
            return new PaymentStateTransitionResult(false, message, null, null, errorCode);
        }
        
        // Getters
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public PaymentState getNewState() { return newState; }
        public Transaction getTransaction() { return transaction; }
        public String getErrorCode() { return errorCode; }
    }
}
