package com.example.toll_plaza_system.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.Map;
import java.util.HashMap;

@Controller
public class UserPagesController {


    @GetMapping("/user/pay")
    public String payPage() { return "user/pay"; }

    @GetMapping("/user/history")
    public String historyPage() { return "user/history"; }
    
    @GetMapping("/user/transaction-history")
    public String transactionHistoryPage() { return "transaction-history"; }
}

// Separate REST Controller for User API endpoints
@RestController
@RequestMapping("/user")
class UserApiController {
    
    @Autowired
    private com.example.toll_plaza_system.service.StripePaymentService stripePaymentService;
    
    @Autowired
    private com.example.toll_plaza_system.config.StripeConfig stripeConfig;
    
    @Autowired
    private com.example.toll_plaza_system.repository.TransactionRepository transactionRepository;
    
    @Autowired
    private com.example.toll_plaza_system.repository.VehicleRepository vehicleRepository;
    
    @Autowired
    private com.example.toll_plaza_system.repository.TollPlazaRepository tollPlazaRepository;
    
    @Autowired
    private com.example.toll_plaza_system.repository.UserRepository userRepository;
    
    @Autowired
    private com.example.toll_plaza_system.service.StripeQRPaymentService stripeQRPaymentService;
    
    @Autowired
    private com.example.toll_plaza_system.config.RazorpayConfig razorpayConfig;
    
    @Autowired
    private com.example.toll_plaza_system.service.WalletService walletService;
    
