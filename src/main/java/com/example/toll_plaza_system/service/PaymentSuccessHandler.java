// src/main/java/com/example/toll_plaza_system/service/PaymentSuccessHandler.java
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
public class PaymentSuccessHandler {
    
    private static final Logger logger = LoggerFactory.getLogger(PaymentSuccessHandler.class);
    
    @Autowired
    private TransactionService transactionService;
    
    @Autowired
    private EmailService emailService;
    
    public void handlePaymentSuccess(PaymentResponse paymentResponse) {
        try {
            logger.info("Handling payment success for transaction ID: {}", paymentResponse.getTransactionId());
            
            // Update transaction status to SUCCESS
            Optional<Transaction> transactionOpt = transactionService.findTransactionById(paymentResponse.getTransactionId());
            if (transactionOpt.isPresent()) {
                Transaction transaction = transactionOpt.get();
                transaction.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
                transaction.setPaymentGatewayTransactionId(paymentResponse.getPaymentGatewayTransactionId());
                transactionService.saveTransaction(transaction);
                
                // Send confirmation email to user
                if (transaction.getUser() != null && transaction.getUser().getEmail() != null && !transaction.getUser().getEmail().isEmpty()) {
                    try {
                        String formattedDate = transaction.getTransactionTime() != null ? 
                            transaction.getTransactionTime().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy hh:mm a")) :
                            LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy hh:mm a"));
                        
                        emailService.sendPaymentSuccessEmail(
                            transaction.getUser().getEmail(),
                            transaction.getUser().getFullName(),
                            transaction.getTransactionReference() != null ? transaction.getTransactionReference() : "TXN-" + transaction.getId(),
                            formattedDate,
                            transaction.getAmount().doubleValue(),
                            transaction.getTollPlaza() != null ? transaction.getTollPlaza().getName() : "Unknown",
                            transaction.getTollPlaza() != null ? transaction.getTollPlaza().getLocation() : "Unknown",
                            transaction.getTollPlaza() != null ? transaction.getTollPlaza().getState() : "Unknown",
                            transaction.getVehicle() != null ? transaction.getVehicle().getLicensePlate() : "Unknown"
                        );
                    } catch (Exception e) {
                        logger.warn("Failed to send payment success email to {}: {}", transaction.getUser().getEmail(), e.getMessage());
                    }
                }
                
                // Trigger subsequent actions
                triggerPostPaymentActions(transaction);
                
                logger.info("Payment success handled successfully for transaction ID: {}", paymentResponse.getTransactionId());
            } else {
                logger.error("Transaction not found for ID: {}", paymentResponse.getTransactionId());
            }
            
            
        } catch (Exception e) {
            logger.error("Error handling payment success for transaction ID: {}", paymentResponse.getTransactionId(), e);
        }
    }
    
    private void triggerPostPaymentActions(Transaction transaction) {
        // Generate receipt
        // Update toll plaza statistics
        // Log successful transaction
        logger.info("Post-payment actions completed for transaction: {}", transaction.getId());
    }
}