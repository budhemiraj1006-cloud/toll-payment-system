package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.entity.Vehicle;
import com.example.toll_plaza_system.entity.TollPlaza;
import com.example.toll_plaza_system.service.TransactionService;
import com.example.toll_plaza_system.repository.UserRepository;
import com.example.toll_plaza_system.repository.VehicleRepository;
import com.example.toll_plaza_system.repository.TollPlazaRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Test controller for debugging transaction creation and admin dashboard visibility
 */
@RestController
@RequestMapping("/api/test/transactions")
@CrossOrigin(origins = "*")
public class TransactionTestController {

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private TollPlazaRepository tollPlazaRepository;

    /**
     * Create a test toll payment transaction
     */
    @PostMapping("/create-test-transaction")
    public ResponseEntity<Map<String, Object>> createTestTransaction() {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Get first available user, vehicle, and toll plaza
            User user = userRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new RuntimeException("No users found in database"));
            
            Vehicle vehicle = vehicleRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new RuntimeException("No vehicles found in database"));
            
            TollPlaza tollPlaza = tollPlazaRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new RuntimeException("No toll plazas found in database"));

            // Create a test transaction
            Transaction transaction = new Transaction();
            transaction.setUser(user);
            transaction.setVehicle(vehicle);
            transaction.setTollPlaza(tollPlaza);
            transaction.setAmount(new BigDecimal("50.00"));
            transaction.setTransactionType(Transaction.TransactionType.TOLL_PAYMENT);
            transaction.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
            transaction.setTransactionTime(LocalDateTime.now());
            transaction.setTransactionReference("TEST_TXN_" + System.currentTimeMillis());
            transaction.setPaymentMethod("UPI");
            transaction.setPaymentGateway("RAZORPAY");
            transaction.setPaymentCategory("UPI");
            transaction.setCustomerEmail(user.getEmail());
            transaction.setCustomerPhone(user.getUsername());

            Transaction savedTransaction = transactionService.saveTransaction(transaction);

            response.put("success", true);
            response.put("message", "Test transaction created successfully");
            response.put("transaction", Map.of(
                "id", savedTransaction.getId(),
                "transactionReference", savedTransaction.getTransactionReference(),
                "amount", savedTransaction.getAmount(),
                "status", savedTransaction.getPaymentStatus(),
                "user", user.getUsername(),
                "vehicle", vehicle.getLicensePlate(),
                "tollPlaza", tollPlaza.getName(),
                "transactionTime", savedTransaction.getTransactionTime()
            ));

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to create test transaction: " + e.getMessage());
            response.put("error", e.getClass().getSimpleName());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Check if transactions are visible in admin dashboard query
     */
    @GetMapping("/check-admin-visibility")
    public ResponseEntity<Map<String, Object>> checkAdminVisibility() {
        Map<String, Object> response = new HashMap<>();

        try {
            // Get recent user transactions using the same method as admin dashboard
            var recentTransactions = transactionService.findRecentUserTransactions(0, 10);
            
            // Get total count
            Long totalCount = transactionService.countOriginalUserTransactions();

            response.put("success", true);
            response.put("message", "Admin dashboard query results");
            response.put("totalCount", totalCount);
            response.put("recentTransactions", recentTransactions.getContent().size());
            response.put("transactions", recentTransactions.getContent().stream().map(t -> Map.of(
                "id", t.getId(),
                "transactionReference", t.getTransactionReference() != null ? t.getTransactionReference() : "NULL",
                "amount", t.getAmount(),
                "status", t.getPaymentStatus(),
                "user", t.getUser() != null ? t.getUser().getUsername() : "NULL",
                "vehicle", t.getVehicle() != null ? t.getVehicle().getLicensePlate() : "NULL",
                "tollPlaza", t.getTollPlaza() != null ? t.getTollPlaza().getName() : "NULL",
                "transactionTime", t.getTransactionTime(),
                "transactionType", t.getTransactionType()
            )).toList());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to check admin visibility: " + e.getMessage());
            response.put("error", e.getClass().getSimpleName());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Get all transactions (for debugging)
     */
    @GetMapping("/all-transactions")
    public ResponseEntity<Map<String, Object>> getAllTransactions() {
        Map<String, Object> response = new HashMap<>();

        try {
            var allTransactions = transactionService.findAllTransactions();

            response.put("success", true);
            response.put("message", "All transactions retrieved");
            response.put("totalCount", allTransactions.size());
            response.put("transactions", allTransactions.stream().map(t -> Map.of(
                "id", t.getId(),
                "transactionReference", t.getTransactionReference() != null ? t.getTransactionReference() : "NULL",
                "amount", t.getAmount(),
                "status", t.getPaymentStatus(),
                "user", t.getUser() != null ? t.getUser().getUsername() : "NULL",
                "vehicle", t.getVehicle() != null ? t.getVehicle().getLicensePlate() : "NULL",
                "tollPlaza", t.getTollPlaza() != null ? t.getTollPlaza().getName() : "NULL",
                "transactionTime", t.getTransactionTime(),
                "transactionType", t.getTransactionType()
            )).toList());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to get all transactions: " + e.getMessage());
            response.put("error", e.getClass().getSimpleName());
            return ResponseEntity.badRequest().body(response);
        }
    }
}
