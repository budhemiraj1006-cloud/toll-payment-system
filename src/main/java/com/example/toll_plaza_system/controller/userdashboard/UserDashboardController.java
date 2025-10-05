package com.example.toll_plaza_system.controller.userdashboard;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.example.toll_plaza_system.dto.TransactionHistoryDTO;
import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.entity.Vehicle;
import com.example.toll_plaza_system.repository.UserRepository;
import com.example.toll_plaza_system.repository.VehicleRepository;
import com.example.toll_plaza_system.service.TransactionService;
import com.example.toll_plaza_system.service.userdashboard.UserDashboardService;
import com.example.toll_plaza_system.service.UserProfileService;
import com.example.toll_plaza_system.dto.ProfileDTO;
import com.example.toll_plaza_system.dto.ProfileUpdateDTO;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import jakarta.validation.Valid;
import java.io.IOException;

/**
 * Enhanced User Dashboard Controller
 * Provides comprehensive dashboard functionality for authenticated users
 */
@Controller
@RequestMapping("/user")
public class UserDashboardController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private UserDashboardService userDashboardService;
    
    @Autowired
    private UserProfileService userProfileService;

    /**
     * Main user dashboard endpoint
     * Displays comprehensive dashboard with statistics, vehicles, and recent transactions
     */
    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        User user = getCurrentUser();
        if (user == null) {
            return "redirect:/?login=true";
        }

        // Get user data
        List<Vehicle> vehicles = vehicleRepository.findByUser(user);
        BigDecimal walletBalance = user.getWalletBalance() != null ? user.getWalletBalance() : BigDecimal.ZERO;
        List<Transaction> recentTransactions = transactionService.getRecentTransactionsByUser(user, 5);

        // Add attributes to model
        model.addAttribute("username", user.getUsername());
        model.addAttribute("email", user.getEmail());
        model.addAttribute("fullName", user.getFullName() != null ? user.getFullName() : user.getUsername());
        model.addAttribute("walletBalance", walletBalance);
        model.addAttribute("vehicles", vehicles);
        model.addAttribute("recent", recentTransactions);
        
        // Add location information
        model.addAttribute("currentCity", user.getCurrentCity());
        model.addAttribute("currentState", user.getCurrentState());
        model.addAttribute("currentAddress", user.getCurrentAddress());
        model.addAttribute("latitude", user.getLatitude());
        model.addAttribute("longitude", user.getLongitude());
        
        // Add dashboard statistics
        addDashboardStatistics(model, user);

        return "user/dashboard";
    }

    /**
     * Simple dashboard endpoint
     * Displays a simplified version of the dashboard
     */
    @GetMapping("/dashboard-simple")
    public String dashboardSimple(Model model) {
        User user = getCurrentUser();
        if (user == null) {
            return "redirect:/?login=true";
        }

        // Get basic user data
        List<Vehicle> vehicles = vehicleRepository.findByUser(user);
        BigDecimal walletBalance = user.getWalletBalance() != null ? user.getWalletBalance() : BigDecimal.ZERO;
        List<Transaction> recentTransactions = transactionService.getRecentTransactionsByUser(user, 3);

        // Add basic attributes to model
        model.addAttribute("username", user.getUsername());
        model.addAttribute("email", user.getEmail());
        model.addAttribute("fullName", user.getFullName() != null ? user.getFullName() : user.getUsername());
        model.addAttribute("walletBalance", walletBalance);
        model.addAttribute("vehicles", vehicles);
        model.addAttribute("recent", recentTransactions);
        
        // Add location information
        model.addAttribute("currentCity", user.getCurrentCity());
        model.addAttribute("currentState", user.getCurrentState());
        model.addAttribute("currentAddress", user.getCurrentAddress());
        
        // Add dashboard statistics for simple dashboard as well
        addDashboardStatistics(model, user);

        return "user/dashboard-simple";
    }

    /**
     * API endpoint for dashboard statistics
     * Returns JSON data for AJAX requests
     */
    @GetMapping("/dashboard/stats")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getDashboardStats() {
        User user = getCurrentUser();
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("error", "User not authenticated"));
        }

        Map<String, Object> stats = new HashMap<>();
        
        try {
            // Calculate statistics
            List<Transaction> allTransactions = transactionService.getTransactionHistoryByUser(user);
            List<Vehicle> vehicles = vehicleRepository.findByUser(user);
            BigDecimal walletBalance = user.getWalletBalance() != null ? user.getWalletBalance() : BigDecimal.ZERO;
            
            // Total trips
            long totalTrips = allTransactions.size();
            
            // Monthly spending (current month) - use total amount for now
            BigDecimal monthlySpending = transactionService.getTotalAmountByUser(user);
            
            // Total spending
            BigDecimal totalSpending = allTransactions.stream()
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            
            // Average trip cost
            BigDecimal avgTripCost = totalTrips > 0 ? 
                totalSpending.divide(BigDecimal.valueOf(totalTrips), 2, BigDecimal.ROUND_HALF_UP) : 
                BigDecimal.ZERO;
            
            stats.put("totalTrips", totalTrips);
            stats.put("totalVehicles", vehicles.size());
            stats.put("walletBalance", walletBalance);
            stats.put("monthlySpending", monthlySpending);
            stats.put("totalSpending", totalSpending);
            stats.put("avgTripCost", avgTripCost);
            stats.put("lastUpdated", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            
            // Recent activity summary
            long recentTransactions = transactionService.getRecentTransactionsByUser(user, 10).size();
            stats.put("recentActivityCount", recentTransactions);
            
            return ResponseEntity.ok(stats);
            
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "Failed to load statistics"));
        }
    }

    /**
     * API endpoint for recent activity
     * Returns recent transactions in JSON format
     */
    @GetMapping("/dashboard/recent-activity")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getRecentActivity() {
        User user = getCurrentUser();
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("error", "User not authenticated"));
        }

        try {
            List<Transaction> recentTransactions = transactionService.getRecentTransactionsByUser(user, 10);
            
            Map<String, Object> response = new HashMap<>();
            response.put("transactions", recentTransactions);
            response.put("count", recentTransactions.size());
            response.put("lastUpdated", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "Failed to load recent activity"));
        }
    }

    /**
     * API endpoint for detailed recent transactions
     * Returns comprehensive transaction data with all required fields
     */
    @GetMapping("/dashboard/recent-transactions-detailed")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getRecentTransactionsDetailed() {
        User user = getCurrentUser();
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("error", "User not authenticated"));
        }

        try {
            List<TransactionHistoryDTO> detailedTransactions = userDashboardService.getDetailedRecentTransactions(user, 10);
            
            Map<String, Object> response = new HashMap<>();
            response.put("transactions", detailedTransactions);
            response.put("count", detailedTransactions.size());
            response.put("lastUpdated", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            response.put("user", user.getFullName() != null ? user.getFullName() : user.getUsername());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "Failed to load detailed recent transactions: " + e.getMessage()));
        }
    }

    /**
     * API endpoint for user vehicles
     * Returns user vehicles in JSON format
     */
    @GetMapping("/dashboard/vehicles")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getVehicles() {
        User user = getCurrentUser();
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("error", "User not authenticated"));
        }

        try {
            List<Vehicle> vehicles = vehicleRepository.findByUser(user);
            
            Map<String, Object> response = new HashMap<>();
            response.put("vehicles", vehicles);
            response.put("count", vehicles.size());
            response.put("lastUpdated", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "Failed to load vehicles"));
        }
    }

    /**
     * API endpoint for dashboard insights and recommendations
     */
    @GetMapping("/dashboard/insights")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getDashboardInsights() {
        User user = getCurrentUser();
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("error", "User not authenticated"));
        }

        try {
            Map<String, Object> insights = userDashboardService.getDashboardInsights(user);
            return ResponseEntity.ok(insights);
            
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "Failed to generate insights"));
        }
    }

    /**
     * API endpoint for user activity summary
     */
    @GetMapping("/dashboard/activity-summary")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getActivitySummary() {
        User user = getCurrentUser();
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("error", "User not authenticated"));
        }

        try {
            // Get 30-day activity summary by default
            Map<String, Object> summary = userDashboardService.getUserActivitySummary(user, 30);
            return ResponseEntity.ok(summary);
            
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "Failed to generate activity summary"));
        }
    }

    /**
     * API endpoint for comprehensive dashboard statistics using service
     */
    @GetMapping("/dashboard/comprehensive-stats")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getComprehensiveStats() {
        User user = getCurrentUser();
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("error", "User not authenticated"));
        }

        try {
            Map<String, Object> stats = userDashboardService.generateDashboardStatistics(user);
            return ResponseEntity.ok(stats);
            
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "Failed to generate comprehensive statistics"));
        }
    }

    /**
     * Generate and download payment receipt
     */
    @GetMapping("/dashboard/receipt/{transactionId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getPaymentReceipt(@PathVariable Long transactionId) {
        User user = getCurrentUser();
        if (user == null) {
            System.out.println("Receipt request failed: User not authenticated");
            return ResponseEntity.status(401).body(Map.of("error", "User not authenticated", "isValid", false));
        }

        System.out.println("Receipt request for transaction: " + transactionId + " by user: " + user.getUsername());
        
        try {
            Map<String, Object> receipt = userDashboardService.generatePaymentReceipt(user, transactionId);
            System.out.println("Receipt generated successfully for transaction: " + transactionId);
            return ResponseEntity.ok(receipt);
            
        } catch (Exception e) {
            System.out.println("Failed to generate receipt: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of(
                "error", "Failed to generate receipt: " + e.getMessage(),
                "isValid", false
            ));
        }
    }
    
    /**
     * Test endpoint to list user transactions for debugging
     */
    @GetMapping("/dashboard/test-transactions")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> testTransactions() {
        User user = getCurrentUser();
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("error", "User not authenticated"));
        }
        
        try {
            List<Transaction> transactions = transactionService.getTransactionHistoryByUser(user);
            Map<String, Object> response = new HashMap<>();
            response.put("user", user.getUsername());
            response.put("transactionCount", transactions.size());
            response.put("transactions", transactions.stream().map(t -> Map.of(
                "id", t.getId(),
                "amount", t.getAmount(),
                "status", t.getPaymentStatus(),
                "date", t.getTransactionTime()
            )).toList());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Show user's total trips page
     */
    @GetMapping("/total-trips")
    public String showTotalTrips(Model model) {
        User user = getCurrentUser();
        if (user == null) {
            return "redirect:/login";
        }
        
        try {
            // Get user basic information
            model.addAttribute("fullName", user.getFullName() != null ? user.getFullName() : user.getUsername());
            model.addAttribute("username", user.getUsername());
            model.addAttribute("email", user.getEmail());
            
            // Get total trips count
            Long totalTrips = transactionService.getTransactionCountByUser(user);
            model.addAttribute("totalTrips", totalTrips);
            
            return "user/total-trips";
            
        } catch (Exception e) {
            System.out.println("Error loading total trips page: " + e.getMessage());
            e.printStackTrace();
            model.addAttribute("error", "Failed to load total trips data");
            return "user/total-trips";
        }
    }
    
    /**
     * API endpoint for user's transaction history (for total trips page)
     * Returns transactions in format expected by the total trips page
     * @param refresh Optional parameter to force refresh from database
     */
    @GetMapping("/total-trips/transactions")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getUserTransactionsForTotalTrips(
            @RequestParam(value = "refresh", required = false, defaultValue = "false") boolean refresh) {
        User user = getCurrentUser();
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("error", "User not authenticated"));
        }

        try {
            List<Transaction> transactions = transactionService.getTransactionHistoryByUser(user);
            
            // Convert to the format expected by the frontend
            List<Map<String, Object>> formattedTransactions = transactions.stream().map(t -> {
                Map<String, Object> transactionData = new HashMap<>();
                transactionData.put("id", t.getId());
                transactionData.put("vehicleNumber", t.getVehicle() != null ? t.getVehicle().getLicensePlate() : "N/A");
                transactionData.put("tollPlazaName", t.getTollPlaza() != null ? t.getTollPlaza().getName() : "N/A");
                transactionData.put("vehicleType", t.getVehicle() != null ? t.getVehicle().getVehicleType() : "N/A");
                transactionData.put("transactionDate", t.getTransactionTime());
                transactionData.put("amount", t.getAmount());
                transactionData.put("transactionStatus", t.getPaymentStatus().toString());
                return transactionData;
            }).collect(Collectors.toList());
            
            Map<String, Object> response = new HashMap<>();
            response.put("transactions", formattedTransactions);
            response.put("count", formattedTransactions.size());
            response.put("user", user.getFullName() != null ? user.getFullName() : user.getUsername());
            response.put("lastUpdated", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            System.out.println("Error loading user transactions for total trips: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("error", "Failed to load transaction history: " + e.getMessage()));
        }
    }
    
    /**
     * API endpoint for user's transaction statistics (for total trips page)
     */
    @GetMapping("/total-trips/statistics")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getUserTransactionStatistics() {
        User user = getCurrentUser();
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("error", "User not authenticated"));
        }

        try {
            List<Transaction> transactions = transactionService.getTransactionHistoryByUser(user);
            
            long totalTransactions = transactions.size();
            BigDecimal totalAmount = transactions.stream()
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal averageAmount = totalTransactions > 0 ? 
                totalAmount.divide(BigDecimal.valueOf(totalTransactions), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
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
            System.out.println("Error generating user transaction statistics: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("error", "Failed to generate statistics: " + e.getMessage()));
        }
    }
    
    // ================== PROFILE MANAGEMENT ENDPOINTS ==================
    
    /**
     * Get current user's profile information
     */
    @GetMapping("/profile/data")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getUserProfile() {
        try {
            ProfileDTO profile = userProfileService.getCurrentUserProfile();
            Map<String, Object> response = new HashMap<>();
            response.put("profile", profile);
            response.put("success", true);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of(
                "error", "Failed to load profile: " + e.getMessage(),
                "success", false
            ));
        }
    }
    
    /**
     * Update current user's profile information
     */
    @PostMapping("/profile/update-data")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateProfile(@Valid @RequestBody ProfileUpdateDTO profileUpdateDTO) {
        try {
            // Check if email is already taken by another user
            if (userProfileService.isEmailTakenByAnotherUser(profileUpdateDTO.getEmail())) {
                return ResponseEntity.badRequest().body(Map.of(
                    "error", "Email address is already in use by another account",
                    "success", false
                ));
            }
            
            ProfileDTO updatedProfile = userProfileService.updateProfile(profileUpdateDTO);
            Map<String, Object> response = new HashMap<>();
            response.put("profile", updatedProfile);
            response.put("success", true);
            response.put("message", "Profile updated successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of(
                "error", "Failed to update profile: " + e.getMessage(),
                "success", false
            ));
        }
    }
    
    /**
     * Upload profile photo
     */
    @PostMapping("/profile/upload-photo")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> uploadProfilePhoto(@RequestParam("photo") MultipartFile file) {
        try {
            ProfileDTO updatedProfile = userProfileService.uploadProfilePhoto(file);
            Map<String, Object> response = new HashMap<>();
            response.put("profile", updatedProfile);
            response.put("success", true);
            response.put("message", "Profile photo uploaded successfully");
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "error", e.getMessage(),
                "success", false
            ));
        } catch (IOException e) {
            return ResponseEntity.status(500).body(Map.of(
                "error", "Failed to upload photo: " + e.getMessage(),
                "success", false
            ));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of(
                "error", "Unexpected error: " + e.getMessage(),
                "success", false
            ));
        }
    }
    
    /**
     * Delete profile photo
     */
    @DeleteMapping("/profile/photo")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> deleteProfilePhoto() {
        try {
            ProfileDTO updatedProfile = userProfileService.deleteProfilePhoto();
            Map<String, Object> response = new HashMap<>();
            response.put("profile", updatedProfile);
            response.put("success", true);
            response.put("message", "Profile photo deleted successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of(
                "error", "Failed to delete photo: " + e.getMessage(),
                "success", false
            ));
        }
    }
    
    /**
     * Deactivate user account
     */
    @PostMapping("/profile/deactivate")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> deactivateAccount() {
        try {
            userProfileService.deactivateAccount();
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Account deactivated successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of(
                "error", "Failed to deactivate account: " + e.getMessage(),
                "success", false
            ));
        }
    }
    
    /**
     * Health check endpoint for dashboard
     */
    @GetMapping("/dashboard/health")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> dashboardHealth() {
        User user = getCurrentUser();
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("status", "unauthorized"));
        }

        Map<String, Object> health = new HashMap<>();
        health.put("status", "healthy");
        health.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        health.put("user", user.getUsername());
        health.put("serviceAvailable", userDashboardService != null);
        
        return ResponseEntity.ok(health);
    }

    /**
     * Helper method to get current authenticated user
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
     * Helper method to add dashboard statistics to the model
     */
    private void addDashboardStatistics(Model model, User user) {
        try {
            List<Transaction> allTransactions = transactionService.getTransactionHistoryByUser(user);
            List<Vehicle> vehicles = vehicleRepository.findByUser(user);
            
            // Calculate statistics (COMPLETED transactions only)
            long totalTrips = allTransactions.stream()
                .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED)
                .count();
            
            // Calculate monthly spending (current month only - COMPLETED transactions only)
            BigDecimal monthlySpending = allTransactions.stream()
                .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED && 
                           t.getTransactionTime().getMonth() == LocalDateTime.now().getMonth() && 
                           t.getTransactionTime().getYear() == LocalDateTime.now().getYear())
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            
            BigDecimal totalSpending = allTransactions.stream()
                .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            
            
            // Add statistics to model
            model.addAttribute("totalTrips", totalTrips);
            model.addAttribute("totalVehicles", vehicles.size());
            model.addAttribute("monthlySpending", monthlySpending);
            model.addAttribute("totalSpending", totalSpending);
            model.addAttribute("lastUpdated", LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm")));
            
        } catch (Exception e) {
            // Add default values if calculation fails
            model.addAttribute("totalTrips", 0);
            model.addAttribute("totalVehicles", 0);
            model.addAttribute("monthlySpending", BigDecimal.ZERO);
            model.addAttribute("totalSpending", BigDecimal.ZERO);
            model.addAttribute("lastUpdated", LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm")));
        }
    }
}
