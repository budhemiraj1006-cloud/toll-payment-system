package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.dto.VehicleVerificationDto;
import com.example.toll_plaza_system.entity.Vehicle;
import com.example.toll_plaza_system.entity.VehicleType;
import com.example.toll_plaza_system.entity.FuelType;
import com.example.toll_plaza_system.entity.VerificationStatus;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.service.VehicleService;
import com.example.toll_plaza_system.service.VehicleVerificationService;
import com.example.toll_plaza_system.service.UserService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Enhanced Vehicle Controller with verification and FASTag support
 */
@RestController
@RequestMapping("/api/enhanced/vehicles")
@CrossOrigin(origins = "*")
public class EnhancedVehicleController {

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private VehicleVerificationService verificationService;

    @Autowired
    private UserService userService;

    /**
     * Get all vehicles for the current user
     */
    @GetMapping("/my")
    public ResponseEntity<Map<String, Object>> getUserVehicles(Authentication auth) {
        try {
            User currentUser = getCurrentUser(auth);
            List<Vehicle> vehicles = vehicleService.getUserVehicles(currentUser.getId());

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("vehicles", vehicles);
            response.put("total", vehicles.size());
            response.put("message", "Vehicles retrieved successfully");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Failed to retrieve vehicles: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Add new vehicle
     */
    @PostMapping("/add")
    public ResponseEntity<Map<String, Object>> addVehicle(
            @Valid @RequestBody VehicleRequest vehicleRequest,
            Authentication auth) {
        
        try {
            User currentUser = getCurrentUser(auth);

            Vehicle vehicle = new Vehicle();
            vehicle.setLicensePlate(vehicleRequest.getLicensePlate().toUpperCase());
            vehicle.setVehicleType(vehicleRequest.getVehicleType());
            vehicle.setMake(vehicleRequest.getMake());
            vehicle.setModel(vehicleRequest.getModel());
            vehicle.setYear(vehicleRequest.getYear());
            vehicle.setColor(vehicleRequest.getColor());
            vehicle.setFuelType(vehicleRequest.getFuelType());
            vehicle.setUser(currentUser);
            vehicle.setVerificationStatus(VerificationStatus.PENDING);

            Vehicle savedVehicle = vehicleService.saveVehicle(vehicle);

            // Initiate verification automatically
            verificationService.initiateVerification(savedVehicle.getId());

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("vehicle", savedVehicle);
            response.put("message", "Vehicle added successfully and verification initiated");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Failed to add vehicle: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Update vehicle details
     */
    @PutMapping("/{vehicleId}")
    public ResponseEntity<Map<String, Object>> updateVehicle(
            @PathVariable Long vehicleId,
            @Valid @RequestBody VehicleRequest vehicleRequest,
            Authentication auth) {
        
        try {
            User currentUser = getCurrentUser(auth);
            Vehicle vehicle = vehicleService.getVehicleEntityById(vehicleId)
                    .orElseThrow(() -> new RuntimeException("Vehicle not found"));

            // Check ownership
            if (!vehicle.getUser().getId().equals(currentUser.getId())) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("message", "Vehicle not found or not owned by user");
                return ResponseEntity.badRequest().body(response);
            }

            // Update vehicle details
            vehicle.setMake(vehicleRequest.getMake());
            vehicle.setModel(vehicleRequest.getModel());
            vehicle.setYear(vehicleRequest.getYear());
            vehicle.setColor(vehicleRequest.getColor());
            vehicle.setFuelType(vehicleRequest.getFuelType());

            Vehicle updatedVehicle = vehicleService.saveVehicle(vehicle);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("vehicle", updatedVehicle);
            response.put("message", "Vehicle updated successfully");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Failed to update vehicle: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Delete vehicle
     */
    @DeleteMapping("/{vehicleId}")
    public ResponseEntity<Map<String, Object>> deleteVehicle(
            @PathVariable Long vehicleId,
            Authentication auth) {
        
        try {
            User currentUser = getCurrentUser(auth);
            Vehicle vehicle = vehicleService.getVehicleEntityById(vehicleId)
                    .orElseThrow(() -> new RuntimeException("Vehicle not found"));

            // Check ownership
            if (!vehicle.getUser().getId().equals(currentUser.getId())) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("message", "Vehicle not found or not owned by user");
                return ResponseEntity.badRequest().body(response);
            }

            vehicleService.deleteVehicle(vehicleId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Vehicle deleted successfully");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Failed to delete vehicle: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Verify vehicle through government databases
     */
    @PostMapping("/{vehicleId}/verify")
    public ResponseEntity<VehicleVerificationDto> initiateVehicleVerification(
            @PathVariable Long vehicleId,
            Authentication auth) {
        
        try {
            User currentUser = getCurrentUser(auth);
            Vehicle vehicle = vehicleService.getVehicleEntityById(vehicleId)
                    .orElseThrow(() -> new RuntimeException("Vehicle not found"));

            // Check ownership
            if (!vehicle.getUser().getId().equals(currentUser.getId())) {
                return ResponseEntity.badRequest().body(
                    VehicleVerificationDto.builder()
                        .vehicleId(vehicleId)
                        .status(VerificationStatus.FAILED)
                        .message("Vehicle not found or not owned by user")
                        .build()
                );
            }

            VehicleVerificationDto result = verificationService.initiateVerification(vehicleId);
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                VehicleVerificationDto.builder()
                    .vehicleId(vehicleId)
                    .status(VerificationStatus.FAILED)
                    .message("Verification failed: " + e.getMessage())
                    .build()
            );
        }
    }

    /**
     * Check vehicle verification status
     */
    @GetMapping("/{vehicleId}/verification-status")
    public ResponseEntity<VehicleVerificationDto> checkVerificationStatus(@PathVariable Long vehicleId) {
        try {
            VehicleVerificationDto result = verificationService.checkVerificationStatus(vehicleId);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                VehicleVerificationDto.builder()
                    .vehicleId(vehicleId)
                    .status(VerificationStatus.FAILED)
                    .message("Failed to check verification status: " + e.getMessage())
                    .build()
            );
        }
    }

    /**
     * Link FASTag to vehicle
     */
    @PostMapping("/{vehicleId}/fastag")
    public ResponseEntity<VehicleVerificationDto> linkFASTag(
            @PathVariable Long vehicleId,
            @RequestParam String tagNumber,
            Authentication auth) {
        
        try {
            User currentUser = getCurrentUser(auth);
            Vehicle vehicle = vehicleService.getVehicleEntityById(vehicleId)
                    .orElseThrow(() -> new RuntimeException("Vehicle not found"));

            // Check ownership
            if (!vehicle.getUser().getId().equals(currentUser.getId())) {
                return ResponseEntity.badRequest().body(
                    VehicleVerificationDto.builder()
                        .vehicleId(vehicleId)
                        .status(VerificationStatus.FAILED)
                        .message("Vehicle not found or not owned by user")
                        .build()
                );
            }

            VehicleVerificationDto result = verificationService.verifyFASTag(vehicleId, tagNumber);
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                VehicleVerificationDto.builder()
                    .vehicleId(vehicleId)
                    .status(VerificationStatus.FAILED)
                    .message("FASTag linking failed: " + e.getMessage())
                    .build()
            );
        }
    }

    /**
     * Get supported vehicle types
     */
    @GetMapping("/types")
    public ResponseEntity<Map<String, Object>> getVehicleTypes() {
        Map<String, Object> response = new HashMap<>();
        
        List<Map<String, String>> vehicleTypes = Arrays.stream(VehicleType.values())
            .map(type -> Map.of(
                "value", type.name(),
                "display", type.getDisplayName(),
                "description", type.getDisplayName()
            ))
            .toList();

        response.put("success", true);
        response.put("vehicleTypes", vehicleTypes);
        response.put("message", "Vehicle types retrieved successfully");

        return ResponseEntity.ok(response);
    }

    /**
     * Get supported fuel types
     */
    @GetMapping("/fuel-types")
    public ResponseEntity<Map<String, Object>> getFuelTypes() {
        Map<String, Object> response = new HashMap<>();
        
        List<Map<String, Object>> fuelTypes = Arrays.stream(FuelType.values())
            .map(type -> {
                Map<String, Object> fuelTypeMap = new HashMap<>();
                fuelTypeMap.put("value", type.name());
                fuelTypeMap.put("display", type.getDisplayName());
                fuelTypeMap.put("description", type.getDescription());
                fuelTypeMap.put("ecoFriendly", type.isEcoFriendly());
                fuelTypeMap.put("discount", type.getEcoDiscountPercentage() * 100);
                return fuelTypeMap;
            })
            .collect(Collectors.toList());

        response.put("success", true);
        response.put("fuelTypes", fuelTypes);
        response.put("message", "Fuel types retrieved successfully");

        return ResponseEntity.ok(response);
    }

    /**
     * Check document expiry status
     */
    @GetMapping("/{vehicleId}/document-status")
    public ResponseEntity<Map<String, Object>> checkDocumentStatus(
            @PathVariable Long vehicleId,
            Authentication auth) {
        
        try {
            User currentUser = getCurrentUser(auth);
            Vehicle vehicle = vehicleService.getVehicleEntityById(vehicleId)
                    .orElseThrow(() -> new RuntimeException("Vehicle not found"));

            // Check ownership
            if (!vehicle.getUser().getId().equals(currentUser.getId())) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("message", "Vehicle not found or not owned by user");
                return ResponseEntity.badRequest().body(response);
            }

            boolean hasExpiringDocuments = verificationService.checkDocumentExpiry(vehicleId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("hasExpiringDocuments", hasExpiringDocuments);
            response.put("insuranceExpiry", vehicle.getInsuranceExpiryDate());
            response.put("pucExpiry", vehicle.getPucExpiryDate());
            response.put("message", hasExpiringDocuments 
                ? "Some documents are expiring within 30 days" 
                : "All documents are up to date");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Failed to check document status: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Helper method to get current user from authentication
     */
    private User getCurrentUser(Authentication auth) {
        String username = auth.getName();
        return userService.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));
    }

    /**
     * Request DTO for vehicle operations
     */
    public static class VehicleRequest {
        private String licensePlate;
        private VehicleType vehicleType;
        private String make;
        private String model;
        private Integer year;
        private String color;
        private FuelType fuelType;

        // Getters and setters
        public String getLicensePlate() { return licensePlate; }
        public void setLicensePlate(String licensePlate) { this.licensePlate = licensePlate; }

        public VehicleType getVehicleType() { return vehicleType; }
        public void setVehicleType(VehicleType vehicleType) { this.vehicleType = vehicleType; }

        public String getMake() { return make; }
        public void setMake(String make) { this.make = make; }

        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }

        public Integer getYear() { return year; }
        public void setYear(Integer year) { this.year = year; }

        public String getColor() { return color; }
        public void setColor(String color) { this.color = color; }

        public FuelType getFuelType() { return fuelType; }
        public void setFuelType(FuelType fuelType) { this.fuelType = fuelType; }
    }
}
