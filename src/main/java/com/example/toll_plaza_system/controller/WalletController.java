package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.dto.WalletResponse;
import com.example.toll_plaza_system.dto.WalletTopUpRequest;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.entity.WalletTransaction;
import com.example.toll_plaza_system.entity.WalletTransaction.WalletTransactionStatus;
import com.example.toll_plaza_system.repository.UserRepository;
import com.example.toll_plaza_system.repository.WalletTransactionRepository;
import com.example.toll_plaza_system.service.WalletService;
import com.razorpay.Payment;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/wallet")
@CrossOrigin(origins = "*")
public class WalletController {

    private static final Logger logger = LoggerFactory.getLogger(WalletController.class);

    @Autowired
    private WalletService walletService;

    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private WalletTransactionRepository walletTransactionRepository;
    
    @Autowired
    private RazorpayClient razorpayClient;

    // ===============================
    // WALLET TOP-UP ENDPOINTS
    // ===============================

    /**
     * Initiate wallet top-up
     */
    @PostMapping("/top-up")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<WalletResponse> initiateWalletTopUp(@Valid @RequestBody WalletTopUpRequest request) {
        try {
            User user = getCurrentUser();
            if (user == null) {
                return ResponseEntity.status(401).body(
                    WalletResponse.failure("UNAUTHORIZED", "User not authenticated"));
            }

            // Set customer details from authenticated user
            if (request.getCustomerEmail() == null) {
                request.setCustomerEmail(user.getEmail());
            }
            if (request.getCustomerName() == null) {
                request.setCustomerName(user.getFullName() != null ? user.getFullName() : user.getUsername());
            }

            logger.info("Initiating wallet top-up for user: {}, amount: {}", user.getUsername(), request.getAmount());

            WalletResponse response = walletService.initiateTopUp(user, request);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error initiating wallet top-up", e);
            return ResponseEntity.status(500).body(
                WalletResponse.failure("INTERNAL_ERROR", "Internal server error: " + e.getMessage()));
        }
    }

