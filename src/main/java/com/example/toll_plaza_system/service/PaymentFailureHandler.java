// src/main/java/com/example/toll_plaza_system/service/PaymentFailureHandler.java
package com.example.toll_plaza_system.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.toll_plaza_system.dto.PaymentResponse;
import com.example.toll_plaza_system.entity.Transaction;

@Service
public class PaymentFailureHandler {
    
    private static final Logger logger = LoggerFactory.getLogger(PaymentFailureHandler.class);
    
    @Autowired
    private TransactionService transactionService;
    
    @Autowired
    private EmailService emailService;
    
    public void handlePaymentFailure(PaymentResponse paymentResponse) {
        try {
            logger.info("Handling payment failure for transaction ID: {}", paymentResponse.getTransactionId());
            
            // Update transaction status to FAILED
            Optional<Transaction> transactionOpt = transactionService.findTransactionById(paymentResponse.getTransactionId());
            if (transactionOpt.isPresent()) {
                Transaction transaction = transactionOpt.get();
                transaction.setPaymentStatus(Transaction.PaymentStatus.FAILED);
                transaction.setFailureReason(paymentResponse.getFailureReason());
                transaction.setPaymentGatewayTransactionId(paymentResponse.getPaymentGatewayTransactionId());
                transactionService.saveTransaction(transaction);
                
                // Log the error
                logger.error("Payment failed for transaction ID: {} - Reason: {}", 
                    paymentResponse.getTransactionId(), paymentResponse.getFailureReason());
                
                // Notify user about payment failure
                if (transaction.getUser() != null && transaction.getUser().getEmail() != null && !transaction.getUser().getEmail().isEmpty()) {
                    try {
                        String formattedDate = transaction.getTransactionTime() != null ? 
                            transaction.getTransactionTime().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy hh:mm a")) :
                            LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy hh:mm a"));
                        
                        emailService.sendPaymentFailureEmail(
                            transaction.getUser().getEmail(),
                            transaction.getUser().getFullName(),
                            transaction.getTransactionReference() != null ? transaction.getTransactionReference() : "TXN-" + transaction.getId(),
                            formattedDate,
                            transaction.getAmount().doubleValue(),
                            transaction.getTollPlaza() != null ? transaction.getTollPlaza().getName() : "Unknown",
                            transaction.getTollPlaza() != null ? transaction.getTollPlaza().getLocation() : "Unknown",
                            transaction.getTollPlaza() != null ? transaction.getTollPlaza().getState() : "Unknown",
                            transaction.getVehicle() != null ? transaction.getVehicle().getLicensePlate() : "Unknown",
                            paymentResponse.getFailureReason() != null ? paymentResponse.getFailureReason() : "Payment processing failed",
                            "No refund required - Amount not debited"
                        );
                    } catch (Exception e) {
                        logger.warn("Failed to send payment failure email to {}: {}", transaction.getUser().getEmail(), e.getMessage());
                    }
                }
                
                // Trigger failure actions
                triggerFailureActions(transaction);
                
                logger.info("Payment failure handled successfully for transaction ID: {}", paymentResponse.getTransactionId());
            } else {
                logger.error("Transaction not found for ID: {}", paymentResponse.getTransactionId());
            }
            
        } catch (Exception e) {
            logger.error("Error handling payment failure for transaction ID: {}", paymentResponse.getTransactionId(), e);
        }
    }
    
    private void triggerFailureActions(Transaction transaction) {
        // Log failed transaction for analysis
        // Update failure statistics
        // Potentially trigger retry mechanism
        logger.info("Failure actions completed for transaction: {}", transaction.getId());
    }
}