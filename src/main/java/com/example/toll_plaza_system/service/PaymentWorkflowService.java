package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.entity.*;
import com.example.toll_plaza_system.repository.*;
import com.example.toll_plaza_system.dto.PaymentRequest;
import com.example.toll_plaza_system.dto.PaymentResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.UUID;

/**
 * Complete payment workflow service that handles all payment operations
 * and updates all related tables (users, transactions, toll_plazas)
 */
@Service
@Transactional
public class PaymentWorkflowService {

    private static final Logger logger = LoggerFactory.getLogger(PaymentWorkflowService.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private TollPlazaRepository tollPlazaRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private TollRateRepository tollRateRepository;

    @Autowired
    private RealTimeTransactionService realTimeTransactionService;
    
    @Autowired
    private EmailService emailService;

    /**
     * Process complete payment workflow
     */
    public PaymentResponse processPayment(PaymentRequest paymentRequest) {
        logger.info("Starting payment workflow for user ID: {}", paymentRequest.getUserId());
        
        try {
            // Step 1: Validate and fetch entities
            ValidationResult validation = validatePaymentRequest(paymentRequest);
            if (!validation.isValid()) {
                return createFailureResponse(validation.getErrorMessage(), null);
            }

            User user = validation.getUser();
            TollPlaza tollPlaza = validation.getTollPlaza();
            Vehicle vehicle = validation.getVehicle();

            // Step 2: Calculate toll amount
            BigDecimal tollAmount = calculateTollAmount(tollPlaza, vehicle);
            logger.info("Calculated toll amount: {} for vehicle type: {}", tollAmount, vehicle.getVehicleType());

            // Step 3: Check wallet balance
            if (user.getWalletBalance().compareTo(tollAmount) < 0) {
                String errorMsg = "Insufficient wallet balance. Required: " + tollAmount + ", Available: " + user.getWalletBalance();
                logger.warn("Payment failed for user {}: {}", user.getId(), errorMsg);
                
                // Create failed transaction record
                Transaction failedTransaction = createTransaction(user, tollPlaza, vehicle, tollAmount, 
                    Transaction.PaymentStatus.FAILED, paymentRequest.getPaymentMethod());
                failedTransaction.setFailureReason("Insufficient wallet balance");
                transactionRepository.save(failedTransaction);

                // Broadcast failure event
                realTimeTransactionService.broadcastTransactionCreated(failedTransaction);
                realTimeTransactionService.sendAdminAlert(
                    "Payment failed due to insufficient balance - User: " + user.getUsername() + ", Amount: " + tollAmount,
                    "PAYMENT_FAILED", 
                    "WARNING"
                );
                
                // Send payment failure email
                try {
                    String formattedDate = failedTransaction.getTransactionTime().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy hh:mm a"));
                    emailService.sendPaymentFailureEmail(
                        user.getEmail(),
                        user.getFullName(),
                        failedTransaction.getTransactionReference(),
                        formattedDate,
                        failedTransaction.getAmount().doubleValue(),
                        tollPlaza.getName(),
                        tollPlaza.getLocation(),
                        tollPlaza.getState(),
                        vehicle.getLicensePlate(),
                        "Insufficient wallet balance",
                        "No refund required - Amount not debited"
                    );
                    logger.info("Payment failure email sent to user: {}", user.getEmail());
                } catch (Exception e) {
                    logger.warn("Failed to send payment failure email to {}: {}", user.getEmail(), e.getMessage());
                }

                return createFailureResponse(errorMsg, failedTransaction);
            }

            // Step 4: Create pending transaction
            Transaction transaction = createTransaction(user, tollPlaza, vehicle, tollAmount, 
                Transaction.PaymentStatus.PENDING, paymentRequest.getPaymentMethod());
            transaction = transactionRepository.save(transaction);
            logger.info("Created pending transaction with ID: {}", transaction.getId());

            // Broadcast pending transaction
            realTimeTransactionService.broadcastTransactionCreated(transaction);

            // Step 5: Process payment (deduct from wallet)
            user.setWalletBalance(user.getWalletBalance().subtract(tollAmount));
            user = userRepository.save(user);
            logger.info("Deducted {} from user {} wallet. New balance: {}", tollAmount, user.getId(), user.getWalletBalance());

            // Step 6: Update transaction to completed
            transaction.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
            transaction.setNetAmount(tollAmount);
            transaction.setPaymentGatewayTransactionId("WALLET-" + UUID.randomUUID().toString());
            transaction = transactionRepository.save(transaction);
            logger.info("Transaction {} marked as completed", transaction.getId());

            // Step 7: Update toll plaza revenue statistics
            updateTollPlazaRevenue(tollPlaza, tollAmount);

            // Step 8: Broadcast success events
            realTimeTransactionService.broadcastTransactionStatusChanged(
                transaction, Transaction.PaymentStatus.PENDING, Transaction.PaymentStatus.COMPLETED
            );
            
            realTimeTransactionService.sendUserNotification(
                user.getId(),
                "Payment successful! Amount: ₹" + tollAmount + " deducted from wallet",
                "PAYMENT_SUCCESS"
            );

            realTimeTransactionService.sendAdminAlert(
                "Payment completed - User: " + user.getUsername() + ", Amount: ₹" + tollAmount + ", Plaza: " + tollPlaza.getName(),
                "PAYMENT_SUCCESS",
                "INFO"
            );
            
            // Step 9: Send payment success email
            try {
                String formattedDate = transaction.getTransactionTime().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy hh:mm a"));
                emailService.sendPaymentSuccessEmail(
                    user.getEmail(),
                    user.getFullName(),
                    transaction.getTransactionReference(),
                    formattedDate,
                    transaction.getAmount().doubleValue(),
                    tollPlaza.getName(),
                    tollPlaza.getLocation(),
                    tollPlaza.getState(),
                    vehicle.getLicensePlate()
                );
                logger.info("Payment success email sent to user: {}", user.getEmail());
            } catch (Exception e) {
                logger.warn("Failed to send payment success email to {}: {}", user.getEmail(), e.getMessage());
            }

            logger.info("Payment workflow completed successfully for transaction {}", transaction.getId());
            return createSuccessResponse(transaction, user);

        } catch (Exception e) {
            logger.error("Payment workflow failed", e);
            
            // Try to send failure email if we have user info
            try {
                if (paymentRequest.getUserId() != null) {
                    Optional<User> userOpt = userRepository.findById(paymentRequest.getUserId());
                    if (userOpt.isPresent()) {
                        User user = userOpt.get();
                        Optional<TollPlaza> tollPlazaOpt = tollPlazaRepository.findById(paymentRequest.getTollPlazaId());
                        Optional<Vehicle> vehicleOpt = vehicleRepository.findById(paymentRequest.getVehicleId());
                        
                        if (tollPlazaOpt.isPresent() && vehicleOpt.isPresent()) {
                            TollPlaza tollPlaza = tollPlazaOpt.get();
                            Vehicle vehicle = vehicleOpt.get();
                            BigDecimal amount = calculateTollAmount(tollPlaza, vehicle);
                            
                            String currentDate = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy hh:mm a"));
                            emailService.sendPaymentFailureEmail(
                                user.getEmail(),
                                user.getFullName(),
                                "TXN-ERROR-" + System.currentTimeMillis(),
                                currentDate,
                                amount.doubleValue(),
                                tollPlaza.getName(),
                                tollPlaza.getLocation(),
                                tollPlaza.getState(),
                                vehicle.getLicensePlate(),
                                "System error during payment processing",
                                "No refund required - Amount not debited"
                            );
                            logger.info("Payment failure email sent for system error to user: {}", user.getEmail());
                        }
                    }
                }
            } catch (Exception emailException) {
                logger.warn("Failed to send failure email for system error: {}", emailException.getMessage());
            }
            
            return createFailureResponse("Payment processing failed: " + e.getMessage(), null);
        }
    }

    /**
     * Process refund workflow
     */
    public PaymentResponse processRefund(Long transactionId, String refundReason) {
        logger.info("Starting refund workflow for transaction ID: {}", transactionId);

        try {
            // Step 1: Validate transaction
            Optional<Transaction> transactionOpt = transactionRepository.findById(transactionId);
            if (transactionOpt.isEmpty()) {
                return createFailureResponse("Transaction not found", null);
            }

            Transaction transaction = transactionOpt.get();
            if (transaction.getPaymentStatus() != Transaction.PaymentStatus.COMPLETED) {
                return createFailureResponse("Only completed transactions can be refunded", transaction);
            }

            User user = transaction.getUser();
            BigDecimal refundAmount = transaction.getAmount();

            // Step 2: Process refund (add to wallet)
            user.setWalletBalance(user.getWalletBalance().add(refundAmount));
            user = userRepository.save(user);
            logger.info("Added {} refund to user {} wallet. New balance: {}", refundAmount, user.getId(), user.getWalletBalance());

            // Step 3: Update transaction status
            Transaction.PaymentStatus oldStatus = transaction.getPaymentStatus();
            transaction.setPaymentStatus(Transaction.PaymentStatus.REFUNDED);
            transaction.setRefundAmount(refundAmount);
            transaction.setRefundReason(refundReason);
            transaction.setRefundProcessedAt(LocalDateTime.now());
            transaction.setRefundId("REF-" + UUID.randomUUID().toString().substring(0, 8));
            transaction = transactionRepository.save(transaction);

            // Step 4: Update toll plaza revenue (subtract refund)
            TollPlaza tollPlaza = transaction.getTollPlaza();
            if (tollPlaza != null) {
                updateTollPlazaRevenue(tollPlaza, refundAmount.negate());
            }

            // Step 5: Broadcast refund events
            realTimeTransactionService.broadcastTransactionStatusChanged(
                transaction, oldStatus, Transaction.PaymentStatus.REFUNDED
            );

            realTimeTransactionService.sendUserNotification(
                user.getId(),
                "Refund processed! Amount: ₹" + refundAmount + " added to wallet",
                "REFUND_SUCCESS"
            );

            realTimeTransactionService.sendAdminAlert(
                "Refund processed - User: " + user.getUsername() + ", Amount: ₹" + refundAmount + ", Reason: " + refundReason,
                "REFUND_PROCESSED",
                "INFO"
            );
            
            // Step 6: Send refund notification email
            try {
                String refundDate = transaction.getRefundProcessedAt().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy hh:mm a"));
                String originalDate = transaction.getTransactionTime().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy hh:mm a"));
                String expectedCreditDate = transaction.getRefundProcessedAt().plusDays(5).format(DateTimeFormatter.ofPattern("MMMM dd, yyyy"));
                
                emailService.sendRefundNotificationEmail(
                    user.getEmail(),
                    user.getFullName(),
                    transaction.getRefundId(),
                    refundDate,
                    refundAmount.doubleValue(),
                    "Original Payment Method",
                    refundReason != null ? refundReason : "Payment refund",
                    transaction.getTransactionReference(),
                    originalDate,
                    transaction.getAmount().doubleValue(),
                    tollPlaza != null ? tollPlaza.getName() : "N/A",
                    expectedCreditDate
                );
                logger.info("Refund notification email sent to user: {}", user.getEmail());
            } catch (Exception e) {
                logger.warn("Failed to send refund notification email to {}: {}", user.getEmail(), e.getMessage());
            }

            logger.info("Refund workflow completed successfully for transaction {}", transaction.getId());
            return createSuccessResponse(transaction, user);

        } catch (Exception e) {
            logger.error("Refund workflow failed for transaction {}", transactionId, e);
            return createFailureResponse("Refund processing failed: " + e.getMessage(), null);
        }
    }

    /**
     * Add money to user wallet
     */
    public PaymentResponse addMoneyToWallet(Long userId, BigDecimal amount, String paymentMethod, String gatewayTransactionId) {
        logger.info("Adding {} to wallet for user ID: {}", amount, userId);

        try {
            // Step 1: Validate user
            Optional<User> userOpt = userRepository.findById(userId);
            if (userOpt.isEmpty()) {
                return createFailureResponse("User not found", null);
            }

            User user = userOpt.get();
            BigDecimal oldBalance = user.getWalletBalance();

            // Step 2: Create wallet recharge transaction
            Transaction transaction = new Transaction();
            transaction.setUser(user);
            transaction.setAmount(amount);
            transaction.setTransactionType(Transaction.TransactionType.TOLL_PAYMENT); // Wallet recharge
            transaction.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
            transaction.setPaymentMethod(paymentMethod);
            transaction.setPaymentGateway("GATEWAY");
            transaction.setPaymentGatewayTransactionId(gatewayTransactionId);
            transaction.setTransactionReference("WR-" + UUID.randomUUID().toString().substring(0, 8));
            transaction.setTransactionTime(LocalDateTime.now());
            transaction.setNetAmount(amount);
            transaction.setPaymentCurrency("INR");
            transaction = transactionRepository.save(transaction);

            // Step 3: Update user wallet
            user.setWalletBalance(user.getWalletBalance().add(amount));
            user = userRepository.save(user);
            logger.info("Added {} to user {} wallet. Old balance: {}, New balance: {}", 
                amount, user.getId(), oldBalance, user.getWalletBalance());

            // Step 4: Broadcast events
            realTimeTransactionService.broadcastTransactionCreated(transaction);
            
            realTimeTransactionService.sendUserNotification(
                user.getId(),
                "Wallet recharged successfully! Amount: ₹" + amount + " added. New balance: ₹" + user.getWalletBalance(),
                "WALLET_RECHARGE"
            );

            realTimeTransactionService.sendAdminAlert(
                "Wallet recharged - User: " + user.getUsername() + ", Amount: ₹" + amount + ", Method: " + paymentMethod,
                "WALLET_RECHARGE",
                "INFO"
            );

            logger.info("Wallet recharge completed successfully for user {}", userId);
            return createSuccessResponse(transaction, user);

        } catch (Exception e) {
            logger.error("Wallet recharge failed for user {}", userId, e);
            return createFailureResponse("Wallet recharge failed: " + e.getMessage(), null);
        }
    }

    /**
     * Get user wallet balance
     */
    public BigDecimal getUserWalletBalance(Long userId) {
        return userRepository.findById(userId)
            .map(User::getWalletBalance)
            .orElse(BigDecimal.ZERO);
    }

    /**
     * Get toll plaza revenue statistics
     */
    public BigDecimal getTollPlazaRevenue(Long tollPlazaId) {
        return transactionRepository.findByTollPlazaIdAndPaymentStatus(tollPlazaId, Transaction.PaymentStatus.COMPLETED)
            .stream()
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // Private helper methods

    private ValidationResult validatePaymentRequest(PaymentRequest request) {
        ValidationResult result = new ValidationResult();

        // Validate user
        Optional<User> userOpt = userRepository.findById(request.getUserId());
        if (userOpt.isEmpty()) {
            result.setValid(false);
            result.setErrorMessage("User not found with ID: " + request.getUserId());
            return result;
        }
        result.setUser(userOpt.get());

        // Validate toll plaza
        Optional<TollPlaza> tollPlazaOpt = tollPlazaRepository.findById(request.getTollPlazaId());
        if (tollPlazaOpt.isEmpty()) {
            result.setValid(false);
            result.setErrorMessage("Toll plaza not found with ID: " + request.getTollPlazaId());
            return result;
        }
        result.setTollPlaza(tollPlazaOpt.get());

        // Validate vehicle
        Optional<Vehicle> vehicleOpt = vehicleRepository.findById(request.getVehicleId());
        if (vehicleOpt.isEmpty()) {
            result.setValid(false);
            result.setErrorMessage("Vehicle not found with ID: " + request.getVehicleId());
            return result;
        }
        result.setVehicle(vehicleOpt.get());

        // Validate vehicle ownership
        if (!vehicleOpt.get().getUser().getId().equals(request.getUserId())) {
            result.setValid(false);
            result.setErrorMessage("Vehicle does not belong to the user");
            return result;
        }

        result.setValid(true);
        return result;
    }

    private BigDecimal calculateTollAmount(TollPlaza tollPlaza, Vehicle vehicle) {
        // First try to get specific rate for vehicle type
        Optional<TollRate> specificRate = tollRateRepository.findByTollPlazaAndVehicleTypeAndIsActive(
            tollPlaza, vehicle.getVehicleType().name(), true);

        if (specificRate.isPresent()) {
            return specificRate.get().getRate();
        }

        // Fall back to plaza default rate
        return tollPlaza.getRate() != null ? tollPlaza.getRate() : BigDecimal.valueOf(50.00);
    }

    private Transaction createTransaction(User user, TollPlaza tollPlaza, Vehicle vehicle, 
                                       BigDecimal amount, Transaction.PaymentStatus status, String paymentMethod) {
        Transaction transaction = new Transaction();
        transaction.setUser(user);
        transaction.setTollPlaza(tollPlaza);
        transaction.setVehicle(vehicle);
        transaction.setAmount(amount);
        transaction.setTransactionType(Transaction.TransactionType.TOLL_PAYMENT);
        transaction.setPaymentStatus(status);
        transaction.setPaymentMethod(paymentMethod);
        transaction.setPaymentGateway("WALLET");
        transaction.setTransactionReference("TXN-" + UUID.randomUUID().toString().substring(0, 8));
        transaction.setTransactionTime(LocalDateTime.now());
        transaction.setPaymentCurrency("INR");
        return transaction;
    }

    private void updateTollPlazaRevenue(TollPlaza tollPlaza, BigDecimal amount) {
        // This could be extended to maintain separate revenue tracking
        // For now, we'll just log the revenue update
        logger.info("Toll plaza {} revenue updated by {}", tollPlaza.getName(), amount);
        
        // If you want to track revenue in toll_plazas table, add a revenue field and update it here
        // tollPlaza.setTotalRevenue(tollPlaza.getTotalRevenue().add(amount));
        // tollPlazaRepository.save(tollPlaza);
    }

    private PaymentResponse createSuccessResponse(Transaction transaction, User user) {
        PaymentResponse response = new PaymentResponse();
        response.setSuccess(true);
        response.setMessage("Payment processed successfully");
        response.setTransactionId(transaction.getId());
        response.setTransactionReference(transaction.getTransactionReference());
        response.setAmount(transaction.getAmount());
        response.setWalletBalance(user.getWalletBalance());
        response.setTransactionTime(transaction.getTransactionTime());
        response.setPaymentStatus(transaction.getPaymentStatus());
        return response;
    }

    private PaymentResponse createFailureResponse(String errorMessage, Transaction transaction) {
        PaymentResponse response = new PaymentResponse();
        response.setSuccess(false);
        response.setMessage(errorMessage);
        if (transaction != null) {
            response.setTransactionId(transaction.getId());
            response.setTransactionReference(transaction.getTransactionReference());
        }
        return response;
    }

    // Inner class for validation result
    private static class ValidationResult {
        private boolean valid;
        private String errorMessage;
        private User user;
        private TollPlaza tollPlaza;
        private Vehicle vehicle;

        // Getters and setters
        public boolean isValid() { return valid; }
        public void setValid(boolean valid) { this.valid = valid; }
        public String getErrorMessage() { return errorMessage; }
        public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
        public User getUser() { return user; }
        public void setUser(User user) { this.user = user; }
        public TollPlaza getTollPlaza() { return tollPlaza; }
        public void setTollPlaza(TollPlaza tollPlaza) { this.tollPlaza = tollPlaza; }
        public Vehicle getVehicle() { return vehicle; }
        public void setVehicle(Vehicle vehicle) { this.vehicle = vehicle; }
    }
}