    private com.example.toll_plaza_system.entity.User getCurrentUser() {
        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) return null;
        return userRepository.findByUsername(auth.getName()).orElse(null);
    }
    
    @org.springframework.web.bind.annotation.PostMapping("/payment/initiate")
    public ResponseEntity<Map<String, Object>> initiatePayment(@org.springframework.web.bind.annotation.RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            String paymentMethod = (String) request.get("paymentMethod");
            java.math.BigDecimal amount = request.get("amount") != null ? new java.math.BigDecimal(request.get("amount").toString()) : null;
            String description = (String) request.get("description");
            Map<String, Object> metadata = (Map<String, Object>) request.get("metadata");
            Long tollPlazaId = metadata != null && metadata.get("tollPlazaId") != null ? 
                ((Number) metadata.get("tollPlazaId")).longValue() : null;
            Long vehicleId = metadata != null && metadata.get("vehicleId") != null ? 
                ((Number) metadata.get("vehicleId")).longValue() : null;
            
            if (paymentMethod == null || amount == null) {
                response.put("success", false);
                response.put("message", "Payment method and amount are required");
                return ResponseEntity.badRequest().body(response);
            }
            
            com.example.toll_plaza_system.entity.User user = getCurrentUser();
            if (user == null) {
                response.put("success", false);
                response.put("message", "User not authenticated");
                return ResponseEntity.status(401).body(response);
            }
            
            // Handle wallet payments
            if ("WALLET_PAY".equals(paymentMethod)) {
                return handleWalletPayment(user, amount, description, metadata, response);
            }
            
            // Handle Stripe payments
            if ("STRIPE".equals(paymentMethod)) {
                return handleStripeDirectPayment(user, amount, description, metadata, response);
            }
            
            // Handle Razorpay payments (Live Integration)
            if (paymentMethod.startsWith("UPI_") || "RAZORPAY".equals(paymentMethod) || 
                "NET_BANKING".equals(paymentMethod) || paymentMethod.startsWith("CARD_")) {
                return handleRazorpayPayment(user, amount, description, metadata, paymentMethod, response);
            }
            
            response.put("success", false);
            response.put("message", "Unsupported payment method: " + paymentMethod);
            return ResponseEntity.badRequest().body(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Payment initiation failed: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    private ResponseEntity<Map<String, Object>> handleStripePayment(com.example.toll_plaza_system.entity.User user, java.math.BigDecimal amount, String description, Map<String, Object> metadata, Map<String, Object> response) {
        try {
            // Create QR payment session using our StripeQRPaymentService
            com.example.toll_plaza_system.entity.QRPaymentSession qrSession = stripeQRPaymentService.createQRPaymentSession(
                user, amount, description != null ? description : "Toll Payment"
            );
            
            // Create local transaction linked to QR session
            com.example.toll_plaza_system.entity.Transaction tx = new com.example.toll_plaza_system.entity.Transaction();
            tx.setAmount(amount);
            tx.setUser(user);
            tx.setPaymentGateway("STRIPE");
            tx.setPaymentMethod("QR_CODE");
            tx.setPaymentStatus(com.example.toll_plaza_system.entity.Transaction.PaymentStatus.PENDING);
            tx.setPaymentGatewayTransactionId(qrSession.getStripeSessionId());
            tx.setGatewayOrderId(qrSession.getSessionId());
            
            // Set transaction type based on metadata
            if (metadata != null && "WALLET_TOPUP".equals(metadata.get("paymentType"))) {
                tx.setTransactionType(com.example.toll_plaza_system.entity.Transaction.TransactionType.TOLL_PAYMENT);
            } else {
                tx.setTransactionType(com.example.toll_plaza_system.entity.Transaction.TransactionType.TOLL_PAYMENT);
                
                // Set vehicle if provided
                if (metadata != null && metadata.get("vehicleId") != null) {
                    Long vehicleId = ((Number) metadata.get("vehicleId")).longValue();
                    com.example.toll_plaza_system.entity.Vehicle vehicle = vehicleRepository.findById(vehicleId).orElse(null);
                    if (vehicle != null) {
                        tx.setVehicle(vehicle);
                    }
                }
            }
            
            tx = transactionRepository.save(tx);
            
            // Return QR payment data for frontend to display
            response.put("success", true);
            response.put("gateway", "STRIPE_QR");
            response.put("qrPaymentData", Map.of(
                "sessionId", qrSession.getSessionId(),
                "qrCodeData", qrSession.getQrCodeData(),
                "paymentUrl", qrSession.getPaymentUrl(),
                "amount", qrSession.getAmount(),
                "description", qrSession.getDescription(),
                "transactionId", tx.getId(),
                "status", qrSession.getStatus().toString()
            ));
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Stripe QR payment initiation failed: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    private ResponseEntity<Map<String, Object>> handleStripeDirectPayment(com.example.toll_plaza_system.entity.User user, java.math.BigDecimal amount, String description, Map<String, Object> metadata, Map<String, Object> response) {
        try {
            // Create pending transaction for stripe payment
            com.example.toll_plaza_system.entity.Transaction transaction = new com.example.toll_plaza_system.entity.Transaction();
            transaction.setUser(user);
            transaction.setAmount(amount);
            transaction.setTransactionType(com.example.toll_plaza_system.entity.Transaction.TransactionType.TOLL_PAYMENT);
            transaction.setPaymentMethod("STRIPE");
            transaction.setTransactionReference("TXN_" + System.currentTimeMillis());
            transaction.setPaymentCurrency("INR");
            transaction.setPaymentStatus(com.example.toll_plaza_system.entity.Transaction.PaymentStatus.PENDING);
            transaction.setPaymentGateway("STRIPE");
            
            // Set vehicle and toll plaza from metadata if available
            if (metadata != null && metadata.containsKey("vehicleId")) {
                try {
                    Long vehicleId = Long.valueOf(metadata.get("vehicleId").toString());
                    vehicleRepository.findById(vehicleId).ifPresent(transaction::setVehicle);
                } catch (Exception e) {
                    // Ignore invalid vehicle ID
                }
            }
            
            if (metadata != null && metadata.containsKey("tollPlazaId")) {
                try {
                    Long plazaId = Long.valueOf(metadata.get("tollPlazaId").toString());
                    tollPlazaRepository.findById(plazaId).ifPresent(transaction::setTollPlaza);
                } catch (Exception e) {
                    // Ignore invalid plaza ID
                }
            }
            
            // Store metadata as JSON string
            if (metadata != null && !metadata.isEmpty()) {
                try {
                    transaction.setTransactionMetadata(metadata.toString());
                } catch (Exception e) {
                    // Ignore serialization errors
                }
            }
            
            transactionRepository.save(transaction);

            // Create Stripe PaymentIntent
            long amountCents = amount.multiply(new java.math.BigDecimal(100)).longValue();
            
            // Get toll plaza and vehicle info for description
            String stripeDescription = description != null ? description : "Toll Payment";
            if (metadata != null && metadata.containsKey("tollPlazaId") && metadata.containsKey("vehicleId")) {
                try {
                    Long plazaId = Long.valueOf(metadata.get("tollPlazaId").toString());
                    Long vehicleId = Long.valueOf(metadata.get("vehicleId").toString());
                    java.util.Optional<com.example.toll_plaza_system.entity.TollPlaza> plazaOpt = tollPlazaRepository.findById(plazaId);
                    java.util.Optional<com.example.toll_plaza_system.entity.Vehicle> vehicleOpt = vehicleRepository.findById(vehicleId);
                    
                    if (plazaOpt.isPresent() && vehicleOpt.isPresent()) {
                        stripeDescription = "Toll payment for " + plazaOpt.get().getName() + " - " + vehicleOpt.get().getLicensePlate();
                    }
                } catch (Exception e) {
                    // Use default description if unable to get plaza/vehicle info
                }
            }
            
            com.stripe.model.PaymentIntent paymentIntent = stripePaymentService.createPaymentIntent(
                amountCents, stripeConfig.getCurrency(), stripeDescription, null);
            
            transaction.setPaymentGatewayTransactionId(paymentIntent.getId());
            transaction.setGatewayOrderId(paymentIntent.getId());
            transactionRepository.save(transaction);
            
            response.put("success", true);
            response.put("message", "Stripe payment initiated successfully");
            response.put("client_secret", paymentIntent.getClientSecret());
            response.put("stripe_publishable_key", stripeConfig.getPublicKey());
            response.put("transactionId", transaction.getId());
            response.put("amount", amount);
            response.put("currency", stripeConfig.getCurrency());
            response.put("gateway", "STRIPE");
            response.put("paymentIntentId", paymentIntent.getId());
            
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Stripe payment initiation failed: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    private ResponseEntity<Map<String, Object>> handleWalletPayment(com.example.toll_plaza_system.entity.User user, java.math.BigDecimal amount, String description, Map<String, Object> metadata, Map<String, Object> response) {
        try {
            // Use the new comprehensive wallet service for payment processing
            Long tollPlazaId = metadata != null && metadata.get("tollPlazaId") != null ? 
                ((Number) metadata.get("tollPlazaId")).longValue() : null;
            Long vehicleId = metadata != null && metadata.get("vehicleId") != null ? 
                ((Number) metadata.get("vehicleId")).longValue() : null;

            // Use the injected wallet service for comprehensive transaction handling
            com.example.toll_plaza_system.dto.WalletResponse walletResponse = 
                walletService.processWalletPayment(user, amount, description, tollPlazaId, vehicleId);
            
            if (walletResponse.isSuccess()) {
                response.put("success", true);
                response.put("gateway", "WALLET");
                response.put("orderId", "wallet_" + walletResponse.getTransactionId());
                response.put("message", walletResponse.getMessage());
                response.put("walletBalance", walletResponse.getCurrentBalance());
                response.put("transactionId", walletResponse.getTransactionId());
                response.put("amount", amount);
                
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("error", walletResponse.getError());
                response.put("message", walletResponse.getMessage());
                
                if ("INSUFFICIENT_BALANCE".equals(walletResponse.getError())) {
                    response.put("currentBalance", walletResponse.getCurrentBalance());
                    return ResponseEntity.status(402).body(response); // Payment Required
                }
                return ResponseEntity.badRequest().body(response);
            }
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Wallet payment failed: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    
    // Handle Razorpay Live Payments
    private ResponseEntity<Map<String, Object>> handleRazorpayPayment(com.example.toll_plaza_system.entity.User user, java.math.BigDecimal amount, String description, Map<String, Object> metadata, String paymentMethod, Map<String, Object> response) {
        try {
            // Create transaction record
            com.example.toll_plaza_system.entity.Transaction transaction = new com.example.toll_plaza_system.entity.Transaction();
            transaction.setUser(user);
            transaction.setAmount(amount);
            transaction.setTransactionType(com.example.toll_plaza_system.entity.Transaction.TransactionType.TOLL_PAYMENT);
            transaction.setPaymentMethod(paymentMethod);
            transaction.setTransactionReference("RZP_" + System.currentTimeMillis());
            transaction.setPaymentCurrency("INR");
            transaction.setPaymentStatus(com.example.toll_plaza_system.entity.Transaction.PaymentStatus.PENDING);
            transaction.setPaymentGateway("RAZORPAY");
            
            // Set vehicle and toll plaza from metadata
            if (metadata != null && metadata.containsKey("vehicleId")) {
                try {
                    Long vehicleId = Long.valueOf(metadata.get("vehicleId").toString());
                    vehicleRepository.findById(vehicleId).ifPresent(transaction::setVehicle);
                } catch (Exception e) {
                    // Ignore invalid vehicle ID
                }
            }
            
            if (metadata != null && metadata.containsKey("tollPlazaId")) {
                try {
                    Long plazaId = Long.valueOf(metadata.get("tollPlazaId").toString());
                    tollPlazaRepository.findById(plazaId).ifPresent(transaction::setTollPlaza);
                } catch (Exception e) {
                    // Ignore invalid plaza ID
                }
            }
            
            // Store metadata
            if (metadata != null && !metadata.isEmpty()) {
                try {
                    transaction.setTransactionMetadata(metadata.toString());
                } catch (Exception e) {
                    // Ignore serialization errors
                }
            }
            
            transaction = transactionRepository.save(transaction);
            
            // Create Razorpay order
            com.razorpay.RazorpayClient razorpayClient = new com.razorpay.RazorpayClient(razorpayConfig.getKeyId(), razorpayConfig.getKeySecret());
            
            // Amount in paise (smallest currency unit)
            int amountInPaise = amount.multiply(new java.math.BigDecimal(100)).intValue();
            
            org.json.JSONObject orderRequest = new org.json.JSONObject();
            orderRequest.put("amount", amountInPaise);
            orderRequest.put("currency", "INR");
            orderRequest.put("receipt", "TXN_" + transaction.getId());
            orderRequest.put("payment_capture", true);
            
            // Add notes
            org.json.JSONObject notes = new org.json.JSONObject();
            notes.put("transaction_id", transaction.getId());
            notes.put("user_id", user.getId());
            notes.put("payment_type", "toll_payment");
            if (metadata != null && metadata.get("tollPlazaId") != null) {
                notes.put("toll_plaza_id", metadata.get("tollPlazaId").toString());
            }
            if (metadata != null && metadata.get("vehicleId") != null) {
                notes.put("vehicle_id", metadata.get("vehicleId").toString());
            }
            orderRequest.put("notes", notes);
            
            com.razorpay.Order order = razorpayClient.orders.create(orderRequest);
            
            // Update transaction with Razorpay order ID
            transaction.setGatewayOrderId(order.get("id"));
            transactionRepository.save(transaction);
            
            // Prepare response for frontend Razorpay integration
            response.put("success", true);
            response.put("gateway", "RAZORPAY");
            response.put("orderId", order.get("id"));
            response.put("amount", amountInPaise);
            response.put("currency", "INR");
            response.put("transactionId", transaction.getId());
            response.put("message", "Razorpay order created successfully");
            
            // Add Razorpay configuration for frontend
            response.put("razorpay_key", razorpayConfig.getKeyId());
            response.put("customer_name", user.getFullName() != null ? user.getFullName() : user.getUsername());
            response.put("customer_email", user.getEmail());
            response.put("description", description != null ? description : "Toll Payment");
            
            // Add callback URLs
            response.put("callback_url", "/user/payment/callback");
            response.put("cancel_url", "/user/dashboard?payment=cancelled");
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Razorpay payment initiation failed: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    @org.springframework.web.bind.annotation.PostMapping("/payment/simulate-success")
    public ResponseEntity<Map<String, Object>> simulatePaymentSuccess(@org.springframework.web.bind.annotation.RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // This is for demo simulation of Razorpay payments
            String orderId = (String) request.get("orderId");
            String paymentMethod = (String) request.get("paymentMethod");
            
            response.put("success", true);
            response.put("message", "Payment simulation completed");
            response.put("orderId", orderId);
            response.put("paymentMethod", paymentMethod);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Payment simulation failed: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    @org.springframework.web.bind.annotation.PostMapping("/payment/verify")
    public ResponseEntity<Map<String, Object>> verifyPayment(@org.springframework.web.bind.annotation.RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            String gateway = (String) request.get("gateway");
            
            if ("RAZORPAY".equals(gateway)) {
                // Handle Razorpay payment verification
                String orderId = (String) request.get("orderId");
                String paymentId = (String) request.get("paymentId");
                String signature = (String) request.get("signature");
                
                // Find transaction by order ID
                java.util.Optional<com.example.toll_plaza_system.entity.Transaction> txOpt = 
                    transactionRepository.findByGatewayOrderId(orderId);
                
                if (txOpt.isPresent()) {
                    com.example.toll_plaza_system.entity.Transaction transaction = txOpt.get();
                    
                    // Verify signature
                    boolean isValidSignature = verifyRazorpaySignature(orderId, paymentId, signature);
                    
                    if (isValidSignature) {
                        // Update transaction status
                        transaction.setPaymentStatus(com.example.toll_plaza_system.entity.Transaction.PaymentStatus.COMPLETED);
                        transaction.setGatewayPaymentId(paymentId);
                        transaction.setGatewaySignature(signature);
                        transaction.setPaymentMethod(transaction.getPaymentMethod());
                        transactionRepository.save(transaction);
                        
                        response.put("success", true);
                        response.put("verified", true);
                        response.put("message", "Payment verified and completed successfully");
                        response.put("orderId", orderId);
                        response.put("paymentId", paymentId);
                        response.put("transactionId", transaction.getId());
                        response.put("amount", transaction.getAmount());
                    } else {
                        transaction.setPaymentStatus(com.example.toll_plaza_system.entity.Transaction.PaymentStatus.FAILED);
                        transaction.setFailureReason("Invalid payment signature");
                        transactionRepository.save(transaction);
                        
                        response.put("success", false);
                        response.put("verified", false);
                        response.put("message", "Payment signature verification failed");
                    }
                } else {
                    response.put("success", false);
                    response.put("message", "Transaction not found for order ID: " + orderId);
                }
                
            } else if ("STRIPE".equals(gateway)) {
                // Handle Stripe verification
                String paymentIntentId = (String) request.get("paymentIntentId");
                Long transactionId = request.get("transactionId") != null ? ((Number) request.get("transactionId")).longValue() : null;
                
                if (paymentIntentId != null) {
                    com.example.toll_plaza_system.entity.User user = getCurrentUser();
                    if (user == null) {
                        response.put("success", false);
                        response.put("message", "User not authenticated");
                        return ResponseEntity.status(401).body(response);
                    }
                    
                    // Verify with Stripe
                    com.stripe.model.PaymentIntent paymentIntent = stripePaymentService.retrievePaymentIntent(paymentIntentId);
                    boolean isSucceeded = "succeeded".equals(paymentIntent.getStatus());
                    
                    // Find and update local transaction
                    java.util.Optional<com.example.toll_plaza_system.entity.Transaction> txOpt = transactionId != null 
                        ? transactionRepository.findById(transactionId)
                        : transactionRepository.findByPaymentGatewayTransactionId(paymentIntentId);
                        
                    if (txOpt.isPresent()) {
                        com.example.toll_plaza_system.entity.Transaction tx = txOpt.get();
                        
                        // Verify user owns this transaction
                        if (!user.getId().equals(tx.getUser().getId())) {
                            response.put("success", false);
                            response.put("message", "Unauthorized access to transaction");
                            return ResponseEntity.status(403).body(response);
                        }
                        
                        if (isSucceeded) {
                            tx.setPaymentStatus(com.example.toll_plaza_system.entity.Transaction.PaymentStatus.COMPLETED);
                            tx.setGatewayPaymentId(paymentIntent.getId());
                            // Update user wallet balance if this was a wallet top-up
                            if (tx.getTransactionMetadata() != null && tx.getTransactionMetadata().contains("WALLET_TOPUP")) {
                                java.math.BigDecimal currentBalance = user.getWalletBalance() != null ? user.getWalletBalance() : java.math.BigDecimal.ZERO;
                                java.math.BigDecimal newBalance = currentBalance.add(tx.getAmount());
                                user.setWalletBalance(newBalance);
                                userRepository.save(user);
                            }
                        } else {
                            tx.setPaymentStatus(com.example.toll_plaza_system.entity.Transaction.PaymentStatus.FAILED);
                            tx.setFailureReason(paymentIntent.getLastPaymentError() != null 
                                ? paymentIntent.getLastPaymentError().getMessage() 
                                : "Payment failed");
                        }
                        
                        transactionRepository.save(tx);
                        
                        response.put("success", true);
                        response.put("verified", isSucceeded);
                        response.put("paymentStatus", paymentIntent.getStatus());
                        response.put("paymentIntentId", paymentIntentId);
                        response.put("transactionId", tx.getId());
                        response.put("message", isSucceeded ? "Payment completed successfully" : "Payment failed");
                        
                    } else {
                        response.put("success", false);
                        response.put("message", "Transaction not found");
                        return ResponseEntity.notFound().build();
                    }
                    
                } else {
                    response.put("success", false);
                    response.put("message", "Payment Intent ID required for Stripe verification");
                }
                
            } else {
                response.put("success", false);
                response.put("message", "Unsupported payment gateway: " + gateway);
                return ResponseEntity.badRequest().body(response);
            }
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Payment verification failed: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    // Razorpay signature verification
    private boolean verifyRazorpaySignature(String orderId, String paymentId, String signature) {
        try {
            // Create expected signature using Razorpay's method
            String body = orderId + "|" + paymentId;
            
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(razorpayConfig.getKeySecret().getBytes(), "HmacSHA256"));
            
            byte[] signatureBytes = mac.doFinal(body.getBytes());
            
            // Convert to hex string
            StringBuilder hexString = new StringBuilder();
            for (byte b : signatureBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            
            String calculatedSignature = hexString.toString();
            
            return calculatedSignature.equals(signature);
            
        } catch (Exception e) {
            System.err.println("Signature verification error: " + e.getMessage());
            return false;
        }
    }
    
    @GetMapping("/payment/methods")
    public ResponseEntity<Map<String, Object>> getPaymentMethods() {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Create payment methods structure expected by frontend
            Map<String, Object> methodsByCategory = new HashMap<>();
            
            // UPI Methods
            methodsByCategory.put("UPI", java.util.List.of(
                Map.of("method", Map.of("name", "UPI_GOOGLEPAY", "displayName", "Google Pay")),
                Map.of("method", Map.of("name", "UPI_PHONEPE", "displayName", "PhonePe")),
                Map.of("method", Map.of("name", "UPI_PAYTM", "displayName", "Paytm UPI"))
            ));
            
            // Net Banking
            methodsByCategory.put("NET_BANKING", java.util.List.of(
                Map.of("method", Map.of("name", "NET_BANKING", "displayName", "Net Banking"))
            ));
            
            // Wallet
            methodsByCategory.put("WALLET", java.util.List.of(
                Map.of("method", Map.of("name", "WALLET_PAY", "displayName", "Digital Wallet"))
            ));
            
            // Gateway (Razorpay/Stripe)
            methodsByCategory.put("GATEWAY", java.util.List.of(
                Map.of("method", Map.of("name", "RAZORPAY", "displayName", "Razorpay Gateway")),
                Map.of("method", Map.of("name", "STRIPE", "displayName", "Stripe Payment"))
            ));
            
            response.put("methodsByCategory", methodsByCategory);
            
            // UPI Methods array
            response.put("upiMethods", java.util.List.of(
                Map.of("method", "UPI_GOOGLEPAY", "displayName", "Google Pay"),
                Map.of("method", "UPI_PHONEPE", "displayName", "PhonePe"),
                Map.of("method", "UPI_PAYTM", "displayName", "Paytm UPI")
            ));
            
            // Card Methods (empty for now)
            response.put("cardMethods", java.util.List.of());
            
            // Wallet Methods
            response.put("walletMethods", java.util.List.of(
                Map.of("method", "WALLET_PAY", "displayName", "Digital Wallet")
            ));
            
            // Recommended Methods
            response.put("recommendedMethods", java.util.List.of(
                Map.of("method", "UPI_GOOGLEPAY", "displayName", "Google Pay"),
                Map.of("method", "UPI_PHONEPE", "displayName", "PhonePe")
            ));
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("error", "Failed to load payment methods: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    @GetMapping("/payment/recommendations")
    public ResponseEntity<Map<String, Object>> getPaymentRecommendations() {
        Map<String, Object> response = new HashMap<>();
        
        try {
            response.put("recommended", java.util.List.of(
                Map.of("method", "UPI_GOOGLEPAY", "displayName", "Google Pay", "priority", 1),
                Map.of("method", "UPI_PHONEPE", "displayName", "PhonePe", "priority", 2),
                Map.of("method", "STRIPE", "displayName", "Stripe Payment", "priority", 3)
            ));
            
            response.put("topUPI", java.util.List.of(
                Map.of("method", "UPI_GOOGLEPAY", "displayName", "Google Pay"),
                Map.of("method", "UPI_PHONEPE", "displayName", "PhonePe"),
                Map.of("method", "UPI_PAYTM", "displayName", "Paytm UPI")
            ));
            
            response.put("fastPayments", java.util.List.of(
                Map.of("method", "WALLET_PAY", "displayName", "Digital Wallet"),
                Map.of("method", "STRIPE", "displayName", "Stripe Payment")
            ));
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("error", "Failed to load payment recommendations: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    /**
     * Check QR payment session status
     */
    @GetMapping("/qr-payment/status/{sessionId}")
    public ResponseEntity<Map<String, Object>> checkQRPaymentStatus(@org.springframework.web.bind.annotation.PathVariable String sessionId) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            com.example.toll_plaza_system.entity.User user = getCurrentUser();
            if (user == null) {
                response.put("success", false);
                response.put("message", "User not authenticated");
                return ResponseEntity.status(401).body(response);
            }
            
            com.example.toll_plaza_system.entity.QRPaymentSession qrSession = stripeQRPaymentService.getPaymentSession(sessionId);
            if (qrSession == null || !qrSession.getUser().getId().equals(user.getId())) {
                response.put("success", false);
                response.put("message", "QR payment session not found");
                return ResponseEntity.notFound().build();
            }
            
            response.put("success", true);
            response.put("sessionId", qrSession.getSessionId());
            response.put("status", qrSession.getStatus().toString());
            response.put("amount", qrSession.getAmount());
            response.put("description", qrSession.getDescription());
            response.put("createdAt", qrSession.getCreatedAt().toString());
            
            if (qrSession.getPaidAt() != null) {
                response.put("paidAt", qrSession.getPaidAt().toString());
            }
            
            // If payment is completed, also return transaction details
            if (qrSession.getStatus() == com.example.toll_plaza_system.entity.PaymentStatus.COMPLETED) {
                java.util.Optional<com.example.toll_plaza_system.entity.Transaction> txOpt = 
                    transactionRepository.findByGatewayOrderId(sessionId);
                if (txOpt.isPresent()) {
                    com.example.toll_plaza_system.entity.Transaction tx = txOpt.get();
                    response.put("transactionData", Map.of(
                        "transactionId", tx.getId(),
                        "amount", tx.getAmount(),
                        "paymentStatus", tx.getPaymentStatus().toString(),
                        "paymentGateway", tx.getPaymentGateway(),
                        "paymentMethod", tx.getPaymentMethod(),
                        "transactionTime", tx.getTransactionTime().toString(),
                        "vehicleId", tx.getVehicle() != null ? tx.getVehicle().getId() : null,
                        "vehiclePlate", tx.getVehicle() != null ? tx.getVehicle().getLicensePlate() : null
                    ));
                }
            }
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to check payment status: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    /**
     * Complete QR payment transaction (called after successful Stripe payment)
     */
    @org.springframework.web.bind.annotation.PostMapping("/qr-payment/complete")
    public ResponseEntity<Map<String, Object>> completeQRPayment(@org.springframework.web.bind.annotation.RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            String sessionId = (String) request.get("sessionId");
            String stripeSessionId = (String) request.get("stripeSessionId");
            
            com.example.toll_plaza_system.entity.User user = getCurrentUser();
            if (user == null) {
                response.put("success", false);
                response.put("message", "User not authenticated");
                return ResponseEntity.status(401).body(response);
            }
            
            // Process successful payment through QR service
            com.example.toll_plaza_system.entity.QRPaymentSession qrSession = 
                stripeQRPaymentService.processSuccessfulPayment(stripeSessionId);
            
            if (qrSession != null) {
                // Update local transaction status
                java.util.Optional<com.example.toll_plaza_system.entity.Transaction> txOpt = 
                    transactionRepository.findByGatewayOrderId(sessionId);
                
                if (txOpt.isPresent()) {
                    com.example.toll_plaza_system.entity.Transaction tx = txOpt.get();
                    tx.setPaymentStatus(com.example.toll_plaza_system.entity.Transaction.PaymentStatus.COMPLETED);
                    tx.setTransactionTime(java.time.LocalDateTime.now());
                    transactionRepository.save(tx);
                    
                    response.put("success", true);
                    response.put("message", "Payment completed successfully");
                    response.put("transactionData", Map.of(
                        "transactionId", tx.getId(),
                        "amount", tx.getAmount(),
                        "paymentStatus", tx.getPaymentStatus().toString(),
                        "paymentGateway", tx.getPaymentGateway(),
                        "paymentMethod", tx.getPaymentMethod(),
                        "transactionTime", tx.getTransactionTime().toString(),
                        "vehicleId", tx.getVehicle() != null ? tx.getVehicle().getId() : null,
                        "vehiclePlate", tx.getVehicle() != null ? tx.getVehicle().getLicensePlate() : null,
                        "description", qrSession.getDescription()
                    ));
                } else {
                    response.put("success", false);
                    response.put("message", "Transaction not found");
                }
            } else {
                response.put("success", false);
                response.put("message", "QR payment session not found");
            }
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to complete payment: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
}