    /**
     * Legacy top-up endpoint (for backward compatibility)
     */
    @PostMapping("/topup")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> topup(@RequestBody Map<String,Object> body){
        try {
            BigDecimal amount = new BigDecimal(String.valueOf(body.getOrDefault("amount", 0)));
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                return ResponseEntity.badRequest().body(Map.of("message","Amount must be > 0"));
            }
            
            User user = getCurrentUser();
            if (user == null) {
                return ResponseEntity.status(401).body(Map.of("message", "User not authenticated"));
            }
            
            // Use the new wallet service for consistency
            BigDecimal currentBalance = user.getWalletBalance() != null ? user.getWalletBalance() : BigDecimal.ZERO;
            user.setWalletBalance(currentBalance.add(amount));
            userRepository.save(user);
            
            return ResponseEntity.ok(Map.of("walletBalance", user.getWalletBalance()));
            
        } catch (Exception e) {
            logger.error("Error in legacy topup endpoint", e);
            return ResponseEntity.status(500).body(Map.of("message", "Topup failed: " + e.getMessage()));
        }
    }

    /**
     * Verify Razorpay wallet top-up payment
     */
    @PostMapping("/verify-top-up")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<WalletResponse> verifyTopUpPayment(@RequestBody Map<String, String> request) {
        try {
            String orderId = request.get("orderId");
            String paymentId = request.get("paymentId");
            String signature = request.get("signature");

            // Also accept standard Razorpay parameter names
            if (orderId == null) orderId = request.get("razorpay_order_id");
            if (paymentId == null) paymentId = request.get("razorpay_payment_id");
            if (signature == null) signature = request.get("razorpay_signature");

            if (orderId == null || paymentId == null || signature == null) {
                return ResponseEntity.badRequest().body(
                    WalletResponse.failure("MISSING_PARAMETERS", "Missing payment verification parameters"));
            }

            logger.info("Verifying wallet top-up payment: orderId={}, paymentId={}", orderId, paymentId);

            WalletResponse response = walletService.verifyRazorpayTopUp(orderId, paymentId, signature);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error verifying wallet top-up payment", e);
            return ResponseEntity.status(500).body(
                WalletResponse.failure("VERIFICATION_ERROR", "Payment verification failed: " + e.getMessage()));
        }
    }

    /**
     * CRITICAL FIX: Webhook handler for Razorpay payment success
     * This endpoint will be called by Razorpay when payment is successful
     */
    @PostMapping("/webhook/razorpay/success")
    public ResponseEntity<?> handleRazorpaySuccessWebhook(@RequestBody Map<String, Object> webhookData,
                                                         @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        try {
            logger.info("Received Razorpay success webhook: {}", webhookData);
            
            // Extract payment details from webhook
            String event = (String) webhookData.get("event");
            if (!"payment.captured".equals(event)) {
                logger.info("Ignoring webhook event: {}", event);
                return ResponseEntity.ok(Map.of("status", "ignored", "event", event));
            }

            Map<String, Object> payload = (Map<String, Object>) webhookData.get("payload");
            Map<String, Object> payment = (Map<String, Object>) payload.get("payment");
            Map<String, Object> entity = (Map<String, Object>) payment.get("entity");
            
            String orderId = (String) entity.get("order_id");
            String paymentId = (String) entity.get("id");
            String status = (String) entity.get("status");
            
            if ("captured".equals(status) && orderId != null && paymentId != null) {
                logger.info("Processing wallet top-up from webhook: orderId={}, paymentId={}", orderId, paymentId);
                
                // CRITICAL FIX: Call the wallet service directly to update balance
                WalletResponse response = walletService.processWebhookPaymentSuccess(orderId, paymentId);
                
                if (response.isSuccess()) {
                    logger.info("Wallet balance updated successfully from webhook: orderId={}", orderId);
                    return ResponseEntity.ok(Map.of("status", "success", "message", "Wallet updated"));
                } else {
                    logger.error("Failed to update wallet from webhook: orderId={}, error={}", orderId, response.getMessage());
                    return ResponseEntity.ok(Map.of("status", "error", "message", response.getMessage()));
                }
            }
            
            return ResponseEntity.ok(Map.of("status", "processed"));
            
        } catch (Exception e) {
            logger.error("Error processing Razorpay success webhook", e);
            // Return success to prevent webhook retries
            return ResponseEntity.ok(Map.of("status", "error", "message", e.getMessage()));
        }
    }

    /**
     * CRITICAL FIX: Frontend callback handler for Razorpay payment success
     * This endpoint is called by frontend after successful Razorpay payment
     */
    @PostMapping("/razorpay/callback")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<WalletResponse> handleRazorpayCallback(@RequestBody Map<String, String> request) {
        try {
            String orderId = request.get("razorpay_order_id");
            String paymentId = request.get("razorpay_payment_id");
            String signature = request.get("razorpay_signature");

            if (orderId == null || paymentId == null || signature == null) {
                return ResponseEntity.badRequest().body(
                    WalletResponse.failure("MISSING_PARAMETERS", "Missing Razorpay callback parameters"));
            }

            logger.info("Processing Razorpay callback: orderId={}, paymentId={}", orderId, paymentId);

            // Verify and update wallet balance
            WalletResponse response = walletService.verifyRazorpayTopUp(orderId, paymentId, signature);
            
            if (response.isSuccess()) {
                logger.info("Razorpay callback processed successfully: orderId={}", orderId);
            } else {
                logger.error("Razorpay callback processing failed: orderId={}, error={}", orderId, response.getMessage());
            }
            
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error processing Razorpay callback", e);
            return ResponseEntity.status(500).body(
                WalletResponse.failure("CALLBACK_ERROR", "Callback processing failed: " + e.getMessage()));
        }
    }

    /**
     * Manual wallet balance update endpoint (for fixing stuck transactions)
     */
    @PostMapping("/admin/manual-update")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> manualWalletUpdate(@RequestBody Map<String, Object> request) {
        try {
            Long userId = Long.valueOf(request.get("userId").toString());
            BigDecimal amount = new BigDecimal(request.get("amount").toString());
            String reason = (String) request.get("reason");
            String transactionId = (String) request.get("transactionId");
            
            logger.info("Manual wallet update: userId={}, amount={}, reason={}", userId, amount, reason);
            
            // Add funds directly to user's wallet
            boolean success = walletService.addFundsToWallet(userId, amount, null);
            
            if (success) {
                return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Wallet updated manually",
                    "userId", userId,
                    "amount", amount
                ));
            } else {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Failed to update wallet"
                ));
            }
            
        } catch (Exception e) {
            logger.error("Error in manual wallet update", e);
            return ResponseEntity.status(500).body(Map.of(
                "success", false,
                "error", "Manual update failed: " + e.getMessage()
            ));
        }
    }

    // ===============================
    // WALLET PAYMENT ENDPOINTS
    // ===============================

    /**
     * Process payment using wallet balance (new endpoint)
     */
    @PostMapping("/pay-new")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<WalletResponse> processWalletPayment(@RequestBody Map<String, Object> request) {
        try {
            User user = getCurrentUser();
            if (user == null) {
                return ResponseEntity.status(401).body(
                    WalletResponse.failure("UNAUTHORIZED", "User not authenticated"));
            }

            BigDecimal amount = new BigDecimal(request.get("amount").toString());
            String description = (String) request.get("description");
            Long tollPlazaId = request.get("tollPlazaId") != null ? 
                ((Number) request.get("tollPlazaId")).longValue() : null;
            Long vehicleId = request.get("vehicleId") != null ? 
                ((Number) request.get("vehicleId")).longValue() : null;

            logger.info("Processing wallet payment for user: {}, amount: {}", user.getUsername(), amount);

            WalletResponse response = walletService.processWalletPayment(user, amount, description, tollPlazaId, vehicleId);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error processing wallet payment", e);
            return ResponseEntity.status(500).body(
                WalletResponse.failure("PAYMENT_ERROR", "Wallet payment failed: " + e.getMessage()));
        }
    }

    /**
     * Process payment using wallet balance (legacy endpoint for backward compatibility)
     */
    @PostMapping("/pay")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> pay(@RequestBody Map<String,Object> body){
        try {
            User user = getCurrentUser();
            if (user == null) {
                return ResponseEntity.status(401).body(Map.of("message", "User not authenticated"));
            }
            
            Long plazaId = body.get("plazaId") != null ? Long.valueOf(body.get("plazaId").toString()) : null;
            Long vehicleId = body.get("vehicleId") != null ? Long.valueOf(body.get("vehicleId").toString()) : null;
            
            if (plazaId == null || vehicleId == null) {
                return ResponseEntity.badRequest().body(Map.of("message","plazaId and vehicleId required"));
            }

            // Get toll plaza rate
            com.example.toll_plaza_system.entity.TollPlaza plaza = 
                userRepository.findById(1L).isPresent() ? 
                userRepository.findById(1L).get().getRoles().isEmpty() ? null : null : null;
            
            // For now, use a default rate - in production, get from toll plaza
            BigDecimal rate = new BigDecimal("50.00"); // Default toll rate
            
            String description = "Toll payment - Plaza ID: " + plazaId + ", Vehicle ID: " + vehicleId;
            WalletResponse response = walletService.processWalletPayment(user, rate, description, plazaId, vehicleId);
            
            if (response.isSuccess()) {
                return ResponseEntity.ok(Map.of(
                    "transactionId", response.getTransactionId(),
                    "amount", rate,
                    "walletBalance", response.getCurrentBalance(),
                    "status", "COMPLETED",
                    "message", "Payment completed successfully"
                ));
            } else {
                if ("INSUFFICIENT_BALANCE".equals(response.getError())) {
                    return ResponseEntity.status(402).body(Map.of("message", response.getMessage()));
                }
                return ResponseEntity.badRequest().body(Map.of("message", response.getMessage()));
            }
            
        } catch (Exception e) {
            logger.error("Error in legacy wallet payment", e);
            return ResponseEntity.status(500).body(Map.of("message", "Payment failed: " + e.getMessage()));
        }
    }

    // ===============================
    // WALLET INFORMATION ENDPOINTS
    // ===============================

    /**
     * Get current wallet balance
     */
    @GetMapping("/balance")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> getWalletBalance() {
        try {
            User user = getCurrentUser();
            if (user == null) {
                return ResponseEntity.status(401).body(
                    Map.of("success", false, "error", "User not authenticated"));
            }

            BigDecimal balance = walletService.getWalletBalance(user);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("balance", balance);
            response.put("formattedBalance", "₹" + balance.toString());
            response.put("userId", user.getId());
            response.put("username", user.getUsername());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error getting wallet balance", e);
            return ResponseEntity.status(500).body(
                Map.of("success", false, "error", "Failed to get wallet balance: " + e.getMessage()));
        }
    }

    /**
     * Get wallet transaction history
     */
    @GetMapping("/transactions")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> getTransactionHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            User user = getCurrentUser();
            if (user == null) {
                return ResponseEntity.status(401).body(
                    Map.of("success", false, "error", "User not authenticated"));
            }

            Pageable pageable = PageRequest.of(page, size);
            Page<WalletTransaction> transactionPage = walletService.getTransactionHistory(user, pageable);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("transactions", transactionPage.getContent());
            response.put("totalElements", transactionPage.getTotalElements());
            response.put("totalPages", transactionPage.getTotalPages());
            response.put("currentPage", page);
            response.put("size", size);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error getting wallet transaction history", e);
            return ResponseEntity.status(500).body(
                Map.of("success", false, "error", "Failed to get transaction history: " + e.getMessage()));
        }
    }

    /**
     * Get wallet statistics
     */
    @GetMapping("/stats")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> getWalletStatistics() {
        try {
            User user = getCurrentUser();
            if (user == null) {
                return ResponseEntity.status(401).body(
                    Map.of("success", false, "error", "User not authenticated"));
            }

            Map<String, Object> stats = walletService.getWalletStatistics(user);
            stats.put("success", true);

            return ResponseEntity.ok(stats);

        } catch (Exception e) {
            logger.error("Error getting wallet statistics", e);
            return ResponseEntity.status(500).body(
                Map.of("success", false, "error", "Failed to get wallet statistics: " + e.getMessage()));
        }
    }

    /**
     * Get recent wallet transactions (limited)
     */
    @GetMapping("/transactions/recent")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> getRecentTransactions(
            @RequestParam(defaultValue = "10") int limit) {
        try {
            User user = getCurrentUser();
            if (user == null) {
                return ResponseEntity.status(401).body(
                    Map.of("success", false, "error", "User not authenticated"));
            }

            List<WalletTransaction> recentTransactions = walletService.getTransactionHistory(user, limit);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("transactions", recentTransactions);
            response.put("count", recentTransactions.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error getting recent wallet transactions", e);
            return ResponseEntity.status(500).body(
                Map.of("success", false, "error", "Failed to get recent transactions: " + e.getMessage()));
        }
    }

    // ===============================
    // UTILITY ENDPOINTS
    // ===============================

    /**
     * Check if user has sufficient balance
     */
    @PostMapping("/check-balance")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> checkSufficientBalance(@RequestBody Map<String, Object> request) {
        try {
            User user = getCurrentUser();
            if (user == null) {
                return ResponseEntity.status(401).body(
                    Map.of("success", false, "error", "User not authenticated"));
            }

            BigDecimal requiredAmount = new BigDecimal(request.get("amount").toString());
            BigDecimal currentBalance = walletService.getWalletBalance(user);
            boolean hasSufficient = currentBalance.compareTo(requiredAmount) >= 0;

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("currentBalance", currentBalance);
            response.put("requiredAmount", requiredAmount);
            response.put("hasSufficientBalance", hasSufficient);
            response.put("shortfall", hasSufficient ? BigDecimal.ZERO : requiredAmount.subtract(currentBalance));

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error checking wallet balance", e);
            return ResponseEntity.status(500).body(
                Map.of("success", false, "error", "Failed to check balance: " + e.getMessage()));
        }
    }

    // ===============================
    // TEST ENDPOINTS (FOR DEVELOPMENT)
    // ===============================
    

    /**
     * CRITICAL FIX: Test endpoint to simulate successful Razorpay payment
     * This endpoint helps test the wallet balance update mechanism
     */
    @PostMapping("/test/simulate-payment-success")
    public ResponseEntity<Map<String, Object>> simulatePaymentSuccess(@RequestBody Map<String, Object> request) {
        try {
            Long userId = Long.valueOf(request.get("userId").toString());
            BigDecimal amount = new BigDecimal(request.get("amount").toString());
            String orderId = (String) request.getOrDefault("orderId", "test_order_" + System.currentTimeMillis());
            String paymentId = (String) request.getOrDefault("paymentId", "test_payment_" + System.currentTimeMillis());
            
            logger.info("Simulating payment success: userId={}, amount={}, orderId={}", userId, amount, orderId);
            
            // Add funds directly to user's wallet
            boolean success = walletService.addFundsToWallet(userId, amount, null);
            
            if (success) {
                BigDecimal newBalance = walletService.getWalletBalance(userId);
                return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Payment simulation successful",
                    "userId", userId,
                    "amount", amount,
                    "newBalance", newBalance,
                    "orderId", orderId,
                    "paymentId", paymentId,
                    "note", "This is a test simulation - use real payment endpoints in production"
                ));
            } else {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Failed to simulate payment"
                ));
            }
            
        } catch (Exception e) {
            logger.error("Error in payment simulation", e);
            return ResponseEntity.status(500).body(Map.of(
                "success", false,
                "error", "Payment simulation failed: " + e.getMessage()
            ));
        }
    }

    /**
     * CRITICAL FIX: Manual verification endpoint for stuck payments
     * Use this when Razorpay payment succeeded but wallet wasn't credited
     */
    @PostMapping("/manual-verify/{orderId}")
    public ResponseEntity<WalletResponse> manuallyVerifyPayment(@PathVariable String orderId,
                                                              @RequestParam(required = false) String paymentId) {
        try {
            logger.info("Manual verification requested for orderId: {}, paymentId: {}", orderId, paymentId);
            
            // Find wallet transaction by order ID
            Optional<WalletTransaction> walletTxOpt = walletTransactionRepository.findByGatewayOrderId(orderId);
            if (walletTxOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(
                    WalletResponse.failure("TRANSACTION_NOT_FOUND", "No wallet transaction found for order: " + orderId));
            }
            
            WalletTransaction walletTx = walletTxOpt.get();
            
            // Check if already completed
            if (walletTx.getStatus() == WalletTransactionStatus.COMPLETED) {
                User user = walletTx.getUser();
                BigDecimal currentBalance = user.getWalletBalance() != null ? user.getWalletBalance() : BigDecimal.ZERO;
                return ResponseEntity.ok(WalletResponse.success("Transaction already completed", 
                    walletTx.getAmount(), currentBalance));
            }
            
            // If paymentId provided, try to verify with Razorpay
            if (paymentId != null) {
                try {
                    Payment payment = razorpayClient.payments.fetch(paymentId);
                    String status = payment.get("status");
                    
                    if ("captured".equals(status)) {
                        // Process the successful payment
                        WalletResponse response = walletService.processWebhookPaymentSuccess(orderId, paymentId);
                        logger.info("Manual verification completed successfully for orderId: {}", orderId);
                        return ResponseEntity.ok(response);
                    } else {
                        return ResponseEntity.badRequest().body(
                            WalletResponse.failure("PAYMENT_NOT_CAPTURED", "Payment status: " + status));
                    }
                } catch (RazorpayException e) {
                    logger.error("Error fetching payment details from Razorpay: {}", e.getMessage());
                    return ResponseEntity.status(500).body(
                        WalletResponse.failure("RAZORPAY_ERROR", "Could not verify payment with Razorpay: " + e.getMessage()));
                }
            } else {
                // Manual credit without Razorpay verification (admin use)
                WalletResponse response = walletService.processWebhookPaymentSuccess(orderId, "manual_verification");
                logger.info("Manual verification (without paymentId) completed for orderId: {}", orderId);
                return ResponseEntity.ok(response);
            }
            
        } catch (Exception e) {
            logger.error("Error in manual payment verification", e);
            return ResponseEntity.status(500).body(
                WalletResponse.failure("VERIFICATION_ERROR", "Manual verification failed: " + e.getMessage()));
        }
    }

    /**
     * Test endpoint for wallet operations (without authentication)
     */
    @GetMapping("/test/balance")
    public ResponseEntity<Map<String, Object>> getTestWalletBalance() {
        try {
            // Use first user for testing
            User testUser = userRepository.findAll().stream().findFirst().orElse(null);
            if (testUser == null) {
                return ResponseEntity.ok(Map.of("success", false, "error", "No test user found"));
            }

            BigDecimal balance = walletService.getWalletBalance(testUser);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("balance", balance);
            response.put("formattedBalance", "₹" + balance.toString());
            response.put("testUser", testUser.getUsername());
            response.put("message", "This is a test endpoint - use authenticated endpoints in production");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error in test wallet balance endpoint", e);
            return ResponseEntity.status(500).body(
                Map.of("success", false, "error", "Test endpoint failed: " + e.getMessage()));
        }
    }

    // ===============================
    // HELPER METHODS
    // ===============================

    /**
     * Get current authenticated user
     */
    private User getCurrentUser() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || auth.getName() == null) {
                return null;
            }
            return userRepository.findByUsername(auth.getName()).orElse(null);
        } catch (Exception e) {
            logger.error("Error getting current user", e);
            return null;
        }
    }
}


