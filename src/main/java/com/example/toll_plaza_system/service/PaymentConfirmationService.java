package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.entity.*;
import com.example.toll_plaza_system.repository.*;
import com.example.toll_plaza_system.dto.PaymentRequest;
import com.example.toll_plaza_system.dto.PaymentResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Payment confirmation workflow service that handles multi-step confirmation
 * including OTP verification, 3D secure authentication, and payment gateway callbacks
 */
@Service
@Transactional
public class PaymentConfirmationService {
    
    private static final Logger logger = LoggerFactory.getLogger(PaymentConfirmationService.class);
    
    // Configuration constants
    private static final int OTP_LENGTH = 6;
    private static final int OTP_VALIDITY_MINUTES = 10;
    private static final int PAYMENT_CONFIRMATION_TIMEOUT_MINUTES = 15;
    private static final int MAX_OTP_ATTEMPTS = 3;
    private static final int MAX_PAYMENT_RETRY_ATTEMPTS = 3;
    
    // In-memory storage for confirmation sessions (in production, use Redis or database)
    private final Map<String, PaymentConfirmationSession> confirmationSessions = new ConcurrentHashMap<>();
    private final Map<String, OTPSession> otpSessions = new ConcurrentHashMap<>();
    
    // Scheduled executor for cleanup tasks
    private final ScheduledExecutorService scheduledExecutor = Executors.newScheduledThreadPool(2);
    
    @Autowired
    private PaymentValidationService paymentValidationService;
    
    @Autowired
    private TransactionRepository transactionRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private NotificationService notificationService;
    
    @Autowired
    private EmailService emailService;
    
    @Autowired
    private SmsService smsService;
    
    @Autowired
    private PaymentWorkflowService paymentWorkflowService;
    
    @Autowired
    private TransactionStatusService transactionStatusService;
    
    public PaymentConfirmationService() {
        // Start cleanup task to remove expired sessions
        scheduledExecutor.scheduleAtFixedRate(this::cleanupExpiredSessions, 1, 5, TimeUnit.MINUTES);
    }
    
    /**
     * Initiate payment confirmation process
     */
    public PaymentConfirmationResult initiatePaymentConfirmation(PaymentRequest request, User user) {
        logger.info("Initiating payment confirmation for user: {}", user.getUsername());
        
        try {
            // Step 1: Validate payment request
            PaymentValidationService.PaymentValidationResult validationResult = 
                paymentValidationService.validatePayment(request, user);
            
            if (!validationResult.isValid()) {
                return PaymentConfirmationResult.failure(validationResult.getErrors());
            }
            
            // Step 2: Create confirmation session
            String sessionId = generateSessionId();
            PaymentConfirmationSession session = new PaymentConfirmationSession(
                sessionId, request, user, validationResult);
            
            confirmationSessions.put(sessionId, session);
            
            // Step 3: Create pending transaction
            Transaction transaction = createPendingTransaction(validationResult, request);
            session.setTransactionId(transaction.getId());
            
            // Step 4: Determine confirmation method based on payment method and amount
            ConfirmationMethod method = determineConfirmationMethod(request, validationResult.getValidatedAmount());
            session.setConfirmationMethod(method);
            
            // Step 5: Initiate confirmation based on method
            PaymentConfirmationResult result = initiateConfirmationMethod(session, method);
            result.setSessionId(sessionId);
            result.setTransactionId(transaction.getId());
            
            // Step 6: Schedule timeout cleanup
            scheduleSessionTimeout(sessionId);
            
            logger.info("Payment confirmation initiated successfully. Session: {}, Method: {}", 
                       sessionId, method);
            
            return result;
            
        } catch (Exception e) {
            logger.error("Failed to initiate payment confirmation", e);
            return PaymentConfirmationResult.failure("Payment confirmation initiation failed: " + e.getMessage());
        }
    }
    
