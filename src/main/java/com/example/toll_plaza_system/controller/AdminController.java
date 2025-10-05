package com.example.toll_plaza_system.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.example.toll_plaza_system.dto.AdminTransactionDTO;
import com.example.toll_plaza_system.entity.TollPlaza;
import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.repository.TollPlazaRepository;
import com.example.toll_plaza_system.repository.TransactionRepository;
import com.example.toll_plaza_system.repository.UserRepository;
import com.example.toll_plaza_system.repository.UserSessionRepository;
import com.example.toll_plaza_system.repository.VehicleRepository;
import com.example.toll_plaza_system.service.AdminTransactionService;
import com.example.toll_plaza_system.service.TransactionService;
import com.example.toll_plaza_system.service.TollRateService;
import com.tollplaza.management.entity.Administrator;
import com.tollplaza.management.service.AdministratorService;

@Controller
@RequestMapping("/admin")
@CrossOrigin(origins = "*")
public class AdminController {

    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private TollPlazaRepository tollPlazaRepository;
    
    @Autowired
    private TransactionRepository transactionRepository;
    
    @Autowired
    private VehicleRepository vehicleRepository;
    
    @Autowired
    private TransactionService transactionService;
    
    @Autowired
    private AdminTransactionService adminTransactionService;
    
    @Autowired
    private UserSessionRepository userSessionRepository;
    
    @Autowired
    private AdministratorService administratorService;
    
    @Autowired
    private TollRateService tollRateService;

    @GetMapping({"", "/dashboard"})
    public String adminDashboard(Model model) {
        // Get dashboard statistics
        long totalUsers = userRepository.count();
        long totalPlazas = tollPlazaRepository.count();
        long totalVehicles = vehicleRepository.count();
        // Show count of original user transactions only
        long totalTransactions = transactionService.countOriginalUserTransactions();
        
        // Calculate today's revenue from actual transactions
        BigDecimal todayRevenue = calculateTodayRevenue();
        
        // Add to model
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("totalPlazas", totalPlazas);
        model.addAttribute("totalVehicles", totalVehicles);
        model.addAttribute("totalTransactions", totalTransactions);
        model.addAttribute("todayRevenue", todayRevenue);
        model.addAttribute("currentTime", LocalDateTime.now());
        
        return "admin/dashboard";
    }
    
    @GetMapping("/api/stats")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();
        
        stats.put("totalUsers", userRepository.count());
        stats.put("totalPlazas", tollPlazaRepository.count());
        stats.put("totalVehicles", vehicleRepository.count());
        // Show count of original user transactions only
        stats.put("totalTransactions", transactionService.countOriginalUserTransactions());
        stats.put("todayRevenue", calculateTodayRevenue());
        stats.put("vehiclesToday", calculateVehiclesToday());
        stats.put("timestamp", LocalDateTime.now());
        
