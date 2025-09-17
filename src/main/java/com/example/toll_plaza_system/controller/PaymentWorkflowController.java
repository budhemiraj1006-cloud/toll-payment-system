package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.dto.PaymentRequest;
import com.example.toll_plaza_system.dto.PaymentResponse;
import com.example.toll_plaza_system.service.PaymentWorkflowService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Complete payment workflow controller that handles all payment operations
 * with real-time updates to all related tables
 */
@RestController
@RequestMapping("/api/payment-workflow")
@CrossOrigin(origins = "*")
public class PaymentWorkflowController {

    private static final Logger logger = LoggerFactory.getLogger(PaymentWorkflowController.class);

    @Autowired
    private PaymentWorkflowService paymentWorkflowService;

    /**
     * Process toll plaza payment
     * Updates: users (wallet balance), transactions, toll_plazas (revenue stats)
     */
    @PostMapping("/process")
    public ResponseEntity<PaymentResponse> processPayment(@Valid @RequestBody PaymentRequest paymentRequest, 
                                                        BindingResult bindingResult) {
        logger.info("Received payment request: {}", paymentRequest);

        // Validate request
        if (bindingResult.hasErrors()) {
            PaymentResponse errorResponse = new PaymentResponse();
            errorResponse.setSuccess(false);
            errorResponse.setMessage("Validation failed: " + bindingResult.getAllErrors().get(0).getDefaultMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }

        // Validate required fields for payment workflow
        if (paymentRequest.getUserId() == null) {
            PaymentResponse errorResponse = new PaymentResponse();
            errorResponse.setSuccess(false);
            errorResponse.setMessage("User ID is required for payment processing");
            return ResponseEntity.badRequest().body(errorResponse);
        }

        try {
            PaymentResponse response = paymentWorkflowService.processPayment(paymentRequest);
            
            if (response.isSuccess()) {
                logger.info("Payment processed successfully for transaction {}", response.getTransactionId());
                return ResponseEntity.ok(response);
            } else {
                logger.warn("Payment failed: {}", response.getMessage());
                return ResponseEntity.badRequest().body(response);
            }
        } catch (Exception e) {
            logger.error("Error processing payment", e);
            
            PaymentResponse errorResponse = new PaymentResponse();
            errorResponse.setSuccess(false);
            errorResponse.setMessage("Internal server error: " + e.getMessage());
            
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * Process refund for a transaction
     * Updates: users (wallet balance), transactions (status), toll_plazas (revenue stats)
     */
    @PostMapping("/refund/{transactionId}")
    public ResponseEntity<PaymentResponse> processRefund(@PathVariable Long transactionId,
                                                       @RequestParam(required = false, defaultValue = "Admin initiated refund") String reason) {
        logger.info("Processing refund for transaction ID: {} with reason: {}", transactionId, reason);

        try {
            PaymentResponse response = paymentWorkflowService.processRefund(transactionId, reason);
            
            if (response.isSuccess()) {
                logger.info("Refund processed successfully for transaction {}", transactionId);
                return ResponseEntity.ok(response);
            } else {
                logger.warn("Refund failed: {}", response.getMessage());
                return ResponseEntity.badRequest().body(response);
            }
        } catch (Exception e) {
            logger.error("Error processing refund for transaction {}", transactionId, e);
            
            PaymentResponse errorResponse = new PaymentResponse();
            errorResponse.setSuccess(false);
            errorResponse.setMessage("Internal server error: " + e.getMessage());
            
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * Add money to user wallet
     * Updates: users (wallet balance), transactions (wallet recharge record)
     */
    @PostMapping("/wallet/add-money")
    public ResponseEntity<PaymentResponse> addMoneyToWallet(@RequestParam Long userId,
                                                          @RequestParam BigDecimal amount,
                                                          @RequestParam(defaultValue = "CARD") String paymentMethod,
                                                          @RequestParam(required = false) String gatewayTransactionId) {
        logger.info("Adding {} to wallet for user ID: {} via {}", amount, userId, paymentMethod);

        // Validate amount
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            PaymentResponse errorResponse = new PaymentResponse();
            errorResponse.setSuccess(false);
            errorResponse.setMessage("Amount must be greater than zero");
            return ResponseEntity.badRequest().body(errorResponse);
        }

        if (amount.compareTo(BigDecimal.valueOf(50000)) > 0) {
            PaymentResponse errorResponse = new PaymentResponse();
            errorResponse.setSuccess(false);
            errorResponse.setMessage("Amount cannot exceed ₹50,000 in a single transaction");
            return ResponseEntity.badRequest().body(errorResponse);
        }

        try {
            // Generate gateway transaction ID if not provided
            if (gatewayTransactionId == null || gatewayTransactionId.trim().isEmpty()) {
                gatewayTransactionId = "GATEWAY-" + System.currentTimeMillis();
            }

            PaymentResponse response = paymentWorkflowService.addMoneyToWallet(userId, amount, paymentMethod, gatewayTransactionId);
            
            if (response.isSuccess()) {
                logger.info("Money added to wallet successfully for user {}", userId);
                return ResponseEntity.ok(response);
            } else {
                logger.warn("Wallet recharge failed: {}", response.getMessage());
                return ResponseEntity.badRequest().body(response);
            }
        } catch (Exception e) {
            logger.error("Error adding money to wallet for user {}", userId, e);
            
            PaymentResponse errorResponse = new PaymentResponse();
            errorResponse.setSuccess(false);
            errorResponse.setMessage("Internal server error: " + e.getMessage());
            
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * Get user wallet balance
     */
    @GetMapping("/wallet/balance/{userId}")
    public ResponseEntity<Map<String, Object>> getWalletBalance(@PathVariable Long userId) {
        logger.info("Getting wallet balance for user ID: {}", userId);

        try {
            BigDecimal balance = paymentWorkflowService.getUserWalletBalance(userId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("userId", userId);
            response.put("walletBalance", balance);
            response.put("currency", "INR");
            response.put("timestamp", java.time.LocalDateTime.now());
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error getting wallet balance for user {}", userId, e);
            
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "Failed to get wallet balance: " + e.getMessage());
            errorResponse.put("timestamp", java.time.LocalDateTime.now());
            
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * Get toll plaza revenue statistics
     */
    @GetMapping("/toll-plaza/revenue/{tollPlazaId}")
    public ResponseEntity<Map<String, Object>> getTollPlazaRevenue(@PathVariable Long tollPlazaId) {
        logger.info("Getting revenue statistics for toll plaza ID: {}", tollPlazaId);

        try {
            BigDecimal revenue = paymentWorkflowService.getTollPlazaRevenue(tollPlazaId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("tollPlazaId", tollPlazaId);
            response.put("totalRevenue", revenue);
            response.put("currency", "INR");
            response.put("timestamp", java.time.LocalDateTime.now());
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error getting revenue for toll plaza {}", tollPlazaId, e);
            
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "Failed to get toll plaza revenue: " + e.getMessage());
            errorResponse.put("timestamp", java.time.LocalDateTime.now());
            
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * Bulk wallet recharge for multiple users (Admin operation)
     */
    @PostMapping("/wallet/bulk-recharge")
    public ResponseEntity<Map<String, Object>> bulkWalletRecharge(@RequestBody Map<String, Object> requestBody) {
        logger.info("Processing bulk wallet recharge");

        try {
            @SuppressWarnings("unchecked")
            Map<Long, BigDecimal> userAmounts = (Map<Long, BigDecimal>) requestBody.get("userAmounts");
            String paymentMethod = (String) requestBody.getOrDefault("paymentMethod", "ADMIN_CREDIT");
            
            if (userAmounts == null || userAmounts.isEmpty()) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("error", "userAmounts map is required");
                errorResponse.put("timestamp", java.time.LocalDateTime.now());
                return ResponseEntity.badRequest().body(errorResponse);
            }

            Map<String, Object> results = new HashMap<>();
            int successCount = 0;
            int failureCount = 0;

            for (Map.Entry<Long, BigDecimal> entry : userAmounts.entrySet()) {
                Long userId = entry.getKey();
                BigDecimal amount = entry.getValue();
                
                try {
                    String gatewayTxnId = "BULK-" + System.currentTimeMillis() + "-" + userId;
                    PaymentResponse response = paymentWorkflowService.addMoneyToWallet(userId, amount, paymentMethod, gatewayTxnId);
                    
                    if (response.isSuccess()) {
                        successCount++;
                    } else {
                        failureCount++;
                        logger.warn("Bulk recharge failed for user {}: {}", userId, response.getMessage());
                    }
                } catch (Exception e) {
                    failureCount++;
                    logger.error("Bulk recharge error for user {}", userId, e);
                }
            }

            results.put("totalProcessed", userAmounts.size());
            results.put("successCount", successCount);
            results.put("failureCount", failureCount);
            results.put("timestamp", java.time.LocalDateTime.now());

            logger.info("Bulk wallet recharge completed. Success: {}, Failures: {}", successCount, failureCount);
            return ResponseEntity.ok(results);

        } catch (Exception e) {
            logger.error("Error in bulk wallet recharge", e);
            
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "Bulk recharge failed: " + e.getMessage());
            errorResponse.put("timestamp", java.time.LocalDateTime.now());
            
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * Health check for payment workflow service
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> health = new HashMap<>();
        health.put("service", "PaymentWorkflowService");
        health.put("status", "UP");
        health.put("timestamp", java.time.LocalDateTime.now());
        health.put("version", "1.0");
        
        return ResponseEntity.ok(health);
    }

    /**
     * Get payment workflow statistics
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getPaymentStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("service", "PaymentWorkflowController");
        stats.put("features", new String[]{
            "Toll Plaza Payments",
            "Wallet Management", 
            "Refund Processing",
            "Real-time Updates",
            "Revenue Tracking",
            "Bulk Operations"
        });
        stats.put("timestamp", java.time.LocalDateTime.now());
        
        return ResponseEntity.ok(stats);
    }
}