    /**
     * Handle OTP verification
     */
    public PaymentConfirmationResult verifyOTP(String sessionId, String otp) {
        logger.info("Verifying OTP for session: {}", sessionId);
        
        PaymentConfirmationSession session = confirmationSessions.get(sessionId);
        if (session == null || session.isExpired()) {
            return PaymentConfirmationResult.failure("Session expired or not found");
        }
        
        OTPSession otpSession = otpSessions.get(sessionId);
        if (otpSession == null || otpSession.isExpired()) {
            return PaymentConfirmationResult.failure("OTP session expired");
        }
        
        if (otpSession.getAttempts() >= MAX_OTP_ATTEMPTS) {
            return PaymentConfirmationResult.failure("Maximum OTP attempts exceeded");
        }
        
        otpSession.incrementAttempts();
        
        if (!otpSession.getOtp().equals(otp)) {
            logger.warn("Invalid OTP attempt for session: {}", sessionId);
            return PaymentConfirmationResult.failure("Invalid OTP");
        }
        
        // OTP verified successfully
        session.setOtpVerified(true);
        otpSessions.remove(sessionId); // Clean up OTP session
        
        logger.info("OTP verified successfully for session: {}", sessionId);
        
        // Proceed to next step or complete payment
        return proceedToPaymentExecution(session);
    }
    
    /**
     * Resend OTP
     */
    public PaymentConfirmationResult resendOTP(String sessionId) {
        logger.info("Resending OTP for session: {}", sessionId);
        
        PaymentConfirmationSession session = confirmationSessions.get(sessionId);
        if (session == null || session.isExpired()) {
            return PaymentConfirmationResult.failure("Session expired or not found");
        }
        
        // Generate new OTP
        String newOtp = generateOTP();
        OTPSession otpSession = new OTPSession(newOtp, sessionId);
        otpSessions.put(sessionId, otpSession);
        
        // Send OTP
        boolean sent = sendOTP(session.getUser(), newOtp, session.getValidationResult().getValidatedAmount());
        
        if (sent) {
            logger.info("OTP resent successfully for session: {}", sessionId);
            return PaymentConfirmationResult.success("OTP resent successfully", sessionId);
        } else {
            return PaymentConfirmationResult.failure("Failed to send OTP");
        }
    }
    
    /**
     * Handle payment gateway callback
     */
    public PaymentConfirmationResult handleGatewayCallback(String sessionId, Map<String, String> callbackData) {
        logger.info("Handling gateway callback for session: {}", sessionId);
        
        PaymentConfirmationSession session = confirmationSessions.get(sessionId);
        if (session == null) {
            logger.warn("Session not found for gateway callback: {}", sessionId);
            return PaymentConfirmationResult.failure("Session not found");
        }
        
        try {
            // Process gateway response
            String status = callbackData.get("status");
            String gatewayTransactionId = callbackData.get("transaction_id");
            String signature = callbackData.get("signature");
            
            // Update transaction with gateway details
            Optional<Transaction> transactionOpt = transactionRepository.findById(session.getTransactionId());
            if (transactionOpt.isPresent()) {
                Transaction transaction = transactionOpt.get();
                transaction.setPaymentGatewayTransactionId(gatewayTransactionId);
                transaction.setGatewaySignature(signature);
                
                if ("success".equalsIgnoreCase(status)) {
                    // Use TransactionStatusService for success handling
                    transactionStatusService.handlePaymentSuccess(transaction.getId(), gatewayTransactionId);
                    
                    session.setPaymentStatus(PaymentStatus.COMPLETED);
                    
                    // Complete payment workflow
                    completePaymentWorkflow(session, transaction);
                    
                    logger.info("Payment completed successfully for session: {}", sessionId);
                    return PaymentConfirmationResult.success("Payment completed successfully", sessionId);
                    
                } else {
                    // Use TransactionStatusService for failure handling (system/network issues)
                    transactionStatusService.handlePaymentFailure(transaction.getId(), "Gateway error: " + status);
                    
                    session.setPaymentStatus(PaymentStatus.FAILED);
                    
                    logger.warn("Payment failed via gateway callback for session: {}, status: {}", sessionId, status);
                    return PaymentConfirmationResult.failure("Payment failed: " + status);
                }
            } else {
                return PaymentConfirmationResult.failure("Transaction not found");
            }
            
        } catch (Exception e) {
            logger.error("Error processing gateway callback for session: {}", sessionId, e);
            return PaymentConfirmationResult.failure("Gateway callback processing failed");
        }
    }
    
