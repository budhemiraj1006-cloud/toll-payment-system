package com.example.toll_plaza_system.service.userdashboard;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.toll_plaza_system.dto.TransactionHistoryDTO;
import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.entity.Vehicle;
import com.example.toll_plaza_system.repository.VehicleRepository;
import com.example.toll_plaza_system.service.TransactionService;

/**
 * Service class for user dashboard business logic
 * Provides methods to calculate statistics, analyze user data, and generate insights
 */
@Service
public class UserDashboardService {

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private VehicleRepository vehicleRepository;

    /**
     * Generate comprehensive dashboard statistics for a user
     * 
     * @param user The user to generate statistics for
     * @return Map containing various statistics
     */
    public Map<String, Object> generateDashboardStatistics(User user) {
        Map<String, Object> stats = new HashMap<>();

        try {
            // Get all user data
            List<Transaction> allTransactions = transactionService.getTransactionHistoryByUser(user);
            List<Vehicle> vehicles = vehicleRepository.findByUser(user);
            BigDecimal walletBalance = user.getWalletBalance() != null ? user.getWalletBalance() : BigDecimal.ZERO;

            // Basic statistics
            stats.put("totalTrips", (long) allTransactions.size());
            stats.put("totalVehicles", vehicles.size());
            stats.put("walletBalance", walletBalance);

            // Financial statistics
            BigDecimal totalSpending = calculateTotalSpending(allTransactions);
            BigDecimal monthlySpending = transactionService.getTotalAmountByUser(user);
            BigDecimal averageTripCost = calculateAverageTripCost(allTransactions);
            BigDecimal weeklySpending = calculateWeeklySpending(allTransactions);

            stats.put("totalSpending", totalSpending);
            stats.put("monthlySpending", monthlySpending);
            stats.put("weeklySpending", weeklySpending);
            stats.put("averageTripCost", averageTripCost);

            // Activity statistics
            stats.put("recentActivityCount", (long) transactionService.getRecentTransactionsByUser(user, 10).size());
            stats.put("lastTransactionDate", getLastTransactionDate(allTransactions));

            // Usage patterns
            Map<String, Object> usagePatterns = calculateUsagePatterns(allTransactions);
            stats.put("usagePatterns", usagePatterns);

            // Vehicle-specific statistics
            Map<String, Object> vehicleStats = calculateVehicleStatistics(vehicles, allTransactions);
            stats.put("vehicleStatistics", vehicleStats);

            // Spending trends
            Map<String, BigDecimal> spendingTrends = calculateSpendingTrends(allTransactions);
            stats.put("spendingTrends", spendingTrends);

            stats.put("status", "success");

        } catch (Exception e) {
            stats.put("status", "error");
            stats.put("error", "Failed to calculate statistics: " + e.getMessage());
            
            // Add default values
            addDefaultStatistics(stats);
        }

        stats.put("generatedAt", LocalDateTime.now());
        return stats;
    }

    /**
     * Get user activity summary for dashboard
     * 
     * @param user The user to analyze
     * @param days Number of days to look back
     * @return Activity summary
     */
    public Map<String, Object> getUserActivitySummary(User user, int days) {
        Map<String, Object> summary = new HashMap<>();

        try {
            LocalDateTime startDate = LocalDateTime.now().minusDays(days);
            List<Transaction> recentTransactions = transactionService.getTransactionHistoryByUser(user)
                .stream()
                .filter(t -> t.getTransactionTime().isAfter(startDate))
                .collect(Collectors.toList());

            summary.put("totalTransactions", recentTransactions.size());
            summary.put("totalAmount", calculateTotalSpending(recentTransactions));
            summary.put("averagePerDay", calculateAveragePerDay(recentTransactions, days));
            summary.put("mostActiveDay", getMostActiveDay(recentTransactions));
            summary.put("period", days + " days");
            summary.put("status", "success");

        } catch (Exception e) {
            summary.put("status", "error");
            summary.put("error", "Failed to calculate activity summary: " + e.getMessage());
        }

        return summary;
    }

