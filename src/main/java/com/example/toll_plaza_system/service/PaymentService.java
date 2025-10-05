package com.example.toll_plaza_system.service;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.toll_plaza_system.dto.PaymentRequest;
import com.example.toll_plaza_system.dto.PaymentResponse;
import com.example.toll_plaza_system.entity.TollRate;
import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.entity.Vehicle;
import com.example.toll_plaza_system.repository.TollRateRepository;
import com.example.toll_plaza_system.repository.TransactionRepository;
import com.example.toll_plaza_system.repository.VehicleRepository;

@Service
public class PaymentService {
    
    private static final Logger logger = LoggerFactory.getLogger(PaymentService.class);

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private TollRateRepository tollRateRepository;
    
    @Autowired
    private EmailService emailService;

    public PaymentResponse initiatePayment(PaymentRequest request) {
        validate(request);

        Vehicle vehicle = vehicleRepository.findById(request.getVehicleId())
                .orElseThrow(() -> new IllegalArgumentException("Vehicle not found"));

        Optional<TollRate> tollRateOpt = tollRateRepository
                .findByTollPlazaIdAndVehicleType(request.getTollPlazaId(), request.getVehicleType());

        TollRate tollRate = tollRateOpt
                .orElseThrow(() -> new IllegalArgumentException("Toll rate not found for vehicle type"));

        BigDecimal amount = tollRate.getRate();

        User user = vehicle.getUser();
        
        Transaction tx = new Transaction(
                amount,
                Transaction.TransactionType.TOLL_PAYMENT,
                user,
                tollRate.getTollPlaza(),
                vehicle
        );
        tx.setPaymentMethod(request.getPaymentMethod());
        tx.setTransactionReference("TXN_" + System.currentTimeMillis());

        tx = transactionRepository.save(tx);

        tx.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
        tx.setPaymentGatewayTransactionId("SIMULATED-GW-REF-" + tx.getId());
        tx = transactionRepository.save(tx);
        
        // Send payment success email notification
        sendPaymentSuccessEmail(tx);

        PaymentResponse resp = new PaymentResponse();
        resp.setTransactionId(tx.getId());
        resp.setPaymentStatus(Transaction.PaymentStatus.COMPLETED.name());
        resp.setAmount(tx.getAmount());
        resp.setMessage("Payment successful");
        return resp;
    }

    public PaymentResponse getPaymentStatus(Long transactionId) {
        Optional<Transaction> tx = transactionRepository.findById(transactionId);
        if (tx.isPresent()) {
            PaymentResponse resp = new PaymentResponse();
            resp.setTransactionId(tx.get().getId());
            resp.setPaymentStatus(tx.get().getPaymentStatus().name());
            resp.setAmount(tx.get().getAmount());
            return resp;
        }
        return null;
    }

    public PaymentResponse getPaymentByReference(String referenceNumber) {
        Optional<Transaction> tx = transactionRepository.findByTransactionReference(referenceNumber);
        if (tx.isPresent()) {
            PaymentResponse resp = new PaymentResponse();
            resp.setTransactionId(tx.get().getId());
            resp.setPaymentStatus(tx.get().getPaymentStatus().name());
            resp.setAmount(tx.get().getAmount());
            
            return resp;
        }
        return null;
    }

    public List<PaymentResponse> getVehiclePaymentHistory(Long vehicleId, int limit) {
        List<Transaction> transactions = vehicleRepository.findById(vehicleId)
                .map(v -> transactionRepository.findByVehicle(v))
                .orElseGet(List::of)
                .stream()
                .sorted((a, b) -> b.getTransactionTime().compareTo(a.getTransactionTime()))
                .limit(limit)
                .collect(Collectors.toList());
        
        return transactions.stream().map(tx -> {
            PaymentResponse resp = new PaymentResponse();
            resp.setTransactionId(tx.getId());
            resp.setPaymentStatus(tx.getPaymentStatus().name());
            resp.setAmount(tx.getAmount());
            return resp;
        }).collect(Collectors.toList());
    }