    /**
     * Get payment confirmation status
     */
    public PaymentConfirmationStatus getConfirmationStatus(String sessionId) {
        PaymentConfirmationSession session = confirmationSessions.get(sessionId);
        if (session == null) {
            return new PaymentConfirmationStatus(sessionId, PaymentStatus.NOT_FOUND, "Session not found");
        }
        
        if (session.isExpired()) {
            return new PaymentConfirmationStatus(sessionId, PaymentStatus.EXPIRED, "Session expired");
        }
        
        return new PaymentConfirmationStatus(
            sessionId, 
            session.getPaymentStatus(), 
            session.getStatusMessage(),
            session.getTransactionId(),
            session.getConfirmationMethod(),
            session.isOtpVerified()
        );
    }
    
    /**
     * Cancel payment confirmation
     */
    public PaymentConfirmationResult cancelPaymentConfirmation(String sessionId) {
        logger.info("User cancelling payment confirmation for session: {}", sessionId);
        
        PaymentConfirmationSession session = confirmationSessions.get(sessionId);
        if (session == null) {
            return PaymentConfirmationResult.failure("Session not found");
        }
        
        try {
            // Update transaction status using TransactionStatusService
            if (session.getTransactionId() != null) {
                transactionStatusService.handleUserCancellation(session.getTransactionId(), "User cancelled payment");
            }
            
            // Update session status
            session.setPaymentStatus(PaymentStatus.FAILED);
            
            // Clean up sessions
            confirmationSessions.remove(sessionId);
            otpSessions.remove(sessionId);
            
            logger.info("Payment confirmation cancelled by user for session: {} - marked as FAILED", sessionId);
            return PaymentConfirmationResult.success("Payment cancelled successfully", sessionId);
            
        } catch (Exception e) {
            logger.error("Error cancelling payment confirmation for session: {}", sessionId, e);
            return PaymentConfirmationResult.failure("Failed to cancel payment confirmation");
        }
    }
    
    // Private helper methods
    
    private ConfirmationMethod determineConfirmationMethod(PaymentRequest request, BigDecimal amount) {
        String paymentMethod = request.getPaymentMethod().toUpperCase();
        
        // High-value transactions require OTP
        if (amount.compareTo(new BigDecimal("1000.00")) > 0) {
            return ConfirmationMethod.OTP_SMS;
        }
        
        // Electronic payments might require 3D secure
        if (List.of("CARD", "NETBANKING").contains(paymentMethod)) {
            return ConfirmationMethod.GATEWAY_3D_SECURE;
        }
        
        // UPI payments use gateway confirmation
        if ("UPI".equals(paymentMethod)) {
            return ConfirmationMethod.GATEWAY_REDIRECT;
        }
        
        // Wallet payments for small amounts can be instant
        if ("WALLET".equals(paymentMethod) && amount.compareTo(new BigDecimal("500.00")) <= 0) {
            return ConfirmationMethod.INSTANT;
        }
        
        // Default to OTP for security
        return ConfirmationMethod.OTP_SMS;
    }
    
    private PaymentConfirmationResult initiateConfirmationMethod(PaymentConfirmationSession session, 
                                                               ConfirmationMethod method) {
        switch (method) {
            case OTP_SMS:
                return initiateOTPConfirmation(session);
            case OTP_EMAIL:
                return initiateEmailOTPConfirmation(session);
            case GATEWAY_3D_SECURE:
                return initiateGateway3DSecure(session);
            case GATEWAY_REDIRECT:
                return initiateGatewayRedirect(session);
            case INSTANT:
                return executeInstantPayment(session);
            default:
                return PaymentConfirmationResult.failure("Unsupported confirmation method");
        }
    }
    
    private PaymentConfirmationResult initiateOTPConfirmation(PaymentConfirmationSession session) {
        String otp = generateOTP();
        OTPSession otpSession = new OTPSession(otp, session.getSessionId());
        otpSessions.put(session.getSessionId(), otpSession);
        
        boolean sent = sendOTP(session.getUser(), otp, session.getValidationResult().getValidatedAmount());
        
        if (sent) {
            session.setPaymentStatus(PaymentStatus.AWAITING_OTP);
            return PaymentConfirmationResult.success("OTP sent to your registered mobile number", session.getSessionId());
        } else {
            return PaymentConfirmationResult.failure("Failed to send OTP");
        }
    }
    
