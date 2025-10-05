package com.example.toll_plaza_system.controller;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.entity.Vehicle;
import com.example.toll_plaza_system.entity.VehicleType;
import com.example.toll_plaza_system.entity.VerificationStatus;
import com.example.toll_plaza_system.repository.UserRepository;
import com.example.toll_plaza_system.repository.VehicleRepository;
import com.example.toll_plaza_system.service.TransactionService;
import com.example.toll_plaza_system.service.WalletService;

@Controller
@RequestMapping("/user")
public class UserManagementController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private TransactionService transactionService;

    @Autowired(required = false)
    private WalletService walletService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    /**
     * Get current authenticated user
     */
    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            return null;
        }
        return userRepository.findByUsername(auth.getName()).orElse(null);
    }

    /**
     * User Profile Management
     */
    @GetMapping("/profile")
    public String userProfile(Model model) {
        User user = getCurrentUser();
        if (user == null) {
            return "redirect:/login";
        }

        model.addAttribute("user", user);
        model.addAttribute("username", user.getUsername());
        model.addAttribute("email", user.getEmail());
        model.addAttribute("fullName", user.getFullName() != null ? user.getFullName() : user.getUsername());
        model.addAttribute("walletBalance", user.getWalletBalance() != null ? user.getWalletBalance() : BigDecimal.ZERO);
        
        // Get user statistics (COMPLETED transactions only)
        List<Transaction> transactions = transactionService.getRecentTransactionsByUser(user, 50);
        List<Transaction> completedTransactions = transactions.stream()
            .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED)
            .collect(Collectors.toList());
        model.addAttribute("totalTransactions", completedTransactions.size());
        
        BigDecimal totalSpent = completedTransactions.stream()
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        model.addAttribute("totalSpent", totalSpent);

        return "user/profile";
    }

    @PostMapping("/profile/update")
    public String updateProfile(@RequestParam String fullName, 
                               @RequestParam String email,
                               RedirectAttributes redirectAttributes) {
        try {
            User user = getCurrentUser();
            if (user == null) {
                return "redirect:/login";
            }

            // Validate email format
            if (!isValidEmail(email)) {
                redirectAttributes.addFlashAttribute("error", "Please enter a valid email address.");
                return "redirect:/user/profile";
            }

            // Check if email is already taken by another user
            User existingUser = userRepository.findByEmail(email).orElse(null);
            if (existingUser != null && !existingUser.getId().equals(user.getId())) {
                redirectAttributes.addFlashAttribute("error", "This email is already registered to another account.");
                return "redirect:/user/profile";
            }

            // Update user information
            user.setFullName(fullName.trim());
            user.setEmail(email.trim());
            userRepository.save(user);

            redirectAttributes.addFlashAttribute("success", "Profile updated successfully!");
            return "redirect:/user/profile";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to update profile: " + e.getMessage());
            return "redirect:/user/profile";
        }
    }

    @PostMapping("/profile/change-password")
    public String changePassword(@RequestParam String currentPassword,
                                @RequestParam String newPassword,
                                @RequestParam String confirmPassword,
                                RedirectAttributes redirectAttributes) {
        try {
            User user = getCurrentUser();
            if (user == null) {
                return "redirect:/login";
            }

            // Verify current password
            if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
                redirectAttributes.addFlashAttribute("error", "Current password is incorrect.");
                return "redirect:/user/profile";
            }

            // Validate new password
            if (newPassword.length() < 6) {
                redirectAttributes.addFlashAttribute("error", "New password must be at least 6 characters long.");
                return "redirect:/user/profile";
            }

            if (!newPassword.equals(confirmPassword)) {
                redirectAttributes.addFlashAttribute("error", "New password and confirmation do not match.");
                return "redirect:/user/profile";
            }

            // Update password
            user.setPassword(passwordEncoder.encode(newPassword));
            userRepository.save(user);

            redirectAttributes.addFlashAttribute("success", "Password changed successfully!");
            return "redirect:/user/profile";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to change password: " + e.getMessage());
            return "redirect:/user/profile";
        }
    }

    /**
     * Vehicle Management
     */
    @GetMapping("/vehicles")
    public String userVehicles(Model model) {
        User user = getCurrentUser();
        if (user == null) {
            return "redirect:/login";
        }

        List<Vehicle> vehicles = vehicleRepository.findByUser(user);
        model.addAttribute("user", user);
        model.addAttribute("vehicles", vehicles);

        return "user/vehicles";
    }

    @PostMapping("/vehicles/add")
    public String addVehicle(@RequestParam String licensePlate,
                            @RequestParam String vehicleType,
                            RedirectAttributes redirectAttributes) {
        try {
            User user = getCurrentUser();
            if (user == null) {
                return "redirect:/login";
            }

            // Validate input
            if (licensePlate == null || licensePlate.trim().isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "License plate is required.");
                return "redirect:/user/vehicles";
            }

            licensePlate = licensePlate.trim().toUpperCase();

            // Check if license plate already exists
            if (vehicleRepository.findByLicensePlate(licensePlate).isPresent()) {
                redirectAttributes.addFlashAttribute("error", "This license plate is already registered.");
                return "redirect:/user/vehicles";
            }

            // Create new vehicle
            Vehicle vehicle = new Vehicle();
            vehicle.setLicensePlate(licensePlate);
            vehicle.setVehicleType(VehicleType.valueOf(vehicleType));
            vehicle.setUser(user);
            vehicle.setVerificationStatus(VerificationStatus.PENDING);

            vehicleRepository.save(vehicle);

            redirectAttributes.addFlashAttribute("success", "Vehicle added successfully! Verification is pending.");
            return "redirect:/user/vehicles";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to add vehicle: " + e.getMessage());
            return "redirect:/user/vehicles";
        }
    }

    @PostMapping("/vehicles/{vehicleId}/remove")
    public String removeVehicle(@PathVariable Long vehicleId, RedirectAttributes redirectAttributes) {
        try {
            User user = getCurrentUser();
            if (user == null) {
                return "redirect:/login";
            }

            Vehicle vehicle = vehicleRepository.findById(vehicleId).orElse(null);
            if (vehicle == null || !vehicle.getUser().getId().equals(user.getId())) {
                redirectAttributes.addFlashAttribute("error", "Vehicle not found or access denied.");
                return "redirect:/user/vehicles";
            }

            vehicleRepository.delete(vehicle);
            redirectAttributes.addFlashAttribute("success", "Vehicle removed successfully.");
            return "redirect:/user/vehicles";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to remove vehicle: " + e.getMessage());
            return "redirect:/user/vehicles";
        }
    }

    /**
     * Transaction History
     */
    @GetMapping("/transactions")
    public String userTransactions(Model model,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "20") int size) {
        User user = getCurrentUser();
        if (user == null) {
            return "redirect:/login";
        }

        List<Transaction> transactions = transactionService.getRecentTransactionsByUser(user, 100);
        
        // Simple pagination
        int start = page * size;
        int end = Math.min(start + size, transactions.size());
        List<Transaction> pageTransactions = transactions.subList(start, end);
        
        model.addAttribute("user", user);
        model.addAttribute("transactions", pageTransactions);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", (transactions.size() + size - 1) / size);
        model.addAttribute("hasNext", end < transactions.size());
        model.addAttribute("hasPrevious", page > 0);

        return "user/history";
    }

    /**
     * Monthly Spending Report
     */
    @GetMapping("/monthly-spending")
    public String monthlySpending(Model model) {
        User user = getCurrentUser();
        if (user == null) {
            return "redirect:/login";
        }

        // Get all user transactions
        List<Transaction> allTransactions = transactionService.getTransactionHistoryByUser(user);
        
        // Filter current month transactions (COMPLETED transactions only)
        LocalDateTime now = LocalDateTime.now();
        List<Transaction> monthlyTransactions = allTransactions.stream()
            .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED &&
                       t.getTransactionTime().getMonth() == now.getMonth() && 
                       t.getTransactionTime().getYear() == now.getYear())
            .collect(Collectors.toList());
        
        // Calculate monthly totals
        BigDecimal monthlyTotal = monthlyTransactions.stream()
            .map(Transaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
            
        BigDecimal avgTransactionAmount = monthlyTransactions.isEmpty() ? BigDecimal.ZERO :
            monthlyTotal.divide(BigDecimal.valueOf(monthlyTransactions.size()), 2, BigDecimal.ROUND_HALF_UP);
        
        // Group by date for daily breakdown
        Map<String, List<Transaction>> dailyTransactions = monthlyTransactions.stream()
            .collect(Collectors.groupingBy(t -> 
                t.getTransactionTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
            ));
            
        // Calculate daily totals
        Map<String, BigDecimal> dailyTotals = dailyTransactions.entrySet().stream()
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                entry -> entry.getValue().stream()
                    .map(Transaction::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
            ));
        
        model.addAttribute("user", user);
        model.addAttribute("monthlyTransactions", monthlyTransactions);
        model.addAttribute("monthlyTotal", monthlyTotal);
        model.addAttribute("transactionCount", monthlyTransactions.size());
        model.addAttribute("avgTransactionAmount", avgTransactionAmount);
        model.addAttribute("dailyTotals", dailyTotals);
        model.addAttribute("currentMonth", now.format(DateTimeFormatter.ofPattern("MMMM yyyy")));
        
        return "user/monthly-spending";
    }

    /**
     * Wallet Management API Endpoints
     */
    @PostMapping("/wallet/topup")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> walletTopup(@RequestParam BigDecimal amount) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            User user = getCurrentUser();
            if (user == null) {
                response.put("success", false);
                response.put("message", "User not authenticated");
                return ResponseEntity.status(401).body(response);
            }

            if (amount.compareTo(new BigDecimal("10")) < 0) {
                response.put("success", false);
                response.put("message", "Minimum top-up amount is ₹10");
                return ResponseEntity.badRequest().body(response);
            }

            if (amount.compareTo(new BigDecimal("50000")) > 0) {
                response.put("success", false);
                response.put("message", "Maximum top-up amount is ₹50,000");
                return ResponseEntity.badRequest().body(response);
            }

            // Add to wallet balance
            BigDecimal currentBalance = user.getWalletBalance() != null ? user.getWalletBalance() : BigDecimal.ZERO;
            BigDecimal newBalance = currentBalance.add(amount);
            
            user.setWalletBalance(newBalance);
            userRepository.save(user);

            response.put("success", true);
            response.put("message", "Wallet topped up successfully");
            response.put("walletBalance", newBalance);
            response.put("amount", amount);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to top up wallet: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    @GetMapping("/api/vehicles/me")
    @ResponseBody
    public ResponseEntity<List<Vehicle>> getUserVehicles() {
        User user = getCurrentUser();
        if (user == null) {
            return ResponseEntity.status(401).build();
        }

        List<Vehicle> vehicles = vehicleRepository.findByUser(user);
        return ResponseEntity.ok(vehicles);
    }

    /**
     * Utility methods
     */
    private boolean isValidEmail(String email) {
        return email != null && email.matches("^[A-Za-z0-9+_.-]+@([A-Za-z0-9.-]+\\.[A-Za-z]{2,})$");
    }
    
    /**
     * Location Management API
     */
    @PostMapping("/location/update")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateUserLocation(
            @RequestBody Map<String, Object> locationRequest) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            User user = getCurrentUser();
            if (user == null) {
                response.put("success", false);
                response.put("message", "User not authenticated");
                return ResponseEntity.status(401).body(response);
            }

            Double latitude = null;
            Double longitude = null;
            
            // Log the received request for debugging
            System.out.println("Location update request received: " + locationRequest);
            
            // Extract coordinates from request
            if (locationRequest.containsKey("latitude")) {
                Object latObj = locationRequest.get("latitude");
                if (latObj instanceof Number) {
                    latitude = ((Number) latObj).doubleValue();
                } else if (latObj instanceof String) {
                    try {
                        latitude = Double.parseDouble((String) latObj);
                    } catch (NumberFormatException e) {
                        System.out.println("Failed to parse latitude string: " + latObj);
                    }
                }
            }
            
            if (locationRequest.containsKey("longitude")) {
                Object lngObj = locationRequest.get("longitude");
                if (lngObj instanceof Number) {
                    longitude = ((Number) lngObj).doubleValue();
                } else if (lngObj instanceof String) {
                    try {
                        longitude = Double.parseDouble((String) lngObj);
                    } catch (NumberFormatException e) {
                        System.out.println("Failed to parse longitude string: " + lngObj);
                    }
                }
            }
            
            System.out.println("Parsed coordinates: lat=" + latitude + ", lng=" + longitude);
            
            if (latitude == null || longitude == null) {
                response.put("success", false);
                response.put("message", "Invalid coordinates provided");
                return ResponseEntity.badRequest().body(response);
            }
            
            // Update user location
            user.setLatitude(latitude);
            user.setLongitude(longitude);
            
            // Try to get location details from coordinates (using reverse geocoding simulation)
            String[] locationInfo = reverseGeocode(latitude, longitude);
            if (locationInfo != null) {
                user.setCurrentCity(locationInfo[0]);
                user.setCurrentState(locationInfo[1]);
                user.setCurrentAddress(locationInfo[2]);
            }
            
            userRepository.save(user);

            response.put("success", true);
            response.put("message", "Location updated successfully");
            response.put("latitude", latitude);
            response.put("longitude", longitude);
            response.put("city", user.getCurrentCity());
            response.put("state", user.getCurrentState());
            response.put("address", user.getCurrentAddress());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to update location: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    /**
     * Manual location update endpoint
     */
    @PostMapping("/location/update-manual")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateUserLocationManually(
            @RequestBody Map<String, Object> locationRequest) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            User user = getCurrentUser();
            if (user == null) {
                response.put("success", false);
                response.put("message", "User not authenticated");
                return ResponseEntity.status(401).body(response);
            }

            String city = (String) locationRequest.get("city");
            String state = (String) locationRequest.get("state");
            String address = (String) locationRequest.get("address");
            
            System.out.println("Manual location update request received: " + locationRequest);
            
            if (city == null || city.trim().isEmpty() || state == null || state.trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "City and state are required");
                return ResponseEntity.badRequest().body(response);
            }
            
            // Update user location with manual data
            user.setCurrentCity(city.trim());
            user.setCurrentState(state.trim());
            user.setCurrentAddress(address != null ? address.trim() : city.trim() + ", " + state.trim());
            
            // Clear GPS coordinates since this is manual entry
            user.setLatitude(null);
            user.setLongitude(null);
            
            userRepository.save(user);

            response.put("success", true);
            response.put("message", "Location updated successfully");
            response.put("city", user.getCurrentCity());
            response.put("state", user.getCurrentState());
            response.put("address", user.getCurrentAddress());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to update location: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    /**
     * Enhanced reverse geocoding with better coverage for Indian locations
     * In a production application, you would use a service like Google Maps API
     */
    private String[] reverseGeocode(Double latitude, Double longitude) {
        try {
            // Expanded mapping based on coordinate ranges for major Indian cities and regions
            
            // Maharashtra cities
            if (latitude >= 17.5 && latitude <= 20.5 && longitude >= 72.0 && longitude <= 75.5) {
                if (latitude >= 18.0 && latitude <= 19.3 && longitude >= 72.7 && longitude <= 73.2) {
                    return new String[]{"Mumbai", "Maharashtra", "Mumbai Metropolitan Region"};
                } else if (latitude >= 18.4 && latitude <= 18.7 && longitude >= 73.7 && longitude <= 74.0) {
                    return new String[]{"Pune", "Maharashtra", "Pune District"};
                } else if (latitude >= 19.0 && latitude <= 19.2 && longitude >= 72.8 && longitude <= 73.2) {
                    return new String[]{"Nashik", "Maharashtra", "Nashik District"};
                } else {
                    return new String[]{"Maharashtra City", "Maharashtra", "Maharashtra State"};
                }
            }
            
            // Delhi NCR region (expanded)
            if (latitude >= 28.0 && latitude <= 29.0 && longitude >= 76.5 && longitude <= 77.8) {
                if (longitude >= 77.0 && longitude <= 77.4) {
                    return new String[]{"New Delhi", "Delhi", "National Capital Territory"};
                } else {
                    return new String[]{"Gurgaon/Noida", "Haryana/UP", "Delhi NCR"};
                }
            }
            
            // Karnataka cities
            if (latitude >= 12.0 && latitude <= 16.0 && longitude >= 74.0 && longitude <= 78.5) {
                if (latitude >= 12.8 && latitude <= 13.1 && longitude >= 77.4 && longitude <= 77.8) {
                    return new String[]{"Bangalore", "Karnataka", "Bangalore Urban District"};
                } else if (latitude >= 15.2 && latitude <= 15.6 && longitude >= 75.0 && longitude <= 75.3) {
                    return new String[]{"Hubli", "Karnataka", "Dharwad District"};
                } else {
                    return new String[]{"Karnataka City", "Karnataka", "Karnataka State"};
                }
            }
            
            // Tamil Nadu cities
            if (latitude >= 8.0 && latitude <= 13.5 && longitude >= 77.0 && longitude <= 80.5) {
                if (latitude >= 12.8 && latitude <= 13.3 && longitude >= 80.1 && longitude <= 80.4) {
                    return new String[]{"Chennai", "Tamil Nadu", "Chennai District"};
                } else if (latitude >= 11.0 && latitude <= 11.2 && longitude >= 76.9 && longitude <= 77.1) {
                    return new String[]{"Coimbatore", "Tamil Nadu", "Coimbatore District"};
                } else {
                    return new String[]{"Tamil Nadu City", "Tamil Nadu", "Tamil Nadu State"};
                }
            }
            
            // Telangana & Andhra Pradesh
            if (latitude >= 13.0 && latitude <= 19.0 && longitude >= 77.0 && longitude <= 84.0) {
                if (latitude >= 17.2 && latitude <= 17.6 && longitude >= 78.2 && longitude <= 78.6) {
                    return new String[]{"Hyderabad", "Telangana", "Greater Hyderabad"};
                } else if (latitude >= 16.2 && latitude <= 16.6 && longitude >= 81.0 && longitude <= 81.3) {
                    return new String[]{"Vijayawada", "Andhra Pradesh", "Krishna District"};
                } else {
                    return new String[]{"Telangana/AP City", "Telangana/Andhra Pradesh", "South Central India"};
                }
            }
            
            // West Bengal
            if (latitude >= 21.5 && latitude <= 27.0 && longitude >= 87.0 && longitude <= 89.0) {
                if (latitude >= 22.4 && latitude <= 22.7 && longitude >= 88.2 && longitude <= 88.5) {
                    return new String[]{"Kolkata", "West Bengal", "Kolkata Metropolitan Area"};
                } else {
                    return new String[]{"West Bengal City", "West Bengal", "West Bengal State"};
                }
            }
            
            // Rajasthan
            if (latitude >= 23.0 && latitude <= 30.5 && longitude >= 69.0 && longitude <= 78.5) {
                if (latitude >= 26.8 && latitude <= 27.0 && longitude >= 75.7 && longitude <= 75.9) {
                    return new String[]{"Jaipur", "Rajasthan", "Jaipur District"};
                } else {
                    return new String[]{"Rajasthan City", "Rajasthan", "Rajasthan State"};
                }
            }
            
            // Gujarat
            if (latitude >= 20.0 && latitude <= 24.7 && longitude >= 68.0 && longitude <= 74.5) {
                if (latitude >= 23.0 && latitude <= 23.1 && longitude >= 72.5 && longitude <= 72.7) {
                    return new String[]{"Ahmedabad", "Gujarat", "Ahmedabad District"};
                } else {
                    return new String[]{"Gujarat City", "Gujarat", "Gujarat State"};
                }
            }
            
            // Uttar Pradesh (large state)
            if (latitude >= 23.8 && latitude <= 30.5 && longitude >= 77.0 && longitude <= 84.5) {
                if (latitude >= 26.8 && latitude <= 27.0 && longitude >= 80.8 && longitude <= 81.0) {
                    return new String[]{"Lucknow", "Uttar Pradesh", "Lucknow District"};
                } else {
                    return new String[]{"UP City", "Uttar Pradesh", "Uttar Pradesh State"};
                }
            }
            
            // General India area fallback - improved to show actual coordinates
            if (latitude >= 6.0 && latitude <= 37.0 && longitude >= 68.0 && longitude <= 97.0) {
                // Determine broad region within India
                String region = "India";
                if (latitude >= 28.0) {
                    region = "Northern India";
                } else if (latitude >= 23.0) {
                    region = "Central India";
                } else if (latitude >= 15.0) {
                    region = "Southern India";
                } else {
                    region = "Far Southern India";
                }
                
                return new String[]{
                    String.format("Location (%.3f°, %.3f°)", latitude, longitude), 
                    region, 
                    String.format("Coordinates: %.4f°N, %.4f°E", latitude, longitude)
                };
            }
            
            // Outside India - show actual coordinates
            return new String[]{
                String.format("Location (%.3f°, %.3f°)", latitude, longitude), 
                "International", 
                String.format("Coordinates: %.4f°N, %.4f°E", latitude, longitude)
            };
            
        } catch (Exception e) {
            return new String[]{
                String.format("Location (%.3f°, %.3f°)", latitude != null ? latitude : 0.0, longitude != null ? longitude : 0.0), 
                "Unknown", 
                "Location detection failed"
            };
        }
    }
}
