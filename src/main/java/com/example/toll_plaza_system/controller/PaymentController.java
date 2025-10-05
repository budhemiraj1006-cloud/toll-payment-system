package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.entity.TollPlaza;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.entity.Vehicle;
import com.example.toll_plaza_system.repository.TransactionRepository;
import com.example.toll_plaza_system.repository.TollPlazaRepository;
import com.example.toll_plaza_system.repository.UserRepository;
import com.example.toll_plaza_system.repository.VehicleRepository;
import com.example.toll_plaza_system.service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.HashMap;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    
    @Autowired
    private com.example.toll_plaza_system.service.StripePaymentService stripePaymentService;
    
    @Autowired
    private com.example.toll_plaza_system.config.StripeConfig stripeConfig;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private TollPlazaRepository tollPlazaRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired(required = false)
    private EmailService emailService;
    
    @Autowired(required = false)
    private com.example.toll_plaza_system.service.RealTimeTransactionService realTimeTransactionService;

    @PostMapping("/create-intent")
    public ResponseEntity<Map<String, String>> createIntent(@RequestBody Map<String, Object> req) throws com.stripe.exception.StripeException {
        long amountCents = ((Number) req.getOrDefault("amount", 0)).longValue();
        String currency = String.valueOf(req.getOrDefault("currency", "inr"));
        String description = String.valueOf(req.getOrDefault("description", "Toll payment"));
        
        User currentUser = currentUser();
        if (currentUser == null) {
            return ResponseEntity.status(401).body(Map.of("error", "User not authenticated"));
        }

        com.stripe.model.PaymentIntent intent = stripePaymentService.createPaymentIntent(amountCents, currency, description, null);

        Transaction tx = new Transaction();
        tx.setAmount(java.math.BigDecimal.valueOf(amountCents).movePointLeft(2));
        tx.setTransactionType(Transaction.TransactionType.TOLL_PAYMENT);
        tx.setPaymentStatus(Transaction.PaymentStatus.PENDING);
        tx.setPaymentGatewayTransactionId(intent.getId());
        tx.setUser(currentUser);
        tx.setTransactionTime(java.time.LocalDateTime.now());
        tx.setPaymentGateway("STRIPE");
        tx.setPaymentMethod("CARD");
        
        if (req.containsKey("tollPlazaId")) {
            Long tollPlazaId = ((Number) req.get("tollPlazaId")).longValue();
            tollPlazaRepository.findById(tollPlazaId).ifPresent(tx::setTollPlaza);
        }
        
        if (req.containsKey("vehicleId")) {
            Long vehicleId = ((Number) req.get("vehicleId")).longValue();
            vehicleRepository.findById(vehicleId).ifPresent(tx::setVehicle);
        }
        
        tx = transactionRepository.save(tx);
        
        if (realTimeTransactionService != null) {
            realTimeTransactionService.broadcastTransactionCreated(tx);
        }

        return ResponseEntity.ok(Map.of(
                "paymentIntentId", intent.getId(),
                "clientSecret", intent.getClientSecret()
        ));
    }

    @PostMapping("/verify")
    public ResponseEntity<Map<String, Object>> verifyPayment(@RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            String paymentIntentId = request.get("paymentIntentId");
            if (paymentIntentId == null || paymentIntentId.isEmpty()) {
                response.put("success", false);
                response.put("error", "MISSING_PAYMENT_INTENT_ID");
                return ResponseEntity.badRequest().body(response);
            }

            com.stripe.model.PaymentIntent intent = stripePaymentService.retrievePaymentIntent(paymentIntentId);
            boolean isValid = "succeeded".equals(intent.getStatus());
            
            Optional<Transaction> txOpt = transactionRepository.findByPaymentGatewayTransactionId(paymentIntentId);
            if (txOpt.isPresent()) {
                Transaction tx = txOpt.get();
                Transaction.PaymentStatus oldStatus = tx.getPaymentStatus();
                
                if (isValid) {
                    tx.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
                } else {
                    tx.setPaymentStatus(Transaction.PaymentStatus.FAILED);
                }
                tx = transactionRepository.save(tx);
                
                if (realTimeTransactionService != null && oldStatus != tx.getPaymentStatus()) {
                    realTimeTransactionService.broadcastTransactionStatusChanged(tx, oldStatus, tx.getPaymentStatus());
                }
            }

            response.put("success", true);
            response.put("valid", isValid);
            response.put("paymentStatus", intent.getStatus());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "VERIFICATION_ERROR");
            response.put("message", "Failed to verify payment: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    private User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) return null;
        return userRepository.findByUsername(auth.getName()).orElse(null);
    }

    @PostMapping("/qr/init")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> initQr(@RequestBody Map<String, Object> body) {
        Long plazaId = body.get("plazaId") != null ? ((Number) body.get("plazaId")).longValue() : null;
        Long vehicleId = body.get("vehicleId") != null ? ((Number) body.get("vehicleId")).longValue() : null;
        if (plazaId == null || vehicleId == null) return ResponseEntity.badRequest().body(Map.of("message", "plazaId and vehicleId required"));

        TollPlaza plaza = tollPlazaRepository.findById(plazaId).orElse(null);
        Vehicle vehicle = vehicleRepository.findById(vehicleId).orElse(null);
        User user = currentUser();
        if (plaza == null || vehicle == null || user == null) return ResponseEntity.badRequest().body(Map.of("message", "Invalid input"));

        BigDecimal amount = plaza.getRate() != null ? plaza.getRate() : BigDecimal.ZERO;
        Transaction tx = new Transaction();
        tx.setAmount(amount);
        tx.setTransactionType(Transaction.TransactionType.TOLL_PAYMENT);
        tx.setPaymentStatus(Transaction.PaymentStatus.PENDING);
        tx.setUser(user);
        tx.setTollPlaza(plaza);
        tx.setVehicle(vehicle);
        tx = transactionRepository.save(tx);
        
        if (realTimeTransactionService != null) {
            realTimeTransactionService.broadcastTransactionCreated(tx);
        }

        String qrUrl = "/toll-plaza-api/api/payments/qr/confirm?tx=" + tx.getId();
        Map<String, Object> resp = new HashMap<>();
        resp.put("transactionId", tx.getId());
        resp.put("amount", amount);
        resp.put("qrUrl", qrUrl);
        return ResponseEntity.ok(resp);
    }

    @GetMapping("/qr/status")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> statusQr(@RequestParam("tx") Long txId) {
        Optional<Transaction> txOpt = transactionRepository.findById(txId);
        if (txOpt.isEmpty()) return ResponseEntity.notFound().build();
        Transaction tx = txOpt.get();
        return ResponseEntity.ok(Map.of(
                "status", tx.getPaymentStatus(),
                "transactionId", tx.getId()
        ));
    }

    @GetMapping("/qr/confirm")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> confirmQr(@RequestParam("tx") Long txId) {
        Optional<Transaction> txOpt = transactionRepository.findById(txId);
        if (txOpt.isEmpty()) return ResponseEntity.notFound().build();
        Transaction tx = txOpt.get();
        if (tx.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED) {
            return ResponseEntity.ok(Map.of("message", "already completed", "transactionId", tx.getId()));
        }
        User user = currentUser();
        if (user == null || !user.getId().equals(tx.getUser() != null ? tx.getUser().getId() : null)) {
            return ResponseEntity.status(403).body(Map.of("message", "Forbidden"));
        }
        BigDecimal amount = tx.getAmount() != null ? tx.getAmount() : BigDecimal.ZERO;
        if (user.getWalletBalance().compareTo(amount) < 0) {
            return ResponseEntity.status(402).body(Map.of("message", "Insufficient wallet balance"));
        }
        user.setWalletBalance(user.getWalletBalance().subtract(amount));
        userRepository.save(user);
        
        Transaction.PaymentStatus oldStatus = tx.getPaymentStatus();
        tx.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
        tx.setPaymentGateway("WALLET");
        tx.setPaymentMethod("WALLET_PAY");
        if (tx.getTransactionTime() == null) {
            tx.setTransactionTime(java.time.LocalDateTime.now());
        }
        tx = transactionRepository.save(tx);
        
        if (realTimeTransactionService != null && oldStatus != tx.getPaymentStatus()) {
            realTimeTransactionService.broadcastTransactionStatusChanged(tx, oldStatus, tx.getPaymentStatus());
        }
        return ResponseEntity.ok(Map.of("transactionId", tx.getId(), "status", tx.getPaymentStatus()));
    }
    
    @PostMapping("/stripe/initiate")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> initiateStripePayment(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            Long tollPlazaId = request.get("tollPlazaId") != null ? ((Number) request.get("tollPlazaId")).longValue() : null;
            Long vehicleId = request.get("vehicleId") != null ? ((Number) request.get("vehicleId")).longValue() : null;
            BigDecimal amount = request.get("amount") != null ? new BigDecimal(request.get("amount").toString()) : null;
            
            if (tollPlazaId == null || vehicleId == null || amount == null) {
                response.put("success", false);
                response.put("message", "Missing required parameters");
                return ResponseEntity.badRequest().body(response);
            }
            
            User user = currentUser();
            if (user == null) {
                response.put("success", false);
                response.put("message", "User not authenticated");
                return ResponseEntity.status(401).body(response);
            }
            
            // Get toll plaza and vehicle
            Optional<TollPlaza> plazaOpt = tollPlazaRepository.findById(tollPlazaId);
            Optional<Vehicle> vehicleOpt = vehicleRepository.findById(vehicleId);
            
            if (plazaOpt.isEmpty() || vehicleOpt.isEmpty()) {
                response.put("success", false);
                response.put("message", "Invalid toll plaza or vehicle ID");
                return ResponseEntity.badRequest().body(response);
            }
            
            TollPlaza plaza = plazaOpt.get();
            Vehicle vehicle = vehicleOpt.get();
            
            // Create local transaction
            Transaction tx = new Transaction();
            tx.setAmount(amount);
            tx.setTransactionType(Transaction.TransactionType.TOLL_PAYMENT);
            tx.setPaymentStatus(Transaction.PaymentStatus.PENDING);
            tx.setUser(user);
            tx.setTollPlaza(plaza);
            tx.setVehicle(vehicle);
            tx.setPaymentGateway("STRIPE");
            tx.setPaymentMethod("CARD");
            
            // Create Stripe PaymentIntent
            long amountCents = amount.multiply(new BigDecimal(100)).longValue();
            String description = "Toll payment for " + plaza.getName() + " - " + vehicle.getLicensePlate();
            
            com.stripe.model.PaymentIntent paymentIntent = stripePaymentService.createPaymentIntent(
                amountCents, stripeConfig.getCurrency(), description, null);
            
            tx.setPaymentGatewayTransactionId(paymentIntent.getId());
            tx.setGatewayOrderId(paymentIntent.getId());
            tx = transactionRepository.save(tx);
            
            response.put("success", true);
            response.put("client_secret", paymentIntent.getClientSecret());
            response.put("stripe_publishable_key", stripeConfig.getPublicKey());
            response.put("transactionId", tx.getId());
            response.put("amount", amount);
            response.put("currency", stripeConfig.getCurrency());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Payment initiation failed: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    @PostMapping("/stripe/verify")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> verifyStripePayment(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            String paymentIntentId = (String) request.get("paymentIntentId");
            Long transactionId = request.get("transactionId") != null ? ((Number) request.get("transactionId")).longValue() : null;
            
            if (paymentIntentId == null) {
                response.put("success", false);
                response.put("message", "Payment Intent ID required");
                return ResponseEntity.badRequest().body(response);
            }
            
            User user = currentUser();
            if (user == null) {
                response.put("success", false);
                response.put("message", "User not authenticated");
                return ResponseEntity.status(401).body(response);
            }
            
            // Verify with Stripe
            com.stripe.model.PaymentIntent paymentIntent = stripePaymentService.retrievePaymentIntent(paymentIntentId);
            boolean isSucceeded = "succeeded".equals(paymentIntent.getStatus());
            
            // Find and update local transaction
            Optional<Transaction> txOpt = transactionId != null 
                ? transactionRepository.findById(transactionId)
                : transactionRepository.findByPaymentGatewayTransactionId(paymentIntentId);
                
            if (txOpt.isPresent()) {
                Transaction tx = txOpt.get();
                
                // Verify user owns this transaction
                if (!user.getId().equals(tx.getUser().getId())) {
                    response.put("success", false);
                    response.put("message", "Unauthorized access to transaction");
                    return ResponseEntity.status(403).body(response);
                }
                
                Transaction.PaymentStatus oldStatus = tx.getPaymentStatus();
                
                if (isSucceeded) {
                    tx.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
                    tx.setGatewayPaymentId(paymentIntent.getId());
                    // Update user wallet balance if this was a wallet top-up
                    if ("WALLET_TOPUP".equals(tx.getTransactionType().toString())) {
                        user.setWalletBalance(user.getWalletBalance().add(tx.getAmount()));
                        userRepository.save(user);
                    }
                } else {
                    tx.setPaymentStatus(Transaction.PaymentStatus.FAILED);
                    tx.setFailureReason(paymentIntent.getLastPaymentError() != null 
                        ? paymentIntent.getLastPaymentError().getMessage() 
                        : "Payment failed");
                }
                
                tx = transactionRepository.save(tx);
                
                // Broadcast real-time transaction status change
                if (realTimeTransactionService != null && oldStatus != tx.getPaymentStatus()) {
                    realTimeTransactionService.broadcastTransactionStatusChanged(tx, oldStatus, tx.getPaymentStatus());
                }
                
                response.put("success", true);
                response.put("verified", isSucceeded);
                response.put("paymentStatus", paymentIntent.getStatus());
                response.put("transactionId", tx.getId());
                response.put("message", isSucceeded ? "Payment completed successfully" : "Payment failed");
                
            } else {
                response.put("success", false);
                response.put("message", "Transaction not found");
                return ResponseEntity.notFound().build();
            }
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Payment verification failed: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    // -------------------------
    // Payment Methods API
    // -------------------------
    
    @GetMapping("/methods")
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

    // -------------------------
    // Admin Refund
    // -------------------------
    @PostMapping("/refund")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> refund(@RequestBody Map<String, Object> body) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            Long txId = body.get("transactionId") != null ? ((Number) body.get("transactionId")).longValue() : null;
            BigDecimal amount = body.get("amount") != null ? new BigDecimal(body.get("amount").toString()) : null;
            String reason = body.get("reason") != null ? body.get("reason").toString() : null;
            
            if (txId == null) {
                response.put("success", false);
                response.put("message", "transactionId required");
                return ResponseEntity.badRequest().body(response);
            }

            Optional<Transaction> txOpt = transactionRepository.findById(txId);
            if (txOpt.isEmpty()) {
                response.put("success", false);
                response.put("message", "Transaction not found");
                return ResponseEntity.notFound().build();
            }
            
            Transaction tx = txOpt.get();
            if (tx.getGatewayOrderId() == null || tx.getPaymentGateway() == null) {
                response.put("success", false);
                response.put("message", "No payment gateway information found");
                return ResponseEntity.badRequest().body(response);
            }

            // Process refund using Stripe service
            Long amountCents = amount != null ? amount.multiply(new java.math.BigDecimal(100)).longValue() : null;
            com.stripe.model.Refund refund = stripePaymentService.refundPaymentIntent(
                tx.getPaymentGatewayTransactionId(), amountCents);

            if (refund != null) {
                tx.setPaymentStatus(Transaction.PaymentStatus.REFUNDED);
                transactionRepository.save(tx);
                
                response.put("success", true);
                response.put("refundId", refund.getId());
                response.put("status", tx.getPaymentStatus().toString());
                response.put("message", "Refund processed successfully");
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("error", "REFUND_FAILED");
                response.put("message", "Failed to process refund");
                return ResponseEntity.badRequest().body(response);
            }
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "REFUND_ERROR");
            response.put("message", "Failed to process refund: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    // -------------------------
    // Stripe Demo Payment
    // -------------------------
    @PostMapping("/stripe/demo")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> completeDemoPayment(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            Long tollPlazaId = request.get("tollPlazaId") != null ? ((Number) request.get("tollPlazaId")).longValue() : null;
            Long vehicleId = request.get("vehicleId") != null ? ((Number) request.get("vehicleId")).longValue() : null;
            BigDecimal amount = request.get("amount") != null ? new BigDecimal(request.get("amount").toString()) : null;
            
            if (tollPlazaId == null || vehicleId == null || amount == null) {
                response.put("success", false);
                response.put("message", "Missing required parameters: tollPlazaId, vehicleId, amount");
                return ResponseEntity.badRequest().body(response);
            }
            
            User user = currentUser();
            if (user == null) {
                response.put("success", false);
                response.put("message", "User not authenticated");
                return ResponseEntity.status(401).body(response);
            }
            
            // Get toll plaza and vehicle
            Optional<TollPlaza> plazaOpt = tollPlazaRepository.findById(tollPlazaId);
            Optional<Vehicle> vehicleOpt = vehicleRepository.findById(vehicleId);
            
            if (plazaOpt.isEmpty() || vehicleOpt.isEmpty()) {
                response.put("success", false);
                response.put("message", "Invalid toll plaza or vehicle ID");
                return ResponseEntity.badRequest().body(response);
            }
            
            TollPlaza plaza = plazaOpt.get();
            Vehicle vehicle = vehicleOpt.get();
            
            // Create demo transaction
            Transaction tx = new Transaction();
            tx.setAmount(amount);
            tx.setTransactionType(Transaction.TransactionType.TOLL_PAYMENT);
            tx.setPaymentStatus(Transaction.PaymentStatus.COMPLETED); // Demo payment is automatically completed
            tx.setUser(user);
            tx.setTollPlaza(plaza);
            tx.setVehicle(vehicle);
            tx.setPaymentGateway("STRIPE_DEMO");
            tx.setPaymentMethod("STRIPE_DEMO");
            tx.setTransactionTime(java.time.LocalDateTime.now());
            
            // Generate a demo transaction ID
            String demoTxId = "demo_stripe_" + System.currentTimeMillis();
            tx.setPaymentGatewayTransactionId(demoTxId);
            tx.setGatewayOrderId(demoTxId);
            tx.setGatewayPaymentId(demoTxId);
            
            // Set demo-specific metadata
            tx.setTransactionReference("STRIPE_DEMO_" + tx.getId());
            
            tx = transactionRepository.save(tx);
            
            // Broadcast real-time transaction creation
            if (realTimeTransactionService != null) {
                realTimeTransactionService.broadcastTransactionCreated(tx);
            }
            
            // Send email notification if email service is available
            if (emailService != null) {
                try {
                    emailService.sendPaymentSuccessEmail(
                        user.getEmail(), 
                        user.getFullName(), 
                        tx.getId().toString(),
                        tx.getTransactionTime().toString(),
                        tx.getAmount().doubleValue(),
                        plaza.getName(),
                        plaza.getLocation(),
                        plaza.getState(),
                        vehicle.getLicensePlate()
                    );
                } catch (Exception e) {
                    // Email failure shouldn't fail the transaction
                    System.err.println("Failed to send demo payment email: " + e.getMessage());
                }
            }
            
            response.put("success", true);
            response.put("transactionId", tx.getId());
            response.put("amount", amount);
            response.put("paymentStatus", "COMPLETED");
            response.put("paymentMethod", "STRIPE_DEMO");
            response.put("tollPlaza", plaza.getName());
            response.put("vehicle", vehicle.getLicensePlate());
            response.put("message", "Demo payment completed successfully");
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Demo payment failed: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
}