    private PaymentConfirmationResult initiateEmailOTPConfirmation(PaymentConfirmationSession session) {
        String otp = generateOTP();
        OTPSession otpSession = new OTPSession(otp, session.getSessionId());
        otpSessions.put(session.getSessionId(), otpSession);
        
        boolean sent = sendEmailOTP(session.getUser(), otp, session.getValidationResult().getValidatedAmount());
        
        if (sent) {
            session.setPaymentStatus(PaymentStatus.AWAITING_OTP);
            return PaymentConfirmationResult.success("OTP sent to your registered email", session.getSessionId());
        } else {
            return PaymentConfirmationResult.failure("Failed to send email OTP");
        }
    }
    
    private PaymentConfirmationResult initiateGateway3DSecure(PaymentConfirmationSession session) {
        // Implement 3D secure initiation
        session.setPaymentStatus(PaymentStatus.AWAITING_3D_SECURE);
        
        String redirectUrl = "/api/payments/3d-secure?session=" + session.getSessionId();
        PaymentConfirmationResult result = PaymentConfirmationResult.success("Redirecting to 3D Secure", session.getSessionId());
        result.setRedirectUrl(redirectUrl);
        return result;
    }
    
    private PaymentConfirmationResult initiateGatewayRedirect(PaymentConfirmationSession session) {
        // Implement gateway redirect
        session.setPaymentStatus(PaymentStatus.AWAITING_GATEWAY);
        
        String redirectUrl = "/api/payments/gateway-redirect?session=" + session.getSessionId();
        PaymentConfirmationResult result = PaymentConfirmationResult.success("Redirecting to payment gateway", session.getSessionId());
        result.setRedirectUrl(redirectUrl);
        return result;
    }
    
    private PaymentConfirmationResult executeInstantPayment(PaymentConfirmationSession session) {
        // Execute payment immediately for instant payments
        return proceedToPaymentExecution(session);
    }
    
    private PaymentConfirmationResult proceedToPaymentExecution(PaymentConfirmationSession session) {
        try {
            session.setPaymentStatus(PaymentStatus.PROCESSING);
            
            // Execute payment through workflow service
            PaymentResponse paymentResponse = paymentWorkflowService.processPayment(session.getPaymentRequest());
            
            if (paymentResponse.isSuccess()) {
                session.setPaymentStatus(PaymentStatus.COMPLETED);
                
                // Send confirmation notifications
                sendPaymentConfirmationNotifications(session, paymentResponse);
                
                logger.info("Payment executed successfully for session: {}", session.getSessionId());
                return PaymentConfirmationResult.success("Payment completed successfully", session.getSessionId());
                
            } else {
                session.setPaymentStatus(PaymentStatus.FAILED);
                session.setStatusMessage(paymentResponse.getMessage());
                
                logger.warn("Payment execution failed for session: {}, reason: {}", 
                           session.getSessionId(), paymentResponse.getMessage());
                return PaymentConfirmationResult.failure(paymentResponse.getMessage());
            }
            
        } catch (Exception e) {
            session.setPaymentStatus(PaymentStatus.FAILED);
            session.setStatusMessage("Payment execution failed");
            
            logger.error("Payment execution failed for session: {}", session.getSessionId(), e);
            return PaymentConfirmationResult.failure("Payment execution failed");
        }
    }
    
    private Transaction createPendingTransaction(PaymentValidationService.PaymentValidationResult validationResult, 
                                               PaymentRequest request) {
        Transaction transaction = new Transaction();
        transaction.setUser(validationResult.getUser());
        transaction.setVehicle(validationResult.getVehicle());
        transaction.setTollPlaza(validationResult.getTollPlaza());
        transaction.setAmount(validationResult.getValidatedAmount());
        transaction.setTransactionType(Transaction.TransactionType.TOLL_PAYMENT);
        transaction.setPaymentStatus(Transaction.PaymentStatus.PENDING);
        transaction.setPaymentMethod(request.getPaymentMethod());
        transaction.setTransactionTime(LocalDateTime.now());
        transaction.setTransactionReference("CONF_" + UUID.randomUUID().toString().substring(0, 8));
        transaction.setPaymentCurrency("INR");
        
        return transactionRepository.save(transaction);
    }
    
