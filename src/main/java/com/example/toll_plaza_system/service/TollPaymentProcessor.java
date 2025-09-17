package com.example.toll_plaza_system.service;

import java.math.BigDecimal;
import java.util.Optional;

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

    @Autowired
    private TollRateService tollRateService;

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private UserService userService;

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
                return createSuccessResponse(savedTransaction);
            } else {
                transaction.markAsFailed("Gateway declined");
                transactionService.saveTransaction(transaction);
                return createFailureResponse("Payment processing failed", null);
            }

        } catch (Exception e) {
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
}