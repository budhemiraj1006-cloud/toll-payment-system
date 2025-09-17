package com.example.toll_plaza_system.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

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

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private TollRateRepository tollRateRepository;

    public PaymentResponse initiatePayment(PaymentRequest request) {
        validate(request);

        Vehicle vehicle = vehicleRepository.findById(request.getVehicleId())
                .orElseThrow(() -> new IllegalArgumentException("Vehicle not found"));

        Optional<TollRate> tollRateOpt = tollRateRepository
                .findByTollPlazaIdAndVehicleType(request.getTollPlazaId(), request.getVehicleType());

        TollRate tollRate = tollRateOpt
                .orElseThrow(() -> new IllegalArgumentException("Toll rate not found for vehicle type"));

        BigDecimal amount = tollRate.getRate();

        // Get user and toll plaza from related entities
        User user = vehicle.getUser();
        
        Transaction tx = new Transaction(
                amount,
                Transaction.TransactionType.TOLL_PAYMENT,
                user,
                tollRate.getTollPlaza(),
                vehicle
        );
        tx.setPaymentMethod(request.getPaymentMethod());
        // Set transaction reference for admin dashboard visibility
        tx.setTransactionReference("TXN_" + System.currentTimeMillis());

        tx = transactionRepository.save(tx);

        // Simulate gateway response as success
        tx.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
        tx.setPaymentGatewayTransactionId("SIMULATED-GW-REF-" + tx.getId());
        tx = transactionRepository.save(tx);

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
            tx.get().setPaymentStatus(Transaction.PaymentStatus.REFUNDED);
            transactionRepository.save(tx.get());
            
            PaymentResponse resp = new PaymentResponse();
            resp.setTransactionId(tx.get().getId());
            resp.setPaymentStatus(Transaction.PaymentStatus.REFUNDED.name());
            return resp;
        }
        return new PaymentResponse(Transaction.PaymentStatus.FAILED, "Cannot refund this transaction");
    }

    public Object getTollPlazaPaymentSummary(Long tollPlazaId, String fromDate, String toDate) {
        // Simple implementation - return transaction count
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
}


