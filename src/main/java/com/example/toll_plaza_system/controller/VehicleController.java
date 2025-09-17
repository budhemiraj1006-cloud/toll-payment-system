package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.dto.VehicleRequestDTO;
import com.example.toll_plaza_system.dto.VehicleResponseDTO;
import com.example.toll_plaza_system.dto.CreateVehicleRequest;
import com.example.toll_plaza_system.entity.VehicleType;
import com.example.toll_plaza_system.service.VehicleService;
import com.example.toll_plaza_system.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.access.prepost.PreAuthorize;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/vehicles")
@CrossOrigin(origins = "*")
public class VehicleController {

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private UserRepository userRepository;

    // ✅ Get all vehicles
    @GetMapping
    public ResponseEntity<List<VehicleResponseDTO>> getAllVehicles() {
        List<VehicleResponseDTO> vehicles = vehicleService.getAllVehicles();
        return ResponseEntity.ok(vehicles);
    }

    // ✅ Get vehicle by ID
    @GetMapping("/{id}")
    public ResponseEntity<VehicleResponseDTO> getVehicleById(@PathVariable Long id) {
        VehicleResponseDTO vehicle = vehicleService.getVehicleById(id);
        return (vehicle != null) ? ResponseEntity.ok(vehicle) : ResponseEntity.notFound().build();
    }

    // ✅ Search by license plate
    @GetMapping("/license/{licensePlate}")
    public ResponseEntity<VehicleResponseDTO> getVehicleByLicensePlate(@PathVariable String licensePlate) {
        VehicleResponseDTO vehicle = vehicleService.getVehicleByLicensePlate(licensePlate);
        return (vehicle != null) ? ResponseEntity.ok(vehicle) : ResponseEntity.notFound().build();
    }

    // ✅ Search by type
    @GetMapping("/type/{vehicleType}")
    public ResponseEntity<List<VehicleResponseDTO>> getVehiclesByType(@PathVariable VehicleType vehicleType) {
        List<VehicleResponseDTO> vehicles = vehicleService.getVehiclesByType(vehicleType);
        return ResponseEntity.ok(vehicles);
    }

    // ✅ Search by user ID
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<VehicleResponseDTO>> getVehiclesByUserId(@PathVariable Long userId) {
        List<VehicleResponseDTO> vehicles = vehicleService.getVehiclesByUserId(userId);
        return ResponseEntity.ok(vehicles);
    }