    /**
     * Get dashboard insights and recommendations
     * 
     * @param user The user to analyze
     * @return List of insights and recommendations
     */
    public Map<String, Object> getDashboardInsights(User user) {
        Map<String, Object> insights = new HashMap<>();

        try {
            List<Transaction> allTransactions = transactionService.getTransactionHistoryByUser(user);
            List<Vehicle> vehicles = vehicleRepository.findByUser(user);
            BigDecimal walletBalance = user.getWalletBalance() != null ? user.getWalletBalance() : BigDecimal.ZERO;

            // Generate insights
            String walletInsight = generateWalletInsight(walletBalance, allTransactions);
            String usageInsight = generateUsageInsight(allTransactions);
            String vehicleInsight = generateVehicleInsight(vehicles);
            String savingsInsight = generateSavingsInsight(allTransactions);

            insights.put("walletInsight", walletInsight);
            insights.put("usageInsight", usageInsight);
            insights.put("vehicleInsight", vehicleInsight);
            insights.put("savingsInsight", savingsInsight);
            insights.put("status", "success");

        } catch (Exception e) {
            insights.put("status", "error");
            insights.put("error", "Failed to generate insights: " + e.getMessage());
        }

        return insights;
    }

    /**
     * Get detailed recent transactions for user dashboard
     * 
     * @param user The user to get transactions for
     * @param limit Number of recent transactions to fetch
     * @return List of detailed transaction DTOs
     */
    public List<TransactionHistoryDTO> getDetailedRecentTransactions(User user, int limit) {
        try {
            List<Transaction> recentTransactions = transactionService.getRecentTransactionsByUser(user, limit);
            return recentTransactions.stream()
                    .map(this::mapToTransactionHistoryDTO)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            // Log error and return empty list
            System.err.println("Error fetching detailed transactions: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * Map Transaction entity to TransactionHistoryDTO with all required fields
     */
    private TransactionHistoryDTO mapToTransactionHistoryDTO(Transaction transaction) {
        TransactionHistoryDTO dto = new TransactionHistoryDTO();
        
        // Basic transaction info
        dto.setId(transaction.getId());
        dto.setTransactionDate(transaction.getTransactionTime());
        dto.setAmount(transaction.getAmount() != null ? transaction.getAmount().doubleValue() : 0.0);
        dto.setTransactionStatus(transaction.getPaymentStatus());
        dto.setReferenceNumber(transaction.getTransactionReference());
        dto.setPaymentMethod(transaction.getPaymentMethod() != null ? transaction.getPaymentMethod().toString() : "Not specified");
        
        // User information
        if (transaction.getUser() != null) {
            dto.setUserId(transaction.getUser().getId());
            dto.setUserName(transaction.getUser().getFullName() != null ? 
                transaction.getUser().getFullName() : transaction.getUser().getUsername());
        }
        
        // Vehicle information
        if (transaction.getVehicle() != null) {
            dto.setVehicleId(transaction.getVehicle().getId());
            dto.setVehicleNumber(transaction.getVehicle().getLicensePlate());
            dto.setVehicleType(transaction.getVehicle().getVehicleType() != null ? 
                transaction.getVehicle().getVehicleType().toString() : "Unknown");
        }
        
        // Toll plaza information
        if (transaction.getTollPlaza() != null) {
            dto.setTollPlazaId(transaction.getTollPlaza().getId());
            dto.setTollPlazaName(transaction.getTollPlaza().getName());
            dto.setTollPlazaLocation(transaction.getTollPlaza().getLocation());
            dto.setTollRate(transaction.getTollPlaza().getRate() != null ? 
                transaction.getTollPlaza().getRate().doubleValue() : 0.0);
        }
        
        // Generate receipt number if not exists
        dto.setReceiptNumber(generateReceiptNumber(transaction));
        dto.setDescription(generateTransactionDescription(transaction));
        
        return dto;
    }

    /**
     * Generate receipt number for transaction
     */
    private String generateReceiptNumber(Transaction transaction) {
        if (transaction.getPaymentGatewayTransactionId() != null) {
            return "RCP-" + transaction.getPaymentGatewayTransactionId();
        }
        return "RCP-" + transaction.getId() + "-" + 
               (transaction.getTransactionTime() != null ? 
                transaction.getTransactionTime().toString().replaceAll("[^0-9]", "").substring(0, 8) : "00000000");
    }

    /**
     * Generate transaction description
     */
    private String generateTransactionDescription(Transaction transaction) {
        StringBuilder description = new StringBuilder();
        description.append("Toll payment");
        
        if (transaction.getTollPlaza() != null) {
            description.append(" at ").append(transaction.getTollPlaza().getName());
        }
        
        if (transaction.getVehicle() != null) {
            description.append(" for vehicle ").append(transaction.getVehicle().getLicensePlate());
        }
        
        return description.toString();
    }

    /**
     * Generate payment receipt for a transaction
     */
    public Map<String, Object> generatePaymentReceipt(User user, Long transactionId) {
        Map<String, Object> receipt = new HashMap<>();
        
        try {
            System.out.println("Generating receipt for user: " + user.getUsername() + ", transactionId: " + transactionId);
            
            // Find the transaction
            List<Transaction> userTransactions = transactionService.getTransactionHistoryByUser(user);
            System.out.println("Found " + userTransactions.size() + " transactions for user");
            
            Transaction transaction = userTransactions.stream()
                    .filter(t -> t.getId().equals(transactionId))
                    .findFirst()
                    .orElse(null);
            
            if (transaction == null) {
                System.out.println("Transaction not found for ID: " + transactionId);
                throw new RuntimeException("Transaction not found or not accessible");
            }
            
            System.out.println("Found transaction: " + transaction.getId() + ", amount: " + transaction.getAmount());
            
            // Build comprehensive receipt
            receipt.put("receiptNumber", generateReceiptNumber(transaction));
            receipt.put("transactionId", transaction.getId());
            receipt.put("transactionReference", transaction.getTransactionReference());
            receipt.put("receiptDate", LocalDateTime.now());
            receipt.put("transactionDate", transaction.getTransactionTime());
            
            // User information
            receipt.put("customerName", user.getFullName() != null ? user.getFullName() : user.getUsername());
            receipt.put("customerEmail", user.getEmail());
            receipt.put("customerId", user.getId());
            
            // Vehicle information
            if (transaction.getVehicle() != null) {
                Map<String, Object> vehicleInfo = new HashMap<>();
                vehicleInfo.put("licensePlate", transaction.getVehicle().getLicensePlate());
                vehicleInfo.put("vehicleType", transaction.getVehicle().getVehicleType());
                vehicleInfo.put("make", transaction.getVehicle().getMake());
                vehicleInfo.put("model", transaction.getVehicle().getModel());
                receipt.put("vehicle", vehicleInfo);
            }
            
            // Toll plaza information
            if (transaction.getTollPlaza() != null) {
                Map<String, Object> plazaInfo = new HashMap<>();
                plazaInfo.put("name", transaction.getTollPlaza().getName());
                plazaInfo.put("location", transaction.getTollPlaza().getLocation());
                plazaInfo.put("highway", transaction.getTollPlaza().getHighway());
                plazaInfo.put("contactNumber", transaction.getTollPlaza().getContactNumber());
                receipt.put("tollPlaza", plazaInfo);
            }
            
            // Payment information
            Map<String, Object> paymentInfo = new HashMap<>();
            paymentInfo.put("amount", transaction.getAmount());
            paymentInfo.put("paymentMethod", transaction.getPaymentMethod());
            paymentInfo.put("paymentStatus", transaction.getPaymentStatus());
            paymentInfo.put("paymentGateway", transaction.getPaymentGateway());
            paymentInfo.put("gatewayTransactionId", transaction.getPaymentGatewayTransactionId());
            paymentInfo.put("gatewayOrderId", transaction.getGatewayOrderId());
            receipt.put("payment", paymentInfo);
            
            // Additional details
            receipt.put("transactionType", transaction.getTransactionType());
            receipt.put("description", generateTransactionDescription(transaction));
            receipt.put("currency", "INR");
            receipt.put("taxAmount", transaction.getTaxAmount());
            receipt.put("discountAmount", transaction.getDiscountAmount());
            receipt.put("netAmount", transaction.getNetAmount());
            
            // System information
            receipt.put("systemName", "Toll Plaza Management System");
            receipt.put("receiptFormat", "DIGITAL");
            receipt.put("generatedAt", LocalDateTime.now());
            receipt.put("isValid", true);
            
            return receipt;
            
        } catch (Exception e) {
            receipt.put("error", "Failed to generate receipt: " + e.getMessage());
            receipt.put("isValid", false);
            return receipt;
        }
    }

    // Helper methods

    private BigDecimal calculateTotalSpending(List<Transaction> transactions) {
        return transactions.stream()
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal calculateAverageTripCost(List<Transaction> transactions) {
        if (transactions.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = calculateTotalSpending(transactions);
        return total.divide(BigDecimal.valueOf(transactions.size()), 2, BigDecimal.ROUND_HALF_UP);
    }

    private BigDecimal calculateWeeklySpending(List<Transaction> transactions) {
        LocalDateTime weekAgo = LocalDateTime.now().minusDays(7);
        return transactions.stream()
            .filter(t -> t.getTransactionTime().isAfter(weekAgo))
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private LocalDateTime getLastTransactionDate(List<Transaction> transactions) {
        return transactions.stream()
            .map(Transaction::getTransactionTime)
            .max(LocalDateTime::compareTo)
            .orElse(null);
    }

    private Map<String, Object> calculateUsagePatterns(List<Transaction> transactions) {
        Map<String, Object> patterns = new HashMap<>();
        
        // Most active hour
        Map<Integer, Long> hourCounts = transactions.stream()
            .collect(Collectors.groupingBy(
                t -> t.getTransactionTime().getHour(),
                Collectors.counting()
            ));
        
        int mostActiveHour = hourCounts.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse(0);

        patterns.put("mostActiveHour", mostActiveHour);
        patterns.put("hourlyDistribution", hourCounts);
        
        return patterns;
    }

    private Map<String, Object> calculateVehicleStatistics(List<Vehicle> vehicles, List<Transaction> transactions) {
        Map<String, Object> stats = new HashMap<>();
        
        stats.put("totalVehicles", vehicles.size());
        stats.put("verifiedVehicles", vehicles.stream().mapToInt(v -> 
            v.getVerificationStatus() != null && 
            v.getVerificationStatus().name().equals("VERIFIED") ? 1 : 0).sum());
        
        // Vehicle type distribution
        Map<String, Long> typeDistribution = vehicles.stream()
            .collect(Collectors.groupingBy(
                v -> v.getVehicleType().name(),
                Collectors.counting()
            ));
        
        stats.put("typeDistribution", typeDistribution);
        
        return stats;
    }

    private Map<String, BigDecimal> calculateSpendingTrends(List<Transaction> transactions) {
        Map<String, BigDecimal> trends = new HashMap<>();
        
        LocalDateTime now = LocalDateTime.now();
        
        // Current month
        BigDecimal currentMonth = transactions.stream()
            .filter(t -> t.getTransactionTime().getMonth() == now.getMonth() && 
                        t.getTransactionTime().getYear() == now.getYear())
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        // Previous month
        BigDecimal previousMonth = transactions.stream()
            .filter(t -> t.getTransactionTime().getMonth() == now.minusMonths(1).getMonth() && 
                        t.getTransactionTime().getYear() == now.minusMonths(1).getYear())
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        trends.put("currentMonth", currentMonth);
        trends.put("previousMonth", previousMonth);
        
        return trends;
    }

    private BigDecimal calculateAveragePerDay(List<Transaction> transactions, int days) {
        if (transactions.isEmpty() || days <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = calculateTotalSpending(transactions);
        return total.divide(BigDecimal.valueOf(days), 2, BigDecimal.ROUND_HALF_UP);
    }

    private String getMostActiveDay(List<Transaction> transactions) {
        Map<String, Long> dayCounts = transactions.stream()
            .collect(Collectors.groupingBy(
                t -> t.getTransactionTime().getDayOfWeek().toString(),
                Collectors.counting()
            ));
        
        return dayCounts.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("No activity");
    }

    private String generateWalletInsight(BigDecimal walletBalance, List<Transaction> transactions) {
        if (walletBalance.compareTo(BigDecimal.valueOf(100)) < 0) {
            return "Your wallet balance is low. Consider topping up to avoid payment failures.";
        } else if (walletBalance.compareTo(BigDecimal.valueOf(1000)) > 0) {
            return "Good wallet balance! You're well prepared for upcoming trips.";
        } else {
            return "Your wallet balance is adequate for regular usage.";
        }
    }

    private String generateUsageInsight(List<Transaction> transactions) {
        if (transactions.isEmpty()) {
            return "No recent transactions found. Start using the toll system to see insights.";
        }
        
        BigDecimal avgCost = calculateAverageTripCost(transactions);
        if (avgCost.compareTo(BigDecimal.valueOf(50)) < 0) {
            return "You're making mostly local trips with lower toll costs.";
        } else {
            return "You frequently use highways with higher toll costs.";
        }
    }

    private String generateVehicleInsight(List<Vehicle> vehicles) {
        if (vehicles.isEmpty()) {
            return "Add your first vehicle to start using our toll payment system.";
        } else if (vehicles.size() == 1) {
            return "You have one registered vehicle. Consider adding more if you have multiple vehicles.";
        } else {
            return "You have " + vehicles.size() + " registered vehicles. Great for managing multiple trips.";
        }
    }

    private String generateSavingsInsight(List<Transaction> transactions) {
        // This could be enhanced with actual savings calculation logic
        return "Using our digital toll system saves you time and provides transaction records.";
    }

    private void addDefaultStatistics(Map<String, Object> stats) {
        stats.put("totalTrips", 0L);
        stats.put("totalVehicles", 0);
        stats.put("walletBalance", BigDecimal.ZERO);
        stats.put("totalSpending", BigDecimal.ZERO);
        stats.put("monthlySpending", BigDecimal.ZERO);
        stats.put("weeklySpending", BigDecimal.ZERO);
        stats.put("averageTripCost", BigDecimal.ZERO);
        stats.put("recentActivityCount", 0L);
    }
}
