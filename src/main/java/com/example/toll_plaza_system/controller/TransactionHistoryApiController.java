package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.entity.Vehicle;
import com.example.toll_plaza_system.entity.WalletTransaction;
import com.example.toll_plaza_system.repository.UserRepository;
import com.example.toll_plaza_system.repository.VehicleRepository;
import com.example.toll_plaza_system.repository.WalletTransactionRepository;
import com.example.toll_plaza_system.service.TransactionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class TransactionHistoryApiController {

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private WalletTransactionRepository walletTransactionRepository;

    /**
     * Get current authenticated user
     */
    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            return null;
        }
        String username = auth.getName();
        return userRepository.findByUsername(username).orElse(null);
    }

    /**
     * Get transaction history by vehicle number
     * This endpoint serves the main transaction history page
     */
    @GetMapping("/transaction-history")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<Map<String, Object>>> getTransactionHistory(
            @RequestParam String vehicleNumber) {
        try {
            User currentUser = getCurrentUser();
            if (currentUser == null) {
                return ResponseEntity.status(401).build();
            }

            // Find vehicle by license plate and verify ownership
            Vehicle vehicle = vehicleRepository.findByLicensePlate(vehicleNumber).orElse(null);
            if (vehicle == null || !vehicle.getUser().getId().equals(currentUser.getId())) {
                return ResponseEntity.ok(List.of()); // Return empty list if vehicle not found or not owned
            }

            // Get transactions for this vehicle
            List<Transaction> transactions = transactionService.getTransactionHistoryByVehicle(vehicle);

            // Convert to the format expected by the frontend
            List<Map<String, Object>> formattedTransactions = transactions.stream()
                .map(this::formatTollPaymentTransaction)
                .collect(Collectors.toList());

            return ResponseEntity.ok(formattedTransactions);

        } catch (Exception e) {
            System.err.println("Error fetching transaction history: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * Get transaction history by vehicle number and date range
     */
    @GetMapping("/transaction-history/date-range")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<Map<String, Object>>> getTransactionHistoryByDateRange(
            @RequestParam String vehicleNumber,
            @RequestParam String startDate,
            @RequestParam String endDate) {
        try {
            User currentUser = getCurrentUser();
            if (currentUser == null) {
                return ResponseEntity.status(401).build();
            }

            // Find vehicle by license plate and verify ownership
            Vehicle vehicle = vehicleRepository.findByLicensePlate(vehicleNumber).orElse(null);
            if (vehicle == null || !vehicle.getUser().getId().equals(currentUser.getId())) {
                return ResponseEntity.ok(List.of()); // Return empty list if vehicle not found or not owned
            }

            // Parse dates
            LocalDateTime start = LocalDate.parse(startDate).atStartOfDay();
            LocalDateTime end = LocalDate.parse(endDate).atTime(23, 59, 59);

            // Get transactions for this vehicle in date range
            List<Transaction> transactions = transactionService.getTransactionHistoryByVehicle(vehicle)
                .stream()
                .filter(t -> t.getTransactionTime().isAfter(start) && t.getTransactionTime().isBefore(end))
                .collect(Collectors.toList());

            // Convert to the format expected by the frontend
            List<Map<String, Object>> formattedTransactions = transactions.stream()
                .map(this::formatTollPaymentTransaction)
                .collect(Collectors.toList());

            return ResponseEntity.ok(formattedTransactions);

        } catch (Exception e) {
            System.err.println("Error fetching transaction history by date range: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * Get transaction statistics for a vehicle
     */
    @GetMapping("/transaction-statistics")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> getTransactionStatistics(
            @RequestParam String vehicleNumber) {
        try {
            User currentUser = getCurrentUser();
            if (currentUser == null) {
                return ResponseEntity.status(401).build();
            }

            // Find vehicle by license plate and verify ownership
            Vehicle vehicle = vehicleRepository.findByLicensePlate(vehicleNumber).orElse(null);
            if (vehicle == null || !vehicle.getUser().getId().equals(currentUser.getId())) {
                Map<String, Object> emptyStats = new HashMap<>();
                emptyStats.put("totalTransactions", 0);
                emptyStats.put("totalAmount", BigDecimal.ZERO);
                emptyStats.put("averageAmount", BigDecimal.ZERO);
                emptyStats.put("maxAmount", BigDecimal.ZERO);
                return ResponseEntity.ok(emptyStats);
            }

            // Get transactions for this vehicle
            List<Transaction> transactions = transactionService.getTransactionHistoryByVehicle(vehicle);

            // Calculate statistics
            long totalTransactions = transactions.size();
            BigDecimal totalAmount = transactions.stream()
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            
            BigDecimal averageAmount = totalTransactions > 0 ? 
                totalAmount.divide(BigDecimal.valueOf(totalTransactions), 2, RoundingMode.HALF_UP) : 
                BigDecimal.ZERO;
                
            BigDecimal maxAmount = transactions.stream()
                .map(Transaction::getAmount)
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);

            Map<String, Object> stats = new HashMap<>();
            stats.put("totalTransactions", totalTransactions);
            stats.put("totalAmount", totalAmount);
            stats.put("averageAmount", averageAmount);
            stats.put("maxAmount", maxAmount);

            return ResponseEntity.ok(stats);

        } catch (Exception e) {
            System.err.println("Error calculating transaction statistics: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * Get all user transactions (for authenticated user)
     * This combines both toll payment transactions and wallet transactions (top-ups)
     */
    @GetMapping("/user-transactions")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<Map<String, Object>>> getUserTransactions() {
        try {
            User currentUser = getCurrentUser();
            if (currentUser == null) {
                return ResponseEntity.status(401).build();
            }

            List<Map<String, Object>> allTransactions = new java.util.ArrayList<>();

            // Get toll payment transactions (regular transactions)
            List<Transaction> tollPayments = transactionService.getTransactionHistoryByUser(currentUser);
            for (Transaction transaction : tollPayments) {
                allTransactions.add(formatTollPaymentTransaction(transaction));
            }

            // Get wallet transactions (top-ups, etc.)
            List<WalletTransaction> walletTransactions = walletTransactionRepository.findByUserOrderByCreatedAtDesc(currentUser);
            for (WalletTransaction walletTx : walletTransactions) {
                // Only include top-up transactions in the history
                if (walletTx.getTransactionType() == WalletTransaction.WalletTransactionType.TOP_UP) {
                    allTransactions.add(formatWalletTransaction(walletTx));
                }
            }

            // Sort all transactions by date (newest first)
            allTransactions.sort((a, b) -> {
                LocalDateTime dateA = (LocalDateTime) a.get("transactionDate");
                LocalDateTime dateB = (LocalDateTime) b.get("transactionDate");
                return dateB.compareTo(dateA);
            });

            return ResponseEntity.ok(allTransactions);

        } catch (Exception e) {
            System.err.println("Error fetching user transactions: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * Format toll payment transaction for frontend consumption
     */
    private Map<String, Object> formatTollPaymentTransaction(Transaction transaction) {
        Map<String, Object> formatted = new HashMap<>();
        
        formatted.put("id", transaction.getId());
        formatted.put("vehicleNumber", transaction.getVehicle() != null ? 
            transaction.getVehicle().getLicensePlate() : "N/A");
        formatted.put("tollPlazaName", transaction.getTollPlaza() != null ? 
            transaction.getTollPlaza().getName() : "N/A");
        formatted.put("vehicleType", transaction.getVehicle() != null ? 
            transaction.getVehicle().getVehicleType().toString() : "N/A");
        formatted.put("transactionDate", transaction.getTransactionTime());
        formatted.put("amount", transaction.getAmount());
        formatted.put("transactionStatus", transaction.getPaymentStatus().toString());
        formatted.put("paymentMethod", transaction.getPaymentMethod() != null ? 
            transaction.getPaymentMethod() : "N/A");
        formatted.put("paymentGateway", transaction.getPaymentGateway() != null ? 
            transaction.getPaymentGateway() : "N/A");
        formatted.put("topUp", ""); // Empty for toll payments
        formatted.put("transactionSource", "TOLL_PAYMENT");
        
        return formatted;
    }

    /**
     * Format wallet transaction (top-up) for frontend consumption
     */
    private Map<String, Object> formatWalletTransaction(WalletTransaction walletTx) {
        Map<String, Object> formatted = new HashMap<>();
        
        formatted.put("id", walletTx.getId());
        formatted.put("vehicleNumber", "N/A"); // Empty for wallet transactions
        formatted.put("tollPlazaName", "N/A"); // Empty for wallet transactions
        formatted.put("vehicleType", "N/A"); // Empty for wallet transactions
        formatted.put("transactionDate", walletTx.getCreatedAt());
        formatted.put("amount", walletTx.getAmount());
        formatted.put("transactionStatus", mapWalletStatusToTransactionStatus(walletTx.getStatus()));
        formatted.put("paymentMethod", walletTx.getPaymentGateway() != null ? 
            walletTx.getPaymentGateway() : "N/A");
        formatted.put("paymentGateway", walletTx.getPaymentGateway() != null ? 
            walletTx.getPaymentGateway() : "N/A");
        formatted.put("topUp", "Wallet"); // "Wallet" for wallet top-ups
        formatted.put("transactionSource", "WALLET_TOPUP");
        
        return formatted;
    }

    /**
     * Map wallet transaction status to regular transaction status
     */
    private String mapWalletStatusToTransactionStatus(WalletTransaction.WalletTransactionStatus walletStatus) {
        switch (walletStatus) {
            case COMPLETED:
                return "COMPLETED";
            case PENDING:
                return "PENDING";
            case FAILED:
                return "FAILED";
            case CANCELLED:
                return "CANCELLED";
            case REVERSED:
                return "REFUNDED";
            default:
                return "PENDING";
        }
    }
}