    // ✅ Get current user's vehicles
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<VehicleResponseDTO>> getMyVehicles() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Long userId = userRepository.findByUsername(auth.getName()).orElseThrow().getId();
        List<VehicleResponseDTO> vehicles = vehicleService.getVehiclesByUserId(userId);
        return ResponseEntity.ok(vehicles);
    }

    // FASTag-related endpoints removed (wallet is on User in current schema)

    // ✅ Create a vehicle (admin only - requires userId in DTO)
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<VehicleResponseDTO> createVehicle(@Valid @RequestBody VehicleRequestDTO dto) {
        VehicleResponseDTO created = vehicleService.createVehicle(dto);
        return ResponseEntity.status(201).body(created);
    }

    // ✅ Create a vehicle for current user
    @PostMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<VehicleResponseDTO> createMyVehicle(@Valid @RequestBody CreateVehicleRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        System.out.println("DEBUG - Creating vehicle for user: " + username);
        System.out.println("DEBUG - Request: " + request.getLicensePlate() + " (" + request.getVehicleType() + ")");
        
        Long userId = userRepository.findByUsername(username).orElseThrow().getId();
        System.out.println("DEBUG - User ID: " + userId);
        
        VehicleRequestDTO dto = new VehicleRequestDTO();
        dto.setLicensePlate(request.getLicensePlate());
        dto.setVehicleType(request.getVehicleType());
        dto.setUserId(userId);
        
        VehicleResponseDTO created = vehicleService.createVehicle(dto);
        System.out.println("DEBUG - Vehicle created with ID: " + created.getId());
        return ResponseEntity.status(201).body(created);
    }

    // ✅ Update a vehicle (admin only)
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<VehicleResponseDTO> updateVehicle(@PathVariable Long id,
                                                             @Valid @RequestBody VehicleRequestDTO dto) {
        VehicleResponseDTO updated = vehicleService.updateVehicle(id, dto);
        return ResponseEntity.ok(updated);
    }

    // ✅ Update current user's vehicle
    @PutMapping("/me/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<VehicleResponseDTO> updateMyVehicle(@PathVariable Long id,
                                                             @Valid @RequestBody CreateVehicleRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Long userId = userRepository.findByUsername(auth.getName()).orElseThrow().getId();
        
        // Verify the vehicle belongs to the current user
        VehicleResponseDTO existingVehicle = vehicleService.getVehicleById(id);
        if (existingVehicle == null || !existingVehicle.getUserId().equals(userId)) {
            return ResponseEntity.notFound().build();
        }
        
        VehicleRequestDTO dto = new VehicleRequestDTO();
        dto.setLicensePlate(request.getLicensePlate());
        dto.setVehicleType(request.getVehicleType());
        dto.setUserId(userId);
        
        VehicleResponseDTO updated = vehicleService.updateVehicle(id, dto);
        return ResponseEntity.ok(updated);
    }

    // ✅ Delete vehicle (admin only)
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteVehicle(@PathVariable Long id) {
        vehicleService.deleteVehicle(id);
        return ResponseEntity.noContent().build();
    }

    // ✅ Delete current user's vehicle
    @DeleteMapping("/me/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> deleteMyVehicle(@PathVariable Long id) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Long userId = userRepository.findByUsername(auth.getName()).orElseThrow().getId();
        
        // Verify the vehicle belongs to the current user
        VehicleResponseDTO existingVehicle = vehicleService.getVehicleById(id);
        if (existingVehicle == null || !existingVehicle.getUserId().equals(userId)) {
            return ResponseEntity.notFound().build();
        }
        
        vehicleService.deleteVehicle(id);
        return ResponseEntity.noContent().build();
    }

    // FASTag operations removed in current schema

    // ✅ Check if vehicle exists
    @GetMapping("/{id}/exists")
    public ResponseEntity<Boolean> vehicleExists(@PathVariable Long id) {
        boolean exists = vehicleService.vehicleExists(id);
        return ResponseEntity.ok(exists);
    }

    // ✅ Check if license plate exists
    @GetMapping("/license/{licensePlate}/exists")
    public ResponseEntity<Boolean> licensePlateExists(@PathVariable String licensePlate) {
        boolean exists = vehicleService.licensePlateExists(licensePlate);
        return ResponseEntity.ok(exists);
    }

    // ✅ Get vehicle count by type
    @GetMapping("/count/type/{vehicleType}")
    public ResponseEntity<Map<String, Long>> getCountByType(@PathVariable VehicleType vehicleType) {
        long count = vehicleService.getCountByType(vehicleType);
        return ResponseEntity.ok(Map.of("count", count));
    }

    // ✅ Get vehicle count by user
    @GetMapping("/count/user/{userId}")
    public ResponseEntity<Map<String, Long>> getCountByUserId(@PathVariable Long userId) {
        long count = vehicleService.getCountByUserId(userId);
        return ResponseEntity.ok(Map.of("count", count));
    }

    // ✅ Validate vehicle for transaction
    @GetMapping("/validate/{licensePlate}")
    public ResponseEntity<Map<String, Boolean>> validateVehicleForTransaction(
            @PathVariable String licensePlate,
            @RequestParam Double tollAmount) {
        boolean valid = vehicleService.validateVehicleForTransaction(licensePlate, tollAmount);
        return ResponseEntity.ok(Map.of("valid", valid));
    }

    // ✅ Get all vehicle types
    @GetMapping("/types")
    public ResponseEntity<VehicleType[]> getAllVehicleTypes() {
        VehicleType[] types = vehicleService.getAllVehicleTypes();
        return ResponseEntity.ok(types);
    }
}
