package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.dto.PaymentRequest;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.repository.UserRepository;
import com.example.toll_plaza_system.service.PaymentConfirmationService;
import com.example.toll_plaza_system.service.PaymentValidationService;
import com.example.toll_plaza_system.service.PaymentStateMachine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * REST API controller for payment confirmation workflows
 * Provides endpoints for payment initiation, OTP verification, status tracking, and cancellation
 */
@RestController
@RequestMapping("/api/payments/confirmation")
@Validated
public class PaymentConfirmationController {
    
    private static final Logger logger = LoggerFactory.getLogger(PaymentConfirmationController.class);
    
    @Autowired
    private PaymentConfirmationService paymentConfirmationService;
    
    @Autowired
    private PaymentValidationService paymentValidationService;
    
    @Autowired
    private PaymentStateMachine paymentStateMachine;
    
    @Autowired
    private UserRepository userRepository;
    
    /**
     * Initiate payment confirmation process
     */
    @PostMapping("/initiate")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> initiatePaymentConfirmation(@Valid @RequestBody PaymentRequest request) {
        logger.info("Payment confirmation initiation request received: {}", request);
        
        try {
            // Get current user
            User user = getCurrentUser();
            if (user == null) {
                return ResponseEntity.status(401).body(createErrorResponse("UNAUTHORIZED", "User not authenticated"));
            }
            
            // Set user ID in request if not provided
            if (request.getUserId() == null) {
                request.setUserId(user.getId());
            }
            
            // Validate that user can only initiate payments for themselves (unless admin)
            if (!request.getUserId().equals(user.getId()) && !isAdmin(user)) {
                return ResponseEntity.status(403).body(createErrorResponse("FORBIDDEN", "Cannot initiate payment for another user"));
            }
            
            // Initiate payment confirmation
            PaymentConfirmationService.PaymentConfirmationResult result = 
                paymentConfirmationService.initiatePaymentConfirmation(request, user);
            
            if (result.isSuccess()) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("message", result.getMessage());
                response.put("sessionId", result.getSessionId());
                response.put("transactionId", result.getTransactionId());
                response.put("redirectUrl", result.getRedirectUrl());
                
                // Get confirmation status for additional details
                PaymentConfirmationService.PaymentConfirmationStatus status = 
                    paymentConfirmationService.getConfirmationStatus(result.getSessionId());
                
                response.put("status", status.getStatus());
                response.put("confirmationMethod", status.getConfirmationMethod());
                response.put("requiresOtp", status.getConfirmationMethod() == PaymentConfirmationService.ConfirmationMethod.OTP_SMS || 
                                         status.getConfirmationMethod() == PaymentConfirmationService.ConfirmationMethod.OTP_EMAIL);
                
                logger.info("Payment confirmation initiated successfully: sessionId={}", result.getSessionId());
                return ResponseEntity.ok(response);
            } else {
                logger.warn("Payment confirmation initiation failed: {}", result.getMessage());
                return ResponseEntity.badRequest().body(createErrorResponse("INITIATION_FAILED", result.getMessage()));
            }
            
        } catch (Exception e) {
            logger.error("Error initiating payment confirmation", e);
            return ResponseEntity.status(500).body(createErrorResponse("INTERNAL_ERROR", "Payment confirmation initiation failed"));
        }
    }
    
    /**
     * Verify OTP for payment confirmation
     */
    @PostMapping("/verify-otp")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> verifyOTP(@RequestBody @Valid OTPVerificationRequest request) {
        logger.info("OTP verification request received for session: {}", request.getSessionId());
        
        try {
            PaymentConfirmationService.PaymentConfirmationResult result = 
                paymentConfirmationService.verifyOTP(request.getSessionId(), request.getOtp());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", result.isSuccess());
            response.put("message", result.getMessage());
            response.put("sessionId", result.getSessionId());
            
            if (result.isSuccess()) {
                // Get updated status
                PaymentConfirmationService.PaymentConfirmationStatus status = 
                    paymentConfirmationService.getConfirmationStatus(request.getSessionId());
                response.put("status", status.getStatus());
                response.put("transactionId", status.getTransactionId());
                
                logger.info("OTP verification successful for session: {}", request.getSessionId());
                return ResponseEntity.ok(response);
            } else {
                logger.warn("OTP verification failed for session {}: {}", request.getSessionId(), result.getMessage());
                return ResponseEntity.badRequest().body(response);
            }
            
        } catch (Exception e) {
            logger.error("Error verifying OTP for session: {}", request.getSessionId(), e);
            return ResponseEntity.status(500).body(createErrorResponse("INTERNAL_ERROR", "OTP verification failed"));
        }
    }
    
    /**
     * Resend OTP
     */
    @PostMapping("/resend-otp")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> resendOTP(@RequestBody @Valid SessionRequest request) {
        logger.info("OTP resend request received for session: {}", request.getSessionId());
        
        try {
            PaymentConfirmationService.PaymentConfirmationResult result = 
                paymentConfirmationService.resendOTP(request.getSessionId());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", result.isSuccess());
            response.put("message", result.getMessage());
            response.put("sessionId", result.getSessionId());
            
            if (result.isSuccess()) {
                logger.info("OTP resent successfully for session: {}", request.getSessionId());
                return ResponseEntity.ok(response);
            } else {
                logger.warn("OTP resend failed for session {}: {}", request.getSessionId(), result.getMessage());
                return ResponseEntity.badRequest().body(response);
            }
            
        } catch (Exception e) {
            logger.error("Error resending OTP for session: {}", request.getSessionId(), e);
            return ResponseEntity.status(500).body(createErrorResponse("INTERNAL_ERROR", "OTP resend failed"));
        }
    }
    
    /**
     * Get payment confirmation status
     */
    @GetMapping("/status/{sessionId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getPaymentStatus(@PathVariable String sessionId) {
        logger.debug("Payment status request received for session: {}", sessionId);
        
        try {
            PaymentConfirmationService.PaymentConfirmationStatus status = 
                paymentConfirmationService.getConfirmationStatus(sessionId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("sessionId", status.getSessionId());
            response.put("status", status.getStatus());
            response.put("message", status.getMessage());
            response.put("transactionId", status.getTransactionId());
            response.put("confirmationMethod", status.getConfirmationMethod());
            response.put("otpVerified", status.isOtpVerified());
            response.put("isTerminal", status.getStatus().isTerminal());
            
            // Add payment state machine info if transaction exists
            if (status.getTransactionId() != null) {
                PaymentStateMachine.PaymentState paymentState = 
                    paymentStateMachine.getCurrentState(status.getTransactionId());
                response.put("paymentState", paymentState);
                response.put("validNextStates", paymentStateMachine.getValidNextStates(paymentState));
            }
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            logger.error("Error getting payment status for session: {}", sessionId, e);
            return ResponseEntity.status(500).body(createErrorResponse("INTERNAL_ERROR", "Failed to get payment status"));
        }
    }
    
    /**
     * Cancel payment confirmation
     */
    @PostMapping("/cancel")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> cancelPaymentConfirmation(@RequestBody @Valid SessionRequest request) {
        logger.info("Payment cancellation request received for session: {}", request.getSessionId());
        
        try {
            PaymentConfirmationService.PaymentConfirmationResult result = 
                paymentConfirmationService.cancelPaymentConfirmation(request.getSessionId());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", result.isSuccess());
            response.put("message", result.getMessage());
            response.put("sessionId", result.getSessionId());
            
            if (result.isSuccess()) {
                logger.info("Payment confirmation cancelled successfully for session: {}", request.getSessionId());
                return ResponseEntity.ok(response);
            } else {
                logger.warn("Payment cancellation failed for session {}: {}", request.getSessionId(), result.getMessage());
                return ResponseEntity.badRequest().body(response);
            }
            
        } catch (Exception e) {
            logger.error("Error cancelling payment for session: {}", request.getSessionId(), e);
            return ResponseEntity.status(500).body(createErrorResponse("INTERNAL_ERROR", "Payment cancellation failed"));
        }
    }
    
    /**
     * Handle payment gateway callback
     */
    @PostMapping("/gateway-callback/{sessionId}")
    public ResponseEntity<?> handleGatewayCallback(@PathVariable String sessionId, 
                                                  @RequestBody Map<String, String> callbackData) {
        logger.info("Gateway callback received for session: {} with data: {}", sessionId, callbackData);
        
        try {
            PaymentConfirmationService.PaymentConfirmationResult result = 
                paymentConfirmationService.handleGatewayCallback(sessionId, callbackData);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", result.isSuccess());
            response.put("message", result.getMessage());
            response.put("sessionId", result.getSessionId());
            
            if (result.isSuccess()) {
                logger.info("Gateway callback processed successfully for session: {}", sessionId);
                return ResponseEntity.ok(response);
            } else {
                logger.warn("Gateway callback processing failed for session {}: {}", sessionId, result.getMessage());
                return ResponseEntity.badRequest().body(response);
            }
            
        } catch (Exception e) {
            logger.error("Error processing gateway callback for session: {}", sessionId, e);
            return ResponseEntity.status(500).body(createErrorResponse("INTERNAL_ERROR", "Gateway callback processing failed"));
        }
    }
    
    /**
     * Validate payment before confirmation (pre-validation)
     */
    @PostMapping("/pre-validate")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> preValidatePayment(@Valid @RequestBody PaymentRequest request) {
        logger.info("Payment pre-validation request received: {}", request);
        
        try {
            // Get current user
            User user = getCurrentUser();
            if (user == null) {
                return ResponseEntity.status(401).body(createErrorResponse("UNAUTHORIZED", "User not authenticated"));
            }
            
            // Set user ID in request if not provided
            if (request.getUserId() == null) {
                request.setUserId(user.getId());
            }
            
            // Perform validation
            PaymentValidationService.PaymentValidationResult validationResult = 
                paymentValidationService.validatePayment(request, user);
            
            Map<String, Object> response = new HashMap<>();
            response.put("valid", validationResult.isValid());
            
            if (validationResult.isValid()) {
                response.put("message", "Payment validation successful");
                response.put("validatedAmount", validationResult.getValidatedAmount());
                response.put("tollPlazaName", validationResult.getTollPlaza().getName());
                response.put("vehicleNumber", validationResult.getVehicle().getLicensePlate());
                response.put("warnings", validationResult.getWarnings());
                
                logger.info("Payment pre-validation successful for user: {}", user.getUsername());
                return ResponseEntity.ok(response);
            } else {
                response.put("message", "Payment validation failed");
                response.put("errors", validationResult.getErrors());
                response.put("warnings", validationResult.getWarnings());
                
                logger.warn("Payment pre-validation failed for user {}: {}", user.getUsername(), validationResult.getErrors());
                return ResponseEntity.badRequest().body(response);
            }
            
        } catch (Exception e) {
            logger.error("Error pre-validating payment", e);
            return ResponseEntity.status(500).body(createErrorResponse("INTERNAL_ERROR", "Payment pre-validation failed"));
        }
    }
    
    /**
     * Get payment state transitions (for debugging/admin)
     */
    @GetMapping("/state-transitions/{transactionId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getPaymentStateTransitions(@PathVariable Long transactionId) {
        try {
            PaymentStateMachine.PaymentState currentState = paymentStateMachine.getCurrentState(transactionId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("transactionId", transactionId);
            response.put("currentState", currentState);
            response.put("validNextStates", paymentStateMachine.getValidNextStates(currentState));
            response.put("isTerminalState", paymentStateMachine.isTerminalState(currentState));
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            logger.error("Error getting state transitions for transaction: {}", transactionId, e);
            return ResponseEntity.status(500).body(createErrorResponse("INTERNAL_ERROR", "Failed to get state transitions"));
        }
    }
    
    // Helper methods
    
    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            return null;
        }
        
        Optional<User> userOpt = userRepository.findByUsername(auth.getName());
        return userOpt.orElse(null);
    }
    
    private boolean isAdmin(User user) {
        return user.getRoles().stream()
                   .anyMatch(role -> "ROLE_ADMIN".equals(role.getName()));
    }
    
    private Map<String, Object> createErrorResponse(String code, String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("errorCode", code);
        response.put("message", message);
        return response;
    }
    
    // Request DTOs
    
    public static class OTPVerificationRequest {
        @NotBlank(message = "Session ID is required")
        private String sessionId;
        
        @NotBlank(message = "OTP is required")
        @Pattern(regexp = "^\\d{6}$", message = "OTP must be 6 digits")
        private String otp;
        
        // Constructors
        public OTPVerificationRequest() {}
        
        public OTPVerificationRequest(String sessionId, String otp) {
            this.sessionId = sessionId;
            this.otp = otp;
        }
        
        // Getters and setters
        public String getSessionId() { return sessionId; }
        public void setSessionId(String sessionId) { this.sessionId = sessionId; }
        public String getOtp() { return otp; }
        public void setOtp(String otp) { this.otp = otp; }
    }
    
    public static class SessionRequest {
        @NotBlank(message = "Session ID is required")
        private String sessionId;
        
        // Constructors
        public SessionRequest() {}
        
        public SessionRequest(String sessionId) {
            this.sessionId = sessionId;
        }
        
        // Getters and setters
        public String getSessionId() { return sessionId; }
        public void setSessionId(String sessionId) { this.sessionId = sessionId; }
    }
}