    public PaymentResponse cancelPayment(Long transactionId) {
        Optional<Transaction> tx = transactionRepository.findById(transactionId);
        if (tx.isPresent() && tx.get().getPaymentStatus() == Transaction.PaymentStatus.PENDING) {
            tx.get().setPaymentStatus(Transaction.PaymentStatus.CANCELLED);
            transactionRepository.save(tx.get());
            
            PaymentResponse resp = new PaymentResponse();
            resp.setTransactionId(tx.get().getId());
            resp.setPaymentStatus(Transaction.PaymentStatus.CANCELLED.name());
            return resp;
        }
        return new PaymentResponse(Transaction.PaymentStatus.FAILED, "Cannot cancel this transaction");
    }

    public PaymentResponse refundPayment(Long transactionId) {
        Optional<Transaction> tx = transactionRepository.findById(transactionId);
        if (tx.isPresent() && tx.get().getPaymentStatus() == Transaction.PaymentStatus.COMPLETED) {
            Transaction transaction = tx.get();
            
            // Process refund with refund details
            String refundId = "REF" + System.currentTimeMillis();
            BigDecimal refundAmount = transaction.getAmount();
            String refundReason = "User requested refund";
            
            transaction.processRefund(refundId, refundAmount, refundReason);
            transactionRepository.save(transaction);
            
            // Send refund notification email
            sendRefundNotificationEmail(transaction);
            
            PaymentResponse resp = new PaymentResponse();
            resp.setTransactionId(transaction.getId());
            resp.setPaymentStatus(Transaction.PaymentStatus.REFUNDED.name());
            return resp;
        }
        return new PaymentResponse(Transaction.PaymentStatus.FAILED, "Cannot refund this transaction");
    }

    public Object getTollPlazaPaymentSummary(Long tollPlazaId, String fromDate, String toDate) {
        long count = transactionRepository.count();
        return "Total transactions: " + count;
    }

    public PaymentResponse validatePayment(PaymentRequest request) {
        try {
            validate(request);
            return new PaymentResponse(Transaction.PaymentStatus.PENDING, "Payment validation successful");
        } catch (Exception e) {
            return new PaymentResponse(Transaction.PaymentStatus.FAILED, "Validation failed: " + e.getMessage());
        }
    }

    private void validate(PaymentRequest request) {
        if (request.getTollPlazaId() == null || request.getVehicleId() == null
                || request.getVehicleType() == null || request.getVehicleType().isBlank()) {
            throw new IllegalArgumentException("Missing required payment fields");
        }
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
     * Send refund notification email to user
     */
    private void sendRefundNotificationEmail(Transaction transaction) {
        try {
            if (transaction.getUser() != null && transaction.getUser().getEmail() != null) {
                String userEmail = transaction.getUser().getEmail();
                String fullName = transaction.getUser().getFullName();
                String refundId = transaction.getRefundId();
                String refundDate = transaction.getRefundProcessedAt().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy hh:mm a"));
                Double refundAmount = transaction.getRefundAmount().doubleValue();
                String refundMethod = "Original Payment Method";
                String refundReason = transaction.getRefundReason() != null ? transaction.getRefundReason() : "Payment refund";
                String originalTransactionId = transaction.getTransactionReference();
                String originalTransactionDate = transaction.getTransactionTime().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy hh:mm a"));
                Double originalAmount = transaction.getAmount().doubleValue();
                String tollPlazaName = transaction.getTollPlaza() != null ? transaction.getTollPlaza().getName() : "N/A";
                String expectedCreditDate = transaction.getRefundProcessedAt().plusDays(5).format(DateTimeFormatter.ofPattern("MMMM dd, yyyy"));
                
                emailService.sendRefundNotificationEmail(
                    userEmail, fullName, refundId, refundDate, refundAmount, refundMethod,
                    refundReason, originalTransactionId, originalTransactionDate, originalAmount,
                    tollPlazaName, expectedCreditDate
                );
                
                logger.info("Refund notification email sent to user: {}", userEmail);
            } else {
                logger.warn("Cannot send refund notification email - user or email is null for transaction: {}", transaction.getId());
            }
        } catch (Exception e) {
            logger.error("Failed to send refund notification email for transaction: {}", transaction.getId(), e);
        }
    }
}


