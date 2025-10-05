package com.example.toll_plaza_system.controller;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.entity.Vehicle;
import com.example.toll_plaza_system.repository.UserRepository;
import com.example.toll_plaza_system.repository.VehicleRepository;
import com.example.toll_plaza_system.service.TransactionService;
import com.example.toll_plaza_system.service.userdashboard.UserDashboardService;

@Controller
public class DashboardController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private TransactionService transactionService;
    
    @Autowired(required = false)
    private UserDashboardService userDashboardService;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        try {
            // Get the authenticated user
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
                return "redirect:/login?error=session_expired";
            }
            
            String username = auth.getName();
            User user = userRepository.findByUsername(username).orElse(null);
            
            if (user == null) {
                // User not found, redirect to login
                return "redirect:/login?error=user_not_found";
            }
    
            // Get user data
            List<Vehicle> vehicles = vehicleRepository.findByUser(user);
            System.out.println("DEBUG - Dashboard loading for user: " + username + " (ID: " + user.getId() + ")");
            System.out.println("DEBUG - Found " + vehicles.size() + " vehicles for user");
            for (Vehicle v : vehicles) {
                System.out.println("DEBUG - Vehicle: " + v.getLicensePlate() + " (" + v.getVehicleType() + ")");
            }
            List<Transaction> recentTransactions = transactionService.getRecentTransactionsByUser(user, 10);
            List<Transaction> allTransactions = transactionService.getTransactionHistoryByUser(user);
            BigDecimal walletBalance = user.getWalletBalance() != null ? user.getWalletBalance() : BigDecimal.ZERO;
            
            // Calculate basic statistics (COMPLETED transactions only)
            List<Transaction> completedTransactions = allTransactions.stream()
                .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED)
                .collect(java.util.stream.Collectors.toList());
            long totalTrips = completedTransactions.size();
            BigDecimal totalSpending = completedTransactions.stream()
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal monthlySpending = calculateMonthlySpending(allTransactions);
            
            // Add all attributes to model
            model.addAttribute("user", user);
            model.addAttribute("username", user.getUsername());
            model.addAttribute("email", user.getEmail());
            model.addAttribute("fullName", user.getFullName() != null ? user.getFullName() : user.getUsername());
            model.addAttribute("walletBalance", walletBalance);
            model.addAttribute("vehicles", vehicles);
            model.addAttribute("recent", recentTransactions.size() > 5 ? recentTransactions.subList(0, 5) : recentTransactions);
            model.addAttribute("allTransactions", recentTransactions);
            
            // Add calculated statistics
            model.addAttribute("totalTrips", totalTrips);
            model.addAttribute("totalSpending", totalSpending);
            model.addAttribute("monthlySpending", monthlySpending);
            model.addAttribute("averageTripCost", totalTrips > 0 ? totalSpending.divide(BigDecimal.valueOf(totalTrips), 2, BigDecimal.ROUND_HALF_UP) : BigDecimal.ZERO);
            
            // Add dashboard insights if service is available
            if (userDashboardService != null) {
                try {
                    Map<String, Object> dashboardStats = userDashboardService.generateDashboardStatistics(user);
                    model.addAttribute("dashboardStats", dashboardStats);
                } catch (Exception e) {
                    // Log error but don't break the dashboard
                    System.err.println("Error generating dashboard statistics: " + e.getMessage());
                }
            }
            
            // Add current time for display
            model.addAttribute("currentTime", LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy 'at' h:mm a")));
            
            // Check for low balance warning
            model.addAttribute("lowBalance", walletBalance.compareTo(new BigDecimal("50")) < 0);
            
            return "user/dashboard";
            
        } catch (Exception e) {
            // Log the error and redirect to a safe page
            System.err.println("Error loading dashboard: " + e.getMessage());
            e.printStackTrace();
            return "redirect:/login?error=dashboard_error";
        }
    }
    
    private BigDecimal calculateMonthlySpending(List<Transaction> transactions) {
        LocalDateTime monthStart = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
        return transactions.stream()
            .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED &&
                       t.getTransactionTime() != null && t.getTransactionTime().isAfter(monthStart))
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    
    @GetMapping("/dashboard-simple")
    public String dashboardSimple(Model model) {
        // Get the authenticated user
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            return "redirect:/?login=true";
        }
        
        String username = auth.getName();
        User user = userRepository.findByUsername(username).orElse(null);
        
        if (user == null) {
            // User not found, redirect to login
            return "redirect:/?login=true";
        }

        List<Vehicle> vehicles = vehicleRepository.findByUser(user);
        BigDecimal wallet = user.getWalletBalance() != null ? user.getWalletBalance() : BigDecimal.ZERO;

        model.addAttribute("username", user.getUsername());
        model.addAttribute("email", user.getEmail());
        model.addAttribute("walletBalance", wallet);
        model.addAttribute("vehicles", vehicles);
        model.addAttribute("recent", transactionService.getRecentTransactionsByUser(user, 5));
        return "user/dashboard-simple";
    }
}


