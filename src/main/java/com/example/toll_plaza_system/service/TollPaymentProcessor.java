package com.example.toll_plaza_system.service;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.toll_plaza_system.dto.PaymentResponse;
import com.example.toll_plaza_system.entity.TollRate;
import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.entity.Vehicle;

@Service
@Transactional
public class TollPaymentProcessor {
    
    private static final Logger logger = LoggerFactory.getLogger(TollPaymentProcessor.class);
    
    @Autowired
    private TollRateService tollRateService;

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private UserService userService;
    
    @Autowired
    private EmailService emailService;

    public PaymentResponse processPayment(Long vehicleId, Long tollPlazaId, String paymentMethod, Long userId) {
        try {
            if (vehicleId == null || tollPlazaId == null) {
                return createFailureResponse("Invalid input parameters", null);
            }

            Optional<Vehicle> vehicleOpt = vehicleService.getVehicleEntityById(vehicleId);
            if (!vehicleOpt.isPresent()) {
                return createFailureResponse("Vehicle not found", null);
            }
            Vehicle vehicle = vehicleOpt.get();

            Optional<TollRate> tollRateOpt = tollRateService.getTollRateByPlazaAndVehicleType(
                tollPlazaId, vehicle.getVehicleType().name()
            );
            
            if (!tollRateOpt.isPresent()) {
                return createFailureResponse("Toll rate not found for this vehicle type", null);
            }
            TollRate tollRate = tollRateOpt.get();

            BigDecimal tollAmount = tollRate.getRate();
            if (tollAmount.compareTo(BigDecimal.ZERO) <= 0) {
                return createFailureResponse("Invalid toll amount", null);
            }

            User user = null;
            if (userId != null) {
                Optional<User> userOpt = userService.getUserById(userId);
                user = userOpt.orElse(null);
            }

            Transaction transaction = new Transaction(
                tollAmount,
                Transaction.TransactionType.TOLL_PAYMENT,
                user,
                tollRate.getTollPlaza(),
                vehicle
            );
            transaction.setPaymentMethod(paymentMethod);
            
            String transactionReference = "TXN" + System.currentTimeMillis();
            transaction.setTransactionReference(transactionReference);

            boolean paymentSuccess = processPaymentByMethod(paymentMethod);
            
            if (paymentSuccess) {
                transaction.markAsCompleted(paymentMethod, transactionReference);
                Transaction savedTransaction = transactionService.saveTransaction(transaction);
                
                // Send payment success email notification
                sendPaymentSuccessEmail(savedTransaction);
                
                return createSuccessResponse(savedTransaction);
            } else {
                String failureReason = "Gateway declined";
                transaction.markAsFailed(failureReason);
                Transaction savedTransaction = transactionService.saveTransaction(transaction);
                
                // Send payment failure email notification
                sendPaymentFailureEmail(savedTransaction, failureReason);
                
                return createFailureResponse("Payment processing failed", savedTransaction.getId());
            }

        } catch (Exception e) {
            logger.error("Payment processing failed", e);
            return createFailureResponse("Payment processing failed: " + e.getMessage(), null);
        }
    }

    private boolean processPaymentByMethod(String paymentMethod) {
        return switch (paymentMethod.toUpperCase()) {
            case "CASH" -> true;
            case "CARD", "UPI" -> Math.random() > 0.1;
            default -> true;
        };
    }

    private PaymentResponse createSuccessResponse(Transaction transaction) {
        PaymentResponse response = new PaymentResponse();
        response.setTransactionId(transaction.getId());
        response.setPaymentStatus(Transaction.PaymentStatus.COMPLETED.name());
        response.setMessage("Payment processed successfully");
        response.setAmount(transaction.getAmount());
        return response;
    }

    private PaymentResponse createFailureResponse(String message, Long transactionId) {
        PaymentResponse response = new PaymentResponse();
        response.setTransactionId(transactionId);
        response.setPaymentStatus(Transaction.PaymentStatus.FAILED.name());
        response.setMessage(message);
        return response;
    }

    public PaymentResponse processPayment(Long vehicleId, Long tollPlazaId, String paymentMethod) {
        return processPayment(vehicleId, tollPlazaId, paymentMethod, null);
    }
    
    /**
     * Send payment success email notification to user
     */
    private void sendPaymentSuccessEmail(Transaction transaction) {
        try {
            if (transaction.getUser() != null && transaction.getUser().getEmail() != null) {
                String userEmail = transaction.getUser().getEmail();
                String fullName = transaction.getUser().getFullName();
                String transactionId = transaction.getTransactionReference();
                String transactionDate = transaction.getTransactionTime().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy hh:mm a"));
                Double amount = transaction.getAmount().doubleValue();
                String tollPlazaName = transaction.getTollPlaza() != null ? transaction.getTollPlaza().getName() : "N/A";
                String location = transaction.getTollPlaza() != null ? transaction.getTollPlaza().getLocation() : "N/A";
                String state = transaction.getTollPlaza() != null ? transaction.getTollPlaza().getState() : "N/A";
                String vehicleNumber = transaction.getVehicle() != null ? transaction.getVehicle().getLicensePlate() : "N/A";
                
                emailService.sendPaymentSuccessEmail(
                    userEmail, fullName, transactionId, transactionDate, amount, 
                    tollPlazaName, location, state, vehicleNumber
                );
                
                logger.info("Payment success email sent to user: {}", userEmail);
            } else {
                logger.warn("Cannot send payment success email - user or email is null for transaction: {}", transaction.getId());
            }
        } catch (Exception e) {
            logger.error("Failed to send payment success email for transaction: {}", transaction.getId(), e);
        }
    }
    
    /**
     * Send payment failure email notification to user
     */
    private void sendPaymentFailureEmail(Transaction transaction, String failureReason) {
        try {
            if (transaction.getUser() != null && transaction.getUser().getEmail() != null) {
                String userEmail = transaction.getUser().getEmail();
                String fullName = transaction.getUser().getFullName();
                String transactionId = transaction.getTransactionReference();
                String transactionDate = transaction.getTransactionTime().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy hh:mm a"));
                Double amount = transaction.getAmount().doubleValue();
                String tollPlazaName = transaction.getTollPlaza() != null ? transaction.getTollPlaza().getName() : "N/A";
                String location = transaction.getTollPlaza() != null ? transaction.getTollPlaza().getLocation() : "N/A";
                String state = transaction.getTollPlaza() != null ? transaction.getTollPlaza().getState() : "N/A";
                String vehicleNumber = transaction.getVehicle() != null ? transaction.getVehicle().getLicensePlate() : "N/A";
                String refundStatus = "No refund required";
                
                // Check if refund is needed (for failed transactions that might have been charged)
                if (transaction.getRefundAmount() != null && transaction.getRefundAmount().compareTo(BigDecimal.ZERO) > 0) {
                    refundStatus = "Refund will be processed within 3-5 business days";
                }
                
                emailService.sendPaymentFailureEmail(
                    userEmail, fullName, transactionId, transactionDate, amount, 
                    tollPlazaName, location, state, vehicleNumber, failureReason, refundStatus
                );
                
                logger.info("Payment failure email sent to user: {}", userEmail);
            } else {
                logger.warn("Cannot send payment failure email - user or email is null for transaction: {}", transaction.getId());
            }
        } catch (Exception e) {
            logger.error("Failed to send payment failure email for transaction: {}", transaction.getId(), e);
        }
    }
}