        return ResponseEntity.ok(stats);
    }
    
    @GetMapping("/login")
    public String adminLogin() {
        return "admin/login";
    }
    
    @PostMapping("/api/authenticate")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> authenticateAdmin(@RequestBody Map<String, String> loginRequest) {
        String email = loginRequest.get("email");
        String password = loginRequest.get("password");
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            Optional<Administrator> adminOpt = administratorService.authenticate(email, password);
            
            if (adminOpt.isPresent()) {
                Administrator admin = adminOpt.get();
                response.put("success", true);
                response.put("message", "Authentication successful");
                response.put("admin", Map.of(
                    "id", admin.getAdminId(),
                    "name", admin.getName(),
                    "email", admin.getEmail(),
                    "isActive", admin.getIsActive()
                ));
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "Invalid email or password");
                return ResponseEntity.status(401).body(response);
            }
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Authentication error: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    @GetMapping("/api/admin-info")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getAdminInfo(@RequestParam String email) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            Optional<Administrator> adminOpt = administratorService.findByEmail(email);
            
            if (adminOpt.isPresent()) {
                Administrator admin = adminOpt.get();
                response.put("success", true);
                response.put("admin", Map.of(
                    "id", admin.getAdminId(),
                    "name", admin.getName(),
                    "email", admin.getEmail(),
                    "phoneNumber", admin.getPhoneNumber() != null ? admin.getPhoneNumber() : "N/A",
                    "isActive", admin.getIsActive(),
                    "createdAt", admin.getCreatedAt().toString()
                ));
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "Admin not found");
                return ResponseEntity.status(404).body(response);
            }
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error retrieving admin info: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    @GetMapping("/plazas")
    public String adminPlazas(Model model) {
        model.addAttribute("plazas", tollPlazaRepository.findAll());
        return "admin/plazas";
    }
    
    @GetMapping("/users")
    public String adminUsers(Model model) {
        System.out.println("AdminController.adminUsers() called - showing all users for admin");
        
        // Get ALL users with roles eagerly loaded (optimized query)
        List<User> allUsers = userRepository.findAllWithRolesForAdmin();
        
        // Add session information for each user (optional - can be removed if not needed)
        for (User user : allUsers) {
            // Check if user has logged in at least once
            boolean hasLoggedIn = userSessionRepository.countByUserAndIsActiveTrue(user) > 0 ||
                                 !userSessionRepository.findByUserAndIsActiveTrueOrderByLoginTimeDesc(user).isEmpty() ||
                                 userSessionRepository.findAll().stream()
                                     .anyMatch(session -> session.getUser().getId().equals(user.getId()));
            
            // Log session information
            System.out.println("User " + user.getUsername() + " has logged in: " + hasLoggedIn + 
                             ", roles: " + user.getRoles().size() + 
                             ", wallet: " + user.getWalletBalance());
        }
        
        // Add user statistics
        long activeUsers = userRepository.countActiveUsers();
        long inactiveUsers = userRepository.countInactiveUsers();
        
        System.out.println("Found " + allUsers.size() + " total users (" + activeUsers + " active, " + inactiveUsers + " inactive)");
        
        model.addAttribute("users", allUsers);
        model.addAttribute("totalUsers", allUsers.size());
        model.addAttribute("activeUsers", activeUsers);
        model.addAttribute("inactiveUsers", inactiveUsers);
        return "admin/users";
    }
    
    @GetMapping("/transactions")
    public String adminTransactions(Model model) {
        System.out.println("AdminController.adminTransactions() called - loading all user transactions with detailed info");
        
        // Get all user transactions with complete details
        List<Transaction> allTransactions = transactionService.findOriginalUserTransactions();
        
        // Group transactions by status for statistics
        Map<String, Long> statusCounts = allTransactions.stream()
            .collect(java.util.stream.Collectors.groupingBy(
                transaction -> transaction.getPaymentStatus().toString(),
                java.util.stream.Collectors.counting()
            ));
        
        // Calculate total amounts by status
        Map<String, BigDecimal> statusAmounts = allTransactions.stream()
            .collect(java.util.stream.Collectors.groupingBy(
                transaction -> transaction.getPaymentStatus().toString(),
                java.util.stream.Collectors.reducing(
                    BigDecimal.ZERO,
                    Transaction::getAmount,
                    BigDecimal::add
                )
            ));
        
        System.out.println("Found " + allTransactions.size() + " total user transactions");
        System.out.println("Status breakdown: " + statusCounts);
        
        model.addAttribute("transactions", allTransactions);
        model.addAttribute("totalTransactions", allTransactions.size());
        model.addAttribute("statusCounts", statusCounts);
        model.addAttribute("statusAmounts", statusAmounts);
        model.addAttribute("completedCount", statusCounts.getOrDefault("COMPLETED", 0L));
        model.addAttribute("failedCount", statusCounts.getOrDefault("FAILED", 0L));
        model.addAttribute("pendingCount", statusCounts.getOrDefault("PENDING", 0L));
        model.addAttribute("refundedCount", statusCounts.getOrDefault("REFUNDED", 0L));
        
        return "admin/transactions";
    }
    
    @GetMapping("/toll-plaza-management")
    public String tollPlazaManagement(Model model) {
        System.out.println("AdminController.tollPlazaManagement() called - loading toll plaza management data");
        
        // Get all user transactions with complete details
        List<Transaction> allTransactions = transactionService.findOriginalUserTransactions();
        
        // Group transactions by status for statistics
        Map<String, Long> statusCounts = allTransactions.stream()
            .collect(java.util.stream.Collectors.groupingBy(
                transaction -> transaction.getPaymentStatus().toString(),
                java.util.stream.Collectors.counting()
            ));
        
        System.out.println("Found " + allTransactions.size() + " total user transactions for toll plaza management");
        
        model.addAttribute("transactions", allTransactions);
        model.addAttribute("totalTransactions", allTransactions.size());
        model.addAttribute("statusCounts", statusCounts);
        model.addAttribute("completedCount", statusCounts.getOrDefault("COMPLETED", 0L));
        model.addAttribute("failedCount", statusCounts.getOrDefault("FAILED", 0L));
        model.addAttribute("pendingCount", statusCounts.getOrDefault("PENDING", 0L));
        model.addAttribute("refundedCount", statusCounts.getOrDefault("REFUNDED", 0L));
        
        return "admin/toll-plaza-management";
    }
    
    @GetMapping("/rates")
    public String adminRates(Model model) {
        System.out.println("AdminController.adminRates() called - loading toll rates for admin management");
        
        try {
            // Get all toll rates with plaza information
            List<com.example.toll_plaza_system.entity.TollRate> allTollRates = tollRateService.getAllTollRates();
            
            // Get all plazas for dropdown/reference
            List<TollPlaza> allPlazas = tollPlazaRepository.findAll();
            
            // Group rates by plaza for better display
            Map<String, List<com.example.toll_plaza_system.entity.TollRate>> ratesByPlaza = allTollRates.stream()
                .filter(rate -> rate.getTollPlaza() != null)
                .collect(java.util.stream.Collectors.groupingBy(
                    rate -> rate.getTollPlaza().getName()
                ));
            
            // Get statistics from service
            Map<String, Object> statistics = tollRateService.getTollRateStatistics();
            
            // Get supported vehicle types
            List<String> vehicleTypes = tollRateService.getSupportedVehicleTypes();
            
            System.out.println("Found " + statistics.get("totalRates") + " toll rates (" + statistics.get("activeRates") + " active, " + statistics.get("inactiveRates") + " inactive)");
            System.out.println("Rates grouped by " + ratesByPlaza.size() + " plazas");
            
            model.addAttribute("tollRates", allTollRates);
            model.addAttribute("ratesByPlaza", ratesByPlaza);
            model.addAttribute("allPlazas", allPlazas);
            model.addAttribute("vehicleTypes", vehicleTypes);
            model.addAttribute("statistics", statistics);
            model.addAttribute("totalRates", statistics.get("totalRates"));
            model.addAttribute("activeRates", statistics.get("activeRates"));
            model.addAttribute("inactiveRates", statistics.get("inactiveRates"));
            model.addAttribute("currentTime", LocalDateTime.now());
            
            return "admin/rates";
        } catch (Exception e) {
            System.err.println("Error loading toll rates: " + e.getMessage());
            model.addAttribute("errorMessage", "Error loading toll rates: " + e.getMessage());
            model.addAttribute("tollRates", new ArrayList<>());
            model.addAttribute("ratesByPlaza", new HashMap<>());
            model.addAttribute("allPlazas", new ArrayList<>());
            model.addAttribute("vehicleTypes", new ArrayList<>());
            model.addAttribute("totalRates", 0L);
            model.addAttribute("activeRates", 0L);
            model.addAttribute("inactiveRates", 0L);
            return "admin/rates";
        }
    }
    
    // =================== TOLL RATES CRUD ENDPOINTS ===================
    
    @PostMapping("/rates/create")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> createTollRate(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            Long plazaId = Long.valueOf(request.get("plazaId").toString());
            String vehicleType = request.get("vehicleType").toString();
            BigDecimal rate = new BigDecimal(request.get("rate").toString());
            String description = request.get("description") != null ? request.get("description").toString() : "";
            
            com.example.toll_plaza_system.entity.TollRate newRate = tollRateService.createTollRate(plazaId, vehicleType, rate, description);
            
            response.put("success", true);
            response.put("message", "Toll rate created successfully");
            response.put("tollRate", newRate);
            
            System.out.println("Created new toll rate: " + vehicleType + " at plaza " + plazaId + " for ₹" + rate);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("Error creating toll rate: " + e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    @PutMapping("/rates/{rateId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateTollRate(@PathVariable Long rateId, @RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            BigDecimal newRate = request.get("rate") != null ? new BigDecimal(request.get("rate").toString()) : null;
            String description = request.get("description") != null ? request.get("description").toString() : null;
            Boolean isActive = request.get("isActive") != null ? Boolean.valueOf(request.get("isActive").toString()) : null;
            
            com.example.toll_plaza_system.entity.TollRate updatedRate = tollRateService.updateTollRate(rateId, newRate, description, isActive);
            
            response.put("success", true);
            response.put("message", "Toll rate updated successfully");
            response.put("tollRate", updatedRate);
            
            System.out.println("Updated toll rate ID: " + rateId + ", new rate: " + newRate + ", active: " + isActive);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("Error updating toll rate: " + e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    @PostMapping("/rates/{rateId}/toggle")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> toggleTollRateStatus(@PathVariable Long rateId) {
        Map<String, Object> response = new HashMap<>();
        try {
            com.example.toll_plaza_system.entity.TollRate toggledRate = tollRateService.toggleTollRateStatus(rateId);
            
            response.put("success", true);
            response.put("message", "Toll rate status toggled successfully");
            response.put("tollRate", toggledRate);
            response.put("isActive", toggledRate.getIsActive());
            
            System.out.println("Toggled toll rate ID: " + rateId + ", now active: " + toggledRate.getIsActive());
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("Error toggling toll rate status: " + e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    @DeleteMapping("/rates/{rateId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> deleteTollRate(@PathVariable Long rateId) {
        Map<String, Object> response = new HashMap<>();
        try {
            tollRateService.deleteTollRate(rateId);
            
            response.put("success", true);
            response.put("message", "Toll rate deleted successfully");
            
            System.out.println("Deleted toll rate ID: " + rateId);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("Error deleting toll rate: " + e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    @PostMapping("/rates/bulk-update")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> bulkUpdateRates(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            @SuppressWarnings("unchecked")
            List<Integer> rateIdInts = (List<Integer>) request.get("rateIds");
            List<Long> rateIds = rateIdInts.stream().map(Long::valueOf).collect(java.util.stream.Collectors.toList());
            BigDecimal newRate = new BigDecimal(request.get("rate").toString());
            
            tollRateService.bulkUpdateRates(rateIds, newRate);
            
            response.put("success", true);
            response.put("message", "Bulk update completed successfully for " + rateIds.size() + " toll rates");
            
            System.out.println("Bulk updated " + rateIds.size() + " toll rates to ₹" + newRate);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("Error in bulk update: " + e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    @PostMapping("/rates/bulk-toggle")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> bulkToggleStatus(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            @SuppressWarnings("unchecked")
            List<Integer> rateIdInts = (List<Integer>) request.get("rateIds");
            List<Long> rateIds = rateIdInts.stream().map(Long::valueOf).collect(java.util.stream.Collectors.toList());
            Boolean isActive = Boolean.valueOf(request.get("isActive").toString());
            
            tollRateService.bulkToggleStatus(rateIds, isActive);
            
            response.put("success", true);
            response.put("message", "Bulk status update completed for " + rateIds.size() + " toll rates");
            
            System.out.println("Bulk toggled " + rateIds.size() + " toll rates to active: " + isActive);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("Error in bulk toggle: " + e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    @GetMapping("/api/rates")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getAllTollRatesAPI() {
        try {
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("tollRates", tollRateService.getAllTollRates());
            response.put("statistics", tollRateService.getTollRateStatistics());
            response.put("vehicleTypes", tollRateService.getSupportedVehicleTypes());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    @GetMapping("/api/rates/plaza/{plazaId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getTollRatesByPlaza(@PathVariable Long plazaId) {
        try {
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("tollRates", tollRateService.getTollRatesByPlaza(plazaId));
            response.put("activeTollRates", tollRateService.getActiveTollRatesByPlaza(plazaId));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    // =================== NEW API ENDPOINTS FOR DASHBOARD ===================
    
    /**
     * API endpoint to get all toll plazas for the dashboard
     */
    @GetMapping("/api/plazas")
    @ResponseBody
    public ResponseEntity<List<TollPlaza>> getAllTollPlazas() {
        try {
            List<TollPlaza> plazas = tollPlazaRepository.findAll();
            return ResponseEntity.ok(plazas);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * API endpoint to create a new toll plaza
     */
    @PostMapping("/api/plazas")
    @ResponseBody
    public ResponseEntity<TollPlaza> createTollPlaza(@RequestBody Map<String, Object> plazaData) {
        try {
            TollPlaza plaza = new TollPlaza(
                (String) plazaData.get("name"),
                (String) plazaData.get("location"),
                (String) plazaData.get("highway")
            );
            
            // Set the state
            if (plazaData.get("state") != null) {
                plaza.setState((String) plazaData.get("state"));
            }
            
            // Set the rate
            if (plazaData.get("rate") != null) {
                plaza.setRate(new BigDecimal(plazaData.get("rate").toString()));
            }
            
            // Set active status (default to true if not specified)
            Boolean isActive = (Boolean) plazaData.getOrDefault("isActive", true);
            plaza.setIsActive(isActive);
            
            TollPlaza savedPlaza = tollPlazaRepository.save(plaza);
            return ResponseEntity.ok(savedPlaza);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @PutMapping("/api/plazas/{id}")
    @ResponseBody
    public ResponseEntity<TollPlaza> updateTollPlaza(@PathVariable Long id, @RequestBody Map<String, Object> plazaData) {
        try {
            Optional<TollPlaza> opt = tollPlazaRepository.findById(id);
            if (opt.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            TollPlaza plaza = opt.get();
            if (plazaData.get("name") != null) plaza.setName(((String) plazaData.get("name")).trim());
            if (plazaData.get("location") != null) plaza.setLocation(((String) plazaData.get("location")).trim());
            if (plazaData.get("highway") != null) plaza.setHighway(((String) plazaData.get("highway")).trim());
            if (plazaData.get("state") != null) plaza.setState(((String) plazaData.get("state")).trim());
            if (plazaData.get("rate") != null) plaza.setRate(new BigDecimal(plazaData.get("rate").toString()));
            if (plazaData.get("isActive") != null) plaza.setIsActive(Boolean.valueOf(plazaData.get("isActive").toString()));
            TollPlaza saved = tollPlazaRepository.save(plaza);
            return ResponseEntity.ok(saved);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @DeleteMapping("/api/plazas/{id}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> deleteTollPlaza(@PathVariable Long id) {
        Map<String, Object> resp = new HashMap<>();
        try {
            if (!tollPlazaRepository.existsById(id)) {
                return ResponseEntity.notFound().build();
            }
            try {
                tollPlazaRepository.deleteById(id);
                resp.put("success", true);
                resp.put("message", "Toll plaza deleted successfully");
                return ResponseEntity.ok(resp);
            } catch (org.springframework.dao.DataIntegrityViolationException ex) {
                resp.put("success", false);
                resp.put("message", "Cannot delete plaza because it is referenced by other records (e.g., transactions or rates). Consider deactivating instead.");
                return ResponseEntity.status(409).body(resp);
            }
        } catch (Exception e) {
            resp.put("success", false);
            resp.put("message", "Error deleting toll plaza: " + e.getMessage());
            return ResponseEntity.internalServerError().body(resp);
        }
    }
    
    /**
     * API endpoint to get all users for the dashboard with roles
     */
    @GetMapping("/api/users")
    @ResponseBody
    public ResponseEntity<List<User>> getAllUsers() {
        try {
            System.out.println("AdminController.getAllUsers() API called - fetching users with roles");
            List<User> users = userRepository.findAllWithRolesForAdmin();
            System.out.println("Found " + users.size() + " users for API response");
            return ResponseEntity.ok(users);
        } catch (Exception e) {
            System.err.println("Error fetching users for API: " + e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * API endpoint to get user statistics for the dashboard
     */
    @GetMapping("/api/users/stats")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getUserStats() {
        try {
            Map<String, Object> stats = new HashMap<>();
            stats.put("totalUsers", userRepository.count());
            stats.put("activeUsers", userRepository.countActiveUsers());
            stats.put("inactiveUsers", userRepository.countInactiveUsers());
            stats.put("timestamp", LocalDateTime.now());
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            System.err.println("Error fetching user stats: " + e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * API endpoint to get revenue details
     */
    @GetMapping("/api/revenue")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getRevenueDetails() {
        try {
            Map<String, Object> revenue = new HashMap<>();
            
            // Today's revenue
            BigDecimal todayRevenue = calculateTodayRevenue();
            revenue.put("todayRevenue", todayRevenue);
            
            // This month's revenue
            BigDecimal monthRevenue = calculateMonthRevenue();
            revenue.put("monthRevenue", monthRevenue);
            
            // Total all-time revenue
            BigDecimal totalRevenue = calculateTotalRevenue();
            revenue.put("totalRevenue", totalRevenue);
            
            // Recent transactions count
            long recentTransactions = transactionService.countOriginalUserTransactions();
            revenue.put("totalTransactions", recentTransactions);
            
            // Vehicles processed today
            long vehiclesToday = calculateVehiclesToday();
            revenue.put("vehiclesToday", vehiclesToday);
            
            revenue.put("lastUpdated", LocalDateTime.now());
            
            return ResponseEntity.ok(revenue);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * API endpoint to get recent transactions summary
     */
    @GetMapping("/api/transactions/recent")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getRecentTransactionsSummary() {
        try {
            Map<String, Object> result = new HashMap<>();
            
            // Count recent transactions (last hour) from real users only
            LocalDateTime lastHour = LocalDateTime.now().minusHours(1);
            
            // Get all original user transactions (not test data)
            List<Transaction> allRealTransactions = transactionService.findOriginalUserTransactions();
            
            // Filter for recent transactions from real users
            List<Transaction> recentTransactions = allRealTransactions.stream()
                .filter(t -> t.getTransactionTime() != null && t.getTransactionTime().isAfter(lastHour))
                .collect(java.util.stream.Collectors.toList());
            
            long completedCount = recentTransactions.stream()
                .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED)
                .count();
            
            result.put("completedTransactions", completedCount);
            result.put("totalRecentTransactions", recentTransactions.size());
            result.put("timestamp", LocalDateTime.now());
            result.put("success", true);
            
            System.out.println("Recent transactions summary: " + completedCount + " completed out of " + recentTransactions.size() + " total recent transactions");
            
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            System.err.println("Error getting recent transactions summary: " + e.getMessage());
            Map<String, Object> fallback = new HashMap<>();
            fallback.put("completedTransactions", 0);
            fallback.put("totalRecentTransactions", 0);
            fallback.put("timestamp", LocalDateTime.now());
            fallback.put("success", false);
            fallback.put("message", "No recent transaction data available");
            return ResponseEntity.ok(fallback);
        }
    }
    
    // =================== COMPREHENSIVE ADMIN TRANSACTION API ENDPOINTS ===================
    
    /**
     * API endpoint to get all user transactions with pagination and filtering
     */
    @GetMapping("/api/transactions")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getAllUserTransactions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long tollPlazaId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "transactionTime") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        try {
            System.out.println("AdminController.getAllUserTransactions() API called with parameters:");
            System.out.println("page=" + page + ", size=" + size + ", status=" + status + ", userId=" + userId + ", tollPlazaId=" + tollPlazaId);
            
            List<Transaction> allTransactions;
            
            if (status != null || userId != null || tollPlazaId != null || startDate != null || endDate != null) {
                // Apply filters
                allTransactions = getFilteredTransactions(status, userId, tollPlazaId, startDate, endDate);
            } else {
                // Get all original user transactions
                allTransactions = transactionService.findOriginalUserTransactions();
            }
            
            // Apply pagination
            int start = page * size;
            int end = Math.min(start + size, allTransactions.size());
            List<Transaction> paginatedTransactions = allTransactions.subList(start, end);
            
            // Prepare response
            Map<String, Object> response = new HashMap<>();
            response.put("transactions", paginatedTransactions);
            response.put("totalElements", allTransactions.size());
            response.put("totalPages", (int) Math.ceil((double) allTransactions.size() / size));
            response.put("currentPage", page);
            response.put("pageSize", size);
            response.put("hasNext", end < allTransactions.size());
            response.put("hasPrevious", page > 0);
            response.put("timestamp", LocalDateTime.now());
            
            System.out.println("Returning " + paginatedTransactions.size() + " transactions out of " + allTransactions.size() + " total");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("Error fetching user transactions: " + e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * API endpoint to get transactions by specific user
     */
    @GetMapping("/api/transactions/user/{userId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getTransactionsByUser(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            Optional<User> userOpt = userRepository.findById(userId);
            if (userOpt.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            
            User user = userOpt.get();
            List<Transaction> userTransactions = transactionService.getTransactionHistoryByUser(user);
            
            // Apply pagination
            int start = page * size;
            int end = Math.min(start + size, userTransactions.size());
            List<Transaction> paginatedTransactions = userTransactions.subList(start, end);
            
            Map<String, Object> response = new HashMap<>();
            response.put("user", Map.of(
                "id", user.getId(),
                "username", user.getUsername(),
                "fullName", user.getFullName() != null ? user.getFullName() : "",
                "email", user.getEmail()
            ));
            response.put("transactions", paginatedTransactions);
            response.put("totalTransactions", userTransactions.size());
            response.put("totalPages", (int) Math.ceil((double) userTransactions.size() / size));
            response.put("currentPage", page);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * API endpoint to get transactions by toll plaza
     */
    @GetMapping("/api/transactions/toll-plaza/{tollPlazaId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getTransactionsByTollPlaza(
            @PathVariable Long tollPlazaId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            Optional<TollPlaza> plazaOpt = tollPlazaRepository.findById(tollPlazaId);
            if (plazaOpt.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            
            TollPlaza tollPlaza = plazaOpt.get();
            List<Transaction> plazaTransactions = transactionService.getTransactionHistoryByTollPlaza(tollPlaza);
            
            // Apply pagination
            int start = page * size;
            int end = Math.min(start + size, plazaTransactions.size());
            List<Transaction> paginatedTransactions = plazaTransactions.subList(start, end);
            
            Map<String, Object> response = new HashMap<>();
            response.put("tollPlaza", Map.of(
                "id", tollPlaza.getId(),
                "name", tollPlaza.getName(),
                "location", tollPlaza.getLocation(),
                "highway", tollPlaza.getHighway() != null ? tollPlaza.getHighway() : ""
            ));
            response.put("transactions", paginatedTransactions);
            response.put("totalTransactions", plazaTransactions.size());
            response.put("totalPages", (int) Math.ceil((double) plazaTransactions.size() / size));
            response.put("currentPage", page);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * API endpoint to get transactions by status
     */
    @GetMapping("/api/transactions/status/{status}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getTransactionsByStatus(
            @PathVariable String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            Transaction.PaymentStatus paymentStatus = Transaction.PaymentStatus.valueOf(status.toUpperCase());
            List<Transaction> statusTransactions = transactionService.getTransactionsByPaymentStatus(paymentStatus);
            
            // Apply pagination
            int start = page * size;
            int end = Math.min(start + size, statusTransactions.size());
            List<Transaction> paginatedTransactions = statusTransactions.subList(start, end);
            
            Map<String, Object> response = new HashMap<>();
            response.put("status", status.toUpperCase());
            response.put("transactions", paginatedTransactions);
            response.put("totalTransactions", statusTransactions.size());
            response.put("totalPages", (int) Math.ceil((double) statusTransactions.size() / size));
            response.put("currentPage", page);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    /**
     * API endpoint to search transactions
     */
    @GetMapping("/api/transactions/search")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> searchTransactions(
            @RequestParam String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            List<Transaction> allTransactions = transactionService.findOriginalUserTransactions();
            
            // Simple search implementation - search in user names, vehicle numbers, transaction references
            List<Transaction> searchResults = allTransactions.stream()
                .filter(t -> {
                    String searchQuery = query.toLowerCase();
                    return (t.getUser() != null && 
                            (t.getUser().getUsername().toLowerCase().contains(searchQuery) ||
                             (t.getUser().getFullName() != null && t.getUser().getFullName().toLowerCase().contains(searchQuery)))) ||
                           (t.getVehicle() != null && t.getVehicle().getLicensePlate().toLowerCase().contains(searchQuery)) ||
                           (t.getTransactionReference() != null && t.getTransactionReference().toLowerCase().contains(searchQuery)) ||
                           (t.getPaymentGatewayTransactionId() != null && t.getPaymentGatewayTransactionId().toLowerCase().contains(searchQuery));
                })
                .collect(java.util.stream.Collectors.toList());
            
            // Apply pagination
            int start = page * size;
            int end = Math.min(start + size, searchResults.size());
            List<Transaction> paginatedResults = searchResults.subList(start, end);
            
            Map<String, Object> response = new HashMap<>();
            response.put("query", query);
            response.put("transactions", paginatedResults);
            response.put("totalResults", searchResults.size());
            response.put("totalPages", (int) Math.ceil((double) searchResults.size() / size));
            response.put("currentPage", page);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * API endpoint to get transaction details by ID
     */
    @GetMapping("/api/transactions/{transactionId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getTransactionDetails(@PathVariable Long transactionId) {
        try {
            Optional<Transaction> transactionOpt = transactionRepository.findById(transactionId);
            if (transactionOpt.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            
            Transaction transaction = transactionOpt.get();
            Map<String, Object> response = new HashMap<>();
            
            // Transaction details
            response.put("transaction", transaction);
            
            // User details
            if (transaction.getUser() != null) {
                response.put("user", Map.of(
                    "id", transaction.getUser().getId(),
                    "username", transaction.getUser().getUsername(),
                    "fullName", transaction.getUser().getFullName() != null ? transaction.getUser().getFullName() : "",
                    "email", transaction.getUser().getEmail(),
                    "walletBalance", transaction.getUser().getWalletBalance() != null ? transaction.getUser().getWalletBalance() : BigDecimal.ZERO
                ));
            }
            
            // Vehicle details
            if (transaction.getVehicle() != null) {
                response.put("vehicle", Map.of(
                    "id", transaction.getVehicle().getId(),
                    "licensePlate", transaction.getVehicle().getLicensePlate(),
                    "vehicleType", transaction.getVehicle().getVehicleType().toString(),
                    "make", transaction.getVehicle().getMake() != null ? transaction.getVehicle().getMake() : "",
                    "model", transaction.getVehicle().getModel() != null ? transaction.getVehicle().getModel() : ""
                ));
            }
            
            // Toll plaza details
            if (transaction.getTollPlaza() != null) {
                response.put("tollPlaza", Map.of(
                    "id", transaction.getTollPlaza().getId(),
                    "name", transaction.getTollPlaza().getName(),
                    "location", transaction.getTollPlaza().getLocation(),
                    "highway", transaction.getTollPlaza().getHighway() != null ? transaction.getTollPlaza().getHighway() : ""
                ));
            }
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * API endpoint to get transaction statistics for admin dashboard
     */
    @GetMapping("/api/transactions/statistics")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getTransactionStatistics(
            @RequestParam(required = false) String period) {
        try {
            Map<String, Object> stats = new HashMap<>();
            
            // Overall statistics
            List<Transaction> allTransactions = transactionService.findOriginalUserTransactions();
            Map<String, Long> statusCounts = allTransactions.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                    transaction -> transaction.getPaymentStatus().toString(),
                    java.util.stream.Collectors.counting()
                ));
            
            stats.put("totalTransactions", allTransactions.size());
            stats.put("statusBreakdown", statusCounts);
            stats.put("completedTransactions", statusCounts.getOrDefault("COMPLETED", 0L));
            stats.put("pendingTransactions", statusCounts.getOrDefault("PENDING", 0L));
            stats.put("failedTransactions", statusCounts.getOrDefault("FAILED", 0L));
            stats.put("refundedTransactions", statusCounts.getOrDefault("REFUNDED", 0L));
            
            // Revenue statistics
            BigDecimal totalRevenue = allTransactions.stream()
                .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            stats.put("totalRevenue", totalRevenue);
            stats.put("todayRevenue", calculateTodayRevenue());
            stats.put("monthRevenue", calculateMonthRevenue());
            
            // Top users by transaction count
            Map<String, Long> topUsers = allTransactions.stream()
                .filter(t -> t.getUser() != null)
                .collect(java.util.stream.Collectors.groupingBy(
                    transaction -> transaction.getUser().getUsername(),
                    java.util.stream.Collectors.counting()
                ))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(10)
                .collect(java.util.stream.Collectors.toMap(
                    Map.Entry::getKey,
                    Map.Entry::getValue,
                    (e1, e2) -> e1,
                    java.util.LinkedHashMap::new
                ));
            stats.put("topUsersByTransactions", topUsers);
            
            // Top toll plazas by transaction count
            Map<String, Long> topPlazas = allTransactions.stream()
                .filter(t -> t.getTollPlaza() != null)
                .collect(java.util.stream.Collectors.groupingBy(
                    transaction -> transaction.getTollPlaza().getName(),
                    java.util.stream.Collectors.counting()
                ))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(10)
                .collect(java.util.stream.Collectors.toMap(
                    Map.Entry::getKey,
                    Map.Entry::getValue,
                    (e1, e2) -> e1,
                    java.util.LinkedHashMap::new
                ));
            stats.put("topTollPlazasByTransactions", topPlazas);
            
            stats.put("timestamp", LocalDateTime.now());
            
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * API endpoint to get daily transaction trends
     */
    @GetMapping("/api/transactions/trends/daily")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getDailyTransactionTrends(
            @RequestParam(defaultValue = "7") int days) {
        try {
            Map<String, Object> trends = new HashMap<>();
            List<Map<String, Object>> dailyData = new ArrayList<>();
            
            LocalDate today = LocalDate.now();
            // Get all original user transactions (not test data)
            List<Transaction> allRealTransactions = transactionService.findOriginalUserTransactions();
            
            for (int i = days - 1; i >= 0; i--) {
                LocalDate date = today.minusDays(i);
                LocalDateTime startOfDay = date.atStartOfDay();
                LocalDateTime endOfDay = date.atTime(LocalTime.MAX);
                
                // Filter for the specific day from real transactions
                List<Transaction> dayTransactions = allRealTransactions.stream()
                    .filter(t -> t.getTransactionTime() != null && 
                            !t.getTransactionTime().isBefore(startOfDay) &&
                            !t.getTransactionTime().isAfter(endOfDay))
                    .collect(java.util.stream.Collectors.toList());
                
                long completed = dayTransactions.stream()
                    .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED)
                    .count();
                
                BigDecimal dayRevenue = dayTransactions.stream()
                    .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED)
                    .map(Transaction::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
                
                Map<String, Object> dayData = new HashMap<>();
                dayData.put("date", date.toString());
                dayData.put("totalTransactions", dayTransactions.size());
                dayData.put("completedTransactions", completed);
                dayData.put("revenue", dayRevenue);
                
                dailyData.add(dayData);
            }
            
            trends.put("dailyTrends", dailyData);
            trends.put("period", days + " days");
            trends.put("timestamp", LocalDateTime.now());
            
            return ResponseEntity.ok(trends);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * API endpoint to export transactions as CSV
     */
    @GetMapping("/api/transactions/export")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> exportTransactions(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        try {
            List<Transaction> transactions;
            
            if (status != null || startDate != null || endDate != null) {
                transactions = getFilteredTransactions(status, null, null, startDate, endDate);
            } else {
                transactions = transactionService.findOriginalUserTransactions();
            }
            
            // For now, return transaction count and summary - in a real app, you'd generate CSV
            Map<String, Object> exportInfo = new HashMap<>();
            exportInfo.put("totalTransactions", transactions.size());
            exportInfo.put("filterStatus", status);
            exportInfo.put("startDate", startDate);
            exportInfo.put("endDate", endDate);
            exportInfo.put("exportTime", LocalDateTime.now());
            exportInfo.put("downloadUrl", "/admin/api/transactions/download-csv"); // Future endpoint
            
            return ResponseEntity.ok(exportInfo);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
    
    // =================== ADVANCED FILTERING & DTO ENDPOINTS ===================
    
    /**
     * API endpoint to get transactions with DTO format (structured response)
     */
    @GetMapping("/api/transactions/dto")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getTransactionsDTO(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long tollPlazaId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        try {
            Map<String, Object> result;
            
            if (status != null || userId != null || tollPlazaId != null || startDate != null || endDate != null) {
                result = adminTransactionService.getFilteredAdminTransactions(page, size, status, userId, tollPlazaId, startDate, endDate);
            } else {
                result = adminTransactionService.getPaginatedAdminTransactions(page, size);
            }
            
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            System.err.println("Error fetching transaction DTOs: " + e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * API endpoint to filter transactions by amount range
     */
    @GetMapping("/api/transactions/amount-range")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getTransactionsByAmountRange(
            @RequestParam BigDecimal minAmount,
            @RequestParam BigDecimal maxAmount,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            List<Transaction> transactions = transactionService.getTransactionsByAmountRange(minAmount, maxAmount);
            
            // Apply pagination
            int start = page * size;
            int end = Math.min(start + size, transactions.size());
            List<Transaction> paginatedTransactions = transactions.subList(start, end);
            
            // Convert to DTOs
            List<AdminTransactionDTO> transactionDTOs = adminTransactionService.convertToAdminDTOs(paginatedTransactions);
            
            Map<String, Object> response = new HashMap<>();
            response.put("transactions", transactionDTOs);
            response.put("totalTransactions", transactions.size());
            response.put("totalPages", (int) Math.ceil((double) transactions.size() / size));
            response.put("currentPage", page);
            response.put("filter", Map.of(
                "minAmount", minAmount,
                "maxAmount", maxAmount
            ));
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * API endpoint to filter transactions by payment method
     */
    @GetMapping("/api/transactions/payment-method/{method}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getTransactionsByPaymentMethod(
            @PathVariable String method,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            List<Transaction> allTransactions = transactionService.findOriginalUserTransactions();
            
            // Filter by payment method
            List<Transaction> methodTransactions = allTransactions.stream()
                .filter(t -> method.equalsIgnoreCase(t.getPaymentMethod()))
                .collect(java.util.stream.Collectors.toList());
            
            // Apply pagination
            int start = page * size;
            int end = Math.min(start + size, methodTransactions.size());
            List<Transaction> paginatedTransactions = methodTransactions.subList(start, end);
            
            // Convert to DTOs
            List<AdminTransactionDTO> transactionDTOs = adminTransactionService.convertToAdminDTOs(paginatedTransactions);
            
            Map<String, Object> response = new HashMap<>();
            response.put("paymentMethod", method);
            response.put("transactions", transactionDTOs);
            response.put("totalTransactions", methodTransactions.size());
            response.put("totalPages", (int) Math.ceil((double) methodTransactions.size() / size));
            response.put("currentPage", page);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * API endpoint to filter transactions by payment gateway
     */
    @GetMapping("/api/transactions/gateway/{gateway}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getTransactionsByGateway(
            @PathVariable String gateway,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            List<Transaction> allTransactions = transactionService.findOriginalUserTransactions();
            
            // Filter by payment gateway
            List<Transaction> gatewayTransactions = allTransactions.stream()
                .filter(t -> gateway.equalsIgnoreCase(t.getPaymentGateway()))
                .collect(java.util.stream.Collectors.toList());
            
            // Apply pagination
            int start = page * size;
            int end = Math.min(start + size, gatewayTransactions.size());
            List<Transaction> paginatedTransactions = gatewayTransactions.subList(start, end);
            
            // Convert to DTOs
            List<AdminTransactionDTO> transactionDTOs = adminTransactionService.convertToAdminDTOs(paginatedTransactions);
            
            Map<String, Object> response = new HashMap<>();
            response.put("paymentGateway", gateway);
            response.put("transactions", transactionDTOs);
            response.put("totalTransactions", gatewayTransactions.size());
            response.put("totalPages", (int) Math.ceil((double) gatewayTransactions.size() / size));
            response.put("currentPage", page);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * API endpoint to get transaction summary with detailed statistics
     */
    @GetMapping("/api/transactions/summary")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getTransactionSummary() {
        try {
            Map<String, Object> summary = adminTransactionService.getTransactionSummary();
            return ResponseEntity.ok(summary);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
    
    // =================== LIVE TRAFFIC MONITORING API ENDPOINTS ===================
    
    /**
     * API endpoint to get live traffic/vehicle monitoring data
     */
    @GetMapping("/api/live-traffic")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getLiveTrafficData() {
        try {
            Map<String, Object> trafficData = new HashMap<>();
            
            // Get recent transactions (live traffic indicators)
            List<Transaction> recentTransactions = transactionService.findOriginalUserTransactions();
            
            // Filter for today's transactions
            LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
            List<Transaction> todayTransactions = recentTransactions.stream()
                .filter(t -> t.getTransactionTime() != null && t.getTransactionTime().isAfter(startOfDay))
                .collect(java.util.stream.Collectors.toList());
            
            // Get active vehicles (vehicles that made transactions recently)
            Set<String> activeVehicles = todayTransactions.stream()
                .filter(t -> t.getVehicle() != null)
                .map(t -> t.getVehicle().getLicensePlate())
                .collect(java.util.stream.Collectors.toSet());
            
            // Group by toll plaza for traffic distribution
            Map<String, Long> trafficByPlaza = todayTransactions.stream()
                .filter(t -> t.getTollPlaza() != null)
                .collect(java.util.stream.Collectors.groupingBy(
                    t -> t.getTollPlaza().getName(),
                    java.util.stream.Collectors.counting()
                ));
            
            // Get recent activity (last 2 hours)
            LocalDateTime twoHoursAgo = LocalDateTime.now().minusHours(2);
            List<Transaction> recentActivity = todayTransactions.stream()
                .filter(t -> t.getTransactionTime().isAfter(twoHoursAgo))
                .sorted((t1, t2) -> t2.getTransactionTime().compareTo(t1.getTransactionTime()))
                .limit(10)
                .collect(java.util.stream.Collectors.toList());
            
            // Get vehicle type distribution
            Map<String, Long> vehicleTypeDistribution = todayTransactions.stream()
                .filter(t -> t.getVehicle() != null)
                .collect(java.util.stream.Collectors.groupingBy(
                    t -> t.getVehicle().getVehicleType().toString(),
                    java.util.stream.Collectors.counting()
                ));
            
            // Peak hour analysis (group by hour)
            Map<Integer, Long> hourlyTraffic = todayTransactions.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                    t -> t.getTransactionTime().getHour(),
                    java.util.stream.Collectors.counting()
                ));
            
            // Calculate traffic metrics
            trafficData.put("totalVehiclesToday", todayTransactions.size());
            trafficData.put("activeVehicleCount", activeVehicles.size());
            trafficData.put("recentActivityCount", recentActivity.size());
            trafficData.put("trafficByPlaza", trafficByPlaza);
            trafficData.put("vehicleTypeDistribution", vehicleTypeDistribution);
            trafficData.put("hourlyTraffic", hourlyTraffic);
            trafficData.put("recentActivity", recentActivity.stream().limit(5).collect(java.util.stream.Collectors.toList()));
            trafficData.put("timestamp", LocalDateTime.now());
            trafficData.put("success", true);
            
            return ResponseEntity.ok(trafficData);
        } catch (Exception e) {
            System.err.println("Error loading live traffic data: " + e.getMessage());
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "Could not load live traffic data");
            errorResponse.put("totalVehiclesToday", 0);
            errorResponse.put("activeVehicleCount", 0);
            errorResponse.put("recentActivityCount", 0);
            errorResponse.put("timestamp", LocalDateTime.now());
            return ResponseEntity.ok(errorResponse);
        }
    }
    
    /**
     * API endpoint for live traffic page/modal
     */
    @GetMapping("/live-traffic")
    public String liveTrafficPage(Model model) {
        try {
            // Get live traffic data for the page
            ResponseEntity<Map<String, Object>> trafficResponse = getLiveTrafficData();
            Map<String, Object> trafficData = trafficResponse.getBody();
            
            model.addAttribute("trafficData", trafficData);
            model.addAttribute("currentTime", LocalDateTime.now());
            
            return "admin/live-traffic";
        } catch (Exception e) {
            System.err.println("Error loading live traffic page: " + e.getMessage());
            model.addAttribute("errorMessage", "Could not load live traffic data: " + e.getMessage());
            return "admin/live-traffic";
        }
    }
    
    // =================== PRIVATE HELPER METHODS ===================
    
    /**
     * Calculate today's revenue from completed transactions
     */
    private BigDecimal calculateTodayRevenue() {
        try {
            LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
            LocalDateTime endOfDay = LocalDate.now().atTime(LocalTime.MAX);
            
            // Get all original user transactions (not test data)
            List<Transaction> allRealTransactions = transactionService.findOriginalUserTransactions();
            
            // Filter for today's completed transactions
            List<Transaction> todayTransactions = allRealTransactions.stream()
                .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED)
                .filter(t -> t.getTransactionTime() != null && 
                        !t.getTransactionTime().isBefore(startOfDay) &&
                        !t.getTransactionTime().isAfter(endOfDay))
                .collect(java.util.stream.Collectors.toList());
            
            return todayTransactions.stream()
                .filter(t -> t.getAmount() != null)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        } catch (Exception e) {
            System.err.println("Error calculating today's revenue: " + e.getMessage());
            // Return zero instead of dummy data - real admin dashboard should show 0 if no data
            return BigDecimal.ZERO;
        }
    }
    
    /**
     * Calculate this month's revenue from completed transactions
     */
    private BigDecimal calculateMonthRevenue() {
        try {
            LocalDateTime startOfMonth = LocalDate.now().withDayOfMonth(1).atStartOfDay();
            LocalDateTime endOfMonth = LocalDate.now().withDayOfMonth(
                LocalDate.now().lengthOfMonth()).atTime(LocalTime.MAX);
            
            // Get all original user transactions (not test data)
            List<Transaction> allRealTransactions = transactionService.findOriginalUserTransactions();
            
            // Filter for this month's completed transactions
            List<Transaction> monthTransactions = allRealTransactions.stream()
                .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED)
                .filter(t -> t.getTransactionTime() != null && 
                        !t.getTransactionTime().isBefore(startOfMonth) &&
                        !t.getTransactionTime().isAfter(endOfMonth))
                .collect(java.util.stream.Collectors.toList());
            
            return monthTransactions.stream()
                .filter(t -> t.getAmount() != null)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        } catch (Exception e) {
            System.err.println("Error calculating month's revenue: " + e.getMessage());
            // Return zero instead of dummy data - real admin dashboard should show 0 if no data
            return BigDecimal.ZERO;
        }
    }
    
    /**
     * Calculate total all-time revenue from completed transactions
     */
    private BigDecimal calculateTotalRevenue() {
        try {
            // Get all original user transactions (not test data)
            List<Transaction> allRealTransactions = transactionService.findOriginalUserTransactions();
            
            // Filter for completed transactions only
            List<Transaction> allCompletedTransactions = allRealTransactions.stream()
                .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED)
                .collect(java.util.stream.Collectors.toList());
            
            return allCompletedTransactions.stream()
                .filter(t -> t.getAmount() != null)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        } catch (Exception e) {
            System.err.println("Error calculating total revenue: " + e.getMessage());
            // Return zero instead of dummy data - real admin dashboard should show 0 if no data
            return BigDecimal.ZERO;
        }
    }
    
    /**
     * Calculate number of vehicles processed today
     */
    private long calculateVehiclesToday() {
        try {
            LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
            LocalDateTime endOfDay = LocalDate.now().atTime(LocalTime.MAX);
            
            // Get all original user transactions (not test data)
            List<Transaction> allRealTransactions = transactionService.findOriginalUserTransactions();
            
            // Count today's completed transactions
            return allRealTransactions.stream()
                .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED)
                .filter(t -> t.getTransactionTime() != null && 
                        !t.getTransactionTime().isBefore(startOfDay) &&
                        !t.getTransactionTime().isAfter(endOfDay))
                .count();
        } catch (Exception e) {
            System.err.println("Error calculating vehicles processed today: " + e.getMessage());
            // Return zero instead of dummy data - real admin dashboard should show 0 if no data
            return 0L;
        }
    }
    
    /**
     * Helper method to filter transactions based on various criteria
     */
    private List<Transaction> getFilteredTransactions(String status, Long userId, Long tollPlazaId, 
                                                     String startDate, String endDate) {
        List<Transaction> transactions = transactionService.findOriginalUserTransactions();
        
        // Apply status filter
        if (status != null && !status.isEmpty()) {
            try {
                Transaction.PaymentStatus paymentStatus = Transaction.PaymentStatus.valueOf(status.toUpperCase());
                transactions = transactions.stream()
                    .filter(t -> t.getPaymentStatus() == paymentStatus)
                    .collect(java.util.stream.Collectors.toList());
            } catch (IllegalArgumentException e) {
                // Invalid status, return empty list or log error
                System.err.println("Invalid payment status: " + status);
            }
        }
        
        // Apply user filter
        if (userId != null) {
            transactions = transactions.stream()
                .filter(t -> t.getUser() != null && t.getUser().getId().equals(userId))
                .collect(java.util.stream.Collectors.toList());
        }
        
        // Apply toll plaza filter
        if (tollPlazaId != null) {
            transactions = transactions.stream()
                .filter(t -> t.getTollPlaza() != null && t.getTollPlaza().getId().equals(tollPlazaId))
                .collect(java.util.stream.Collectors.toList());
        }
        
        // Apply date range filter
        if (startDate != null && !startDate.isEmpty() && endDate != null && !endDate.isEmpty()) {
            try {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
                LocalDate start = LocalDate.parse(startDate, formatter);
                LocalDate end = LocalDate.parse(endDate, formatter);
                
                LocalDateTime startDateTime = start.atStartOfDay();
                LocalDateTime endDateTime = end.atTime(LocalTime.MAX);
                
                transactions = transactions.stream()
                    .filter(t -> t.getTransactionTime() != null &&
                                !t.getTransactionTime().isBefore(startDateTime) &&
                                !t.getTransactionTime().isAfter(endDateTime))
                    .collect(java.util.stream.Collectors.toList());
            } catch (DateTimeParseException e) {
                System.err.println("Invalid date format. Expected yyyy-MM-dd. startDate=" + startDate + ", endDate=" + endDate);
                // Return all transactions if date parsing fails
            }
        }
        
        return transactions;
    }
}