    private void completePaymentWorkflow(PaymentConfirmationSession session, Transaction transaction) {
        // Additional workflow completion tasks
        sendPaymentConfirmationNotifications(session, createPaymentResponseFromTransaction(transaction));
    }
    
    private PaymentResponse createPaymentResponseFromTransaction(Transaction transaction) {
        PaymentResponse response = new PaymentResponse();
        response.setSuccess(true);
        response.setTransactionId(transaction.getId());
        response.setAmount(transaction.getAmount());
        response.setTransactionReference(transaction.getTransactionReference());
        response.setPaymentStatus(transaction.getPaymentStatus());
        response.setTransactionTime(transaction.getTransactionTime());
        return response;
    }
    
    private void sendPaymentConfirmationNotifications(PaymentConfirmationSession session, PaymentResponse response) {
        try {
            User user = session.getUser();
            
            // Send SMS notification
            String smsMessage = String.format("Payment successful! Amount: ₹%s, Transaction ID: %s", 
                                             response.getAmount(), response.getTransactionReference());
            smsService.sendSms(user.getUsername(), smsMessage);
            
            // Send email notification
            if (user.getEmail() != null) {
                try {
                    Vehicle vehicle = session.getValidationResult().getVehicle();
                    TollPlaza tollPlaza = session.getValidationResult().getTollPlaza();
                    String formattedDate = response.getTransactionTime() != null ? 
                        response.getTransactionTime().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy hh:mm a")) :
                        LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy hh:mm a"));
                    
                    emailService.sendPaymentSuccessEmail(
                        user.getEmail(),
                        user.getFullName(),
                        response.getTransactionReference(),
                        formattedDate,
                        response.getAmount().doubleValue(),
                        tollPlaza.getName(),
                        tollPlaza.getLocation(),
                        tollPlaza.getState(),
                        vehicle.getLicensePlate()
                    );
                } catch (Exception e) {
                    logger.warn("Failed to send payment success email to {}: {}", user.getEmail(), e.getMessage());
                }
            }
            
        } catch (Exception e) {
            logger.error("Failed to send payment confirmation notifications for session: {}", 
                        session.getSessionId(), e);
        }
    }
    
    private String generateSessionId() {
        return "CONF_" + UUID.randomUUID().toString().replace("-", "");
    }
    
    private String generateOTP() {
        Random random = new Random();
        StringBuilder otp = new StringBuilder();
        for (int i = 0; i < OTP_LENGTH; i++) {
            otp.append(random.nextInt(10));
        }
        return otp.toString();
    }
    
    private boolean sendOTP(User user, String otp, BigDecimal amount) {
        try {
            String message = String.format("Your OTP for toll payment of ₹%s is: %s. Valid for %d minutes.", 
                                         amount, otp, OTP_VALIDITY_MINUTES);
            return smsService.sendSms(user.getUsername(), message);
        } catch (Exception e) {
            logger.error("Failed to send OTP SMS to user: {}", user.getUsername(), e);
            return false;
        }
    }
    
    private boolean sendEmailOTP(User user, String otp, BigDecimal amount) {
        try {
            if (user.getEmail() == null) return false;
            
            String subject = "Payment Confirmation OTP";
            String message = String.format("Your OTP for toll payment of ₹%s is: %s. Valid for %d minutes.", 
                                         amount, otp, OTP_VALIDITY_MINUTES);
            return emailService.sendOtpEmail(user.getEmail(), subject, message, otp);
        } catch (Exception e) {
            logger.error("Failed to send OTP email to user: {}", user.getUsername(), e);
            return false;
        }
    }
    
