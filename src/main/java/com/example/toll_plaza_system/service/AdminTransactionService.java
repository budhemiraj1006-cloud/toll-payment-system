package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.dto.AdminTransactionDTO;
import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Map;
import java.util.HashMap;

@Service
public class AdminTransactionService {
    
    @Autowired
    private TransactionRepository transactionRepository;
    
    @Autowired
    private TransactionService transactionService;
    
    /**
     * Convert a list of Transaction entities to AdminTransactionDTO
     */
    public List<AdminTransactionDTO> convertToAdminDTOs(List<Transaction> transactions) {
        return transactions.stream()
                .map(AdminTransactionDTO::new)
                .collect(Collectors.toList());
    }
    
    /**
     * Convert a single Transaction entity to AdminTransactionDTO
     */
    public AdminTransactionDTO convertToAdminDTO(Transaction transaction) {
        return new AdminTransactionDTO(transaction);
    }
    
    /**
     * Get paginated admin transaction DTOs
     */
    public Map<String, Object> getPaginatedAdminTransactions(int page, int size) {
        List<Transaction> transactions = transactionService.findOriginalUserTransactions();
        
        // Apply pagination
        int start = page * size;
        int end = Math.min(start + size, transactions.size());
        List<Transaction> paginatedTransactions = transactions.subList(start, end);
        
        // Convert to DTOs
        List<AdminTransactionDTO> transactionDTOs = convertToAdminDTOs(paginatedTransactions);
        
        Map<String, Object> result = new HashMap<>();
        result.put("transactions", transactionDTOs);
        result.put("totalElements", transactions.size());
        result.put("totalPages", (int) Math.ceil((double) transactions.size() / size));
        result.put("currentPage", page);
        result.put("pageSize", size);
        result.put("hasNext", end < transactions.size());
        result.put("hasPrevious", page > 0);
        result.put("timestamp", LocalDateTime.now());
        
        return result;
    }
    
    /**
     * Get filtered admin transaction DTOs
     */
    public Map<String, Object> getFilteredAdminTransactions(int page, int size, String status, 
                                                           Long userId, Long tollPlazaId, 
                                                           String startDate, String endDate) {
        List<Transaction> transactions = transactionService.findOriginalUserTransactions();
        
        // Apply filters
        if (status != null && !status.isEmpty()) {
            try {
                Transaction.PaymentStatus paymentStatus = Transaction.PaymentStatus.valueOf(status.toUpperCase());
                transactions = transactions.stream()
                    .filter(t -> t.getPaymentStatus() == paymentStatus)
                    .collect(Collectors.toList());
            } catch (IllegalArgumentException e) {
                System.err.println("Invalid payment status: " + status);
            }
        }
        
        if (userId != null) {
            transactions = transactions.stream()
                .filter(t -> t.getUser() != null && t.getUser().getId().equals(userId))
                .collect(Collectors.toList());
        }
        
        if (tollPlazaId != null) {
            transactions = transactions.stream()
                .filter(t -> t.getTollPlaza() != null && t.getTollPlaza().getId().equals(tollPlazaId))
                .collect(Collectors.toList());
        }
        
        // Apply pagination
        int start = page * size;
        int end = Math.min(start + size, transactions.size());
        List<Transaction> paginatedTransactions = transactions.subList(start, end);
        
        // Convert to DTOs
        List<AdminTransactionDTO> transactionDTOs = convertToAdminDTOs(paginatedTransactions);
        
        Map<String, Object> result = new HashMap<>();
        result.put("transactions", transactionDTOs);
        result.put("totalElements", transactions.size());
        result.put("totalPages", (int) Math.ceil((double) transactions.size() / size));
        result.put("currentPage", page);
        result.put("pageSize", size);
        result.put("hasNext", end < transactions.size());
        result.put("hasPrevious", page > 0);
        result.put("filters", Map.of(
            "status", status != null ? status : "",
            "userId", userId != null ? userId.toString() : "",
            "tollPlazaId", tollPlazaId != null ? tollPlazaId.toString() : "",
            "startDate", startDate != null ? startDate : "",
            "endDate", endDate != null ? endDate : ""
        ));
        result.put("timestamp", LocalDateTime.now());
        
        return result;
    }
    
    /**
     * Get transaction summary statistics
     */
    public Map<String, Object> getTransactionSummary() {
        List<Transaction> transactions = transactionService.findOriginalUserTransactions();
        Map<String, Object> summary = new HashMap<>();
        
        // Status counts
        Map<String, Long> statusCounts = transactions.stream()
            .collect(Collectors.groupingBy(
                t -> t.getPaymentStatus().toString(),
                Collectors.counting()
            ));
        
        // Revenue calculations
        BigDecimal totalRevenue = transactions.stream()
            .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED)
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal pendingRevenue = transactions.stream()
            .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.PENDING)
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        summary.put("totalTransactions", transactions.size());
        summary.put("statusCounts", statusCounts);
        summary.put("totalRevenue", totalRevenue);
        summary.put("pendingRevenue", pendingRevenue);
        summary.put("averageTransactionAmount", 
            transactions.isEmpty() ? BigDecimal.ZERO : 
            totalRevenue.divide(BigDecimal.valueOf(transactions.size()), 2, BigDecimal.ROUND_HALF_UP));
        
        // Vehicle type breakdown
        Map<String, Long> vehicleTypeCounts = transactions.stream()
            .filter(t -> t.getVehicle() != null)
            .collect(Collectors.groupingBy(
                t -> t.getVehicle().getVehicleType().toString(),
                Collectors.counting()
            ));
        summary.put("vehicleTypeBreakdown", vehicleTypeCounts);
        
        // Payment gateway breakdown
        Map<String, Long> gatewayBreakdown = transactions.stream()
            .filter(t -> t.getPaymentGateway() != null)
            .collect(Collectors.groupingBy(
                Transaction::getPaymentGateway,
                Collectors.counting()
            ));
        summary.put("paymentGatewayBreakdown", gatewayBreakdown);
        
        summary.put("generatedAt", LocalDateTime.now());
        
        return summary;
    }
}