    private void scheduleSessionTimeout(String sessionId) {
        scheduledExecutor.schedule(() -> {
            PaymentConfirmationSession session = confirmationSessions.get(sessionId);
            if (session != null && !session.getPaymentStatus().isTerminal()) {
                session.setPaymentStatus(PaymentStatus.EXPIRED);
                logger.info("Payment confirmation session expired: {}", sessionId);
            }
        }, PAYMENT_CONFIRMATION_TIMEOUT_MINUTES, TimeUnit.MINUTES);
    }
    
    private void cleanupExpiredSessions() {
        confirmationSessions.entrySet().removeIf(entry -> entry.getValue().isExpired());
        otpSessions.entrySet().removeIf(entry -> entry.getValue().isExpired());
    }
    
    /**
     * Send notification for payment failure
     */
    private void notifyPaymentFailure(Transaction transaction, String failureReason) {
        try {
            User user = transaction.getUser();
            if (user == null) return;
            
            // Send email notification
            if (user.getEmail() != null && emailService != null) {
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
                    failureReason,
                    "No refund required - Payment was not processed"
                );
            }
            
            // Send SMS notification if phone number available
            if (user.getPhoneNumber() != null && smsService != null) {
                String message = String.format(
                    "Payment failed for transaction %s. Amount: ₹%.2f. Reason: %s. Contact support for assistance.",
                    transaction.getId(),
                    transaction.getAmount(),
                    failureReason
                );
                smsService.sendSms(user.getPhoneNumber(), message);
            }
            
            logger.info("Payment failure notification sent to user: {} for transaction: {}", 
                       user.getUsername(), transaction.getId());
                       
        } catch (Exception e) {
            logger.error("Failed to send payment failure notification for transaction: {}", 
                        transaction.getId(), e);
        }
    }
    
    /**
     * Send notification for payment success
     */
    private void notifyPaymentSuccess(Transaction transaction) {
        try {
            User user = transaction.getUser();
            if (user == null) return;
            
            // Send email notification
            if (user.getEmail() != null && emailService != null) {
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
            }
            
            // Send SMS notification if phone number available
            if (user.getPhoneNumber() != null && smsService != null) {
                String message = String.format(
                    "Payment successful! Transaction %s for ₹%.2f at %s. Thank you for using Digital Toll Payment.",
                    transaction.getId(),
                    transaction.getAmount(),
                    transaction.getTollPlaza() != null ? transaction.getTollPlaza().getName() : "toll plaza"
                );
                smsService.sendSms(user.getPhoneNumber(), message);
            }
            
            logger.info("Payment success notification sent to user: {} for transaction: {}", 
                       user.getUsername(), transaction.getId());
                       
        } catch (Exception e) {
            logger.error("Failed to send payment success notification for transaction: {}", 
                        transaction.getId(), e);
        }
    }
    
    // Inner classes
    
    public enum ConfirmationMethod {
        OTP_SMS, OTP_EMAIL, GATEWAY_3D_SECURE, GATEWAY_REDIRECT, INSTANT
    }
    
    public enum PaymentStatus {
        INITIATED, AWAITING_OTP, AWAITING_3D_SECURE, AWAITING_GATEWAY, 
        PROCESSING, COMPLETED, FAILED, CANCELLED, EXPIRED, NOT_FOUND;
        
        public boolean isTerminal() {
            return this == COMPLETED || this == FAILED || this == CANCELLED || this == EXPIRED;
        }
    }
    
    private static class PaymentConfirmationSession {
        private String sessionId;
        private PaymentRequest paymentRequest;
        private User user;
        private PaymentValidationService.PaymentValidationResult validationResult;
        private Long transactionId;
        private ConfirmationMethod confirmationMethod;
        private PaymentStatus paymentStatus = PaymentStatus.INITIATED;
        private String statusMessage;
        private boolean otpVerified = false;
        private LocalDateTime createdAt = LocalDateTime.now();
        private LocalDateTime expiresAt;
        
        public PaymentConfirmationSession(String sessionId, PaymentRequest paymentRequest, 
                                        User user, PaymentValidationService.PaymentValidationResult validationResult) {
            this.sessionId = sessionId;
            this.paymentRequest = paymentRequest;
            this.user = user;
            this.validationResult = validationResult;
            this.expiresAt = LocalDateTime.now().plusMinutes(PAYMENT_CONFIRMATION_TIMEOUT_MINUTES);
        }
        
        public boolean isExpired() {
            return LocalDateTime.now().isAfter(expiresAt);
        }
        
        // Getters and setters
        public String getSessionId() { return sessionId; }
        public PaymentRequest getPaymentRequest() { return paymentRequest; }
        public User getUser() { return user; }
        public PaymentValidationService.PaymentValidationResult getValidationResult() { return validationResult; }
        public Long getTransactionId() { return transactionId; }
        public void setTransactionId(Long transactionId) { this.transactionId = transactionId; }
        public ConfirmationMethod getConfirmationMethod() { return confirmationMethod; }
        public void setConfirmationMethod(ConfirmationMethod confirmationMethod) { this.confirmationMethod = confirmationMethod; }
        public PaymentStatus getPaymentStatus() { return paymentStatus; }
        public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }
        public String getStatusMessage() { return statusMessage; }
        public void setStatusMessage(String statusMessage) { this.statusMessage = statusMessage; }
        public boolean isOtpVerified() { return otpVerified; }
        public void setOtpVerified(boolean otpVerified) { this.otpVerified = otpVerified; }
    }
    
    private static class OTPSession {
        private String otp;
        private String sessionId;
        private int attempts = 0;
        private LocalDateTime createdAt = LocalDateTime.now();
        private LocalDateTime expiresAt;
        
        public OTPSession(String otp, String sessionId) {
            this.otp = otp;
            this.sessionId = sessionId;
            this.expiresAt = LocalDateTime.now().plusMinutes(OTP_VALIDITY_MINUTES);
        }
        
        public boolean isExpired() {
            return LocalDateTime.now().isAfter(expiresAt);
        }
        
        public void incrementAttempts() {
            attempts++;
        }
        
        // Getters
        public String getOtp() { return otp; }
        public String getSessionId() { return sessionId; }
        public int getAttempts() { return attempts; }
    }
    
    public static class PaymentConfirmationResult {
        private boolean success;
        private String message;
        private String sessionId;
        private Long transactionId;
        private String redirectUrl;
        
        private PaymentConfirmationResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }
        
        public static PaymentConfirmationResult success(String message, String sessionId) {
            PaymentConfirmationResult result = new PaymentConfirmationResult(true, message);
            result.sessionId = sessionId;
            return result;
        }
        
        public static PaymentConfirmationResult failure(String message) {
            return new PaymentConfirmationResult(false, message);
        }
        
        // Getters and setters
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public String getSessionId() { return sessionId; }
        public void setSessionId(String sessionId) { this.sessionId = sessionId; }
        public Long getTransactionId() { return transactionId; }
        public void setTransactionId(Long transactionId) { this.transactionId = transactionId; }
        public String getRedirectUrl() { return redirectUrl; }
        public void setRedirectUrl(String redirectUrl) { this.redirectUrl = redirectUrl; }
    }
    
    public static class PaymentConfirmationStatus {
        private String sessionId;
        private PaymentStatus status;
        private String message;
        private Long transactionId;
        private ConfirmationMethod confirmationMethod;
        private boolean otpVerified;
        
        public PaymentConfirmationStatus(String sessionId, PaymentStatus status, String message) {
            this.sessionId = sessionId;
            this.status = status;
            this.message = message;
        }
        
        public PaymentConfirmationStatus(String sessionId, PaymentStatus status, String message, 
                                       Long transactionId, ConfirmationMethod confirmationMethod, boolean otpVerified) {
            this.sessionId = sessionId;
            this.status = status;
            this.message = message;
            this.transactionId = transactionId;
            this.confirmationMethod = confirmationMethod;
            this.otpVerified = otpVerified;
        }
        
        // Getters
        public String getSessionId() { return sessionId; }
        public PaymentStatus getStatus() { return status; }
        public String getMessage() { return message; }
        public Long getTransactionId() { return transactionId; }
        public ConfirmationMethod getConfirmationMethod() { return confirmationMethod; }
        public boolean isOtpVerified() { return otpVerified; }
    }
}
