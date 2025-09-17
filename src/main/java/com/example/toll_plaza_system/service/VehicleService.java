package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.dto.VehicleRequestDTO;
import com.example.toll_plaza_system.dto.VehicleResponseDTO;
import com.example.toll_plaza_system.entity.Vehicle;
import com.example.toll_plaza_system.entity.VehicleType;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.repository.VehicleRepository;
import com.example.toll_plaza_system.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Validated
@Transactional
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;

    public VehicleService(VehicleRepository vehicleRepository, UserRepository userRepository) {
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
    }

    // ===== EXISTING METHODS (Updated for compatibility) =====

    // Get all vehicles
    public List<VehicleResponseDTO> getAllVehicles() {
        return vehicleRepository.findAllOrderByCreatedAtDesc()
                .stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());
    }

    // Get vehicle by ID
    public VehicleResponseDTO getVehicleById(@NotNull Long id) {
        Optional<Vehicle> vehicle = vehicleRepository.findById(id);
        return vehicle.map(this::convertToResponseDTO).orElse(null);
    }

    // Get vehicle entity by ID (for internal services that need the entity)
    public Optional<Vehicle> getVehicleEntityById(@NotNull Long id) {
        return vehicleRepository.findById(id);
    }

    // Get vehicle by license plate
    public VehicleResponseDTO getVehicleByLicensePlate(@NotNull String licensePlate) {
        Optional<Vehicle> vehicle = vehicleRepository.findByLicensePlate(licensePlate);
        return vehicle.map(this::convertToResponseDTO).orElse(null);
    }

    // Get vehicles by type
    public List<VehicleResponseDTO> getVehiclesByType(@NotNull VehicleType vehicleType) {
        return vehicleRepository.findByVehicleType(vehicleType)
                .stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());
    }

    // Get vehicles by user ID
    public List<VehicleResponseDTO> getVehiclesByUserId(@NotNull Long userId) {
        return vehicleRepository.findByUserId(userId)
                .stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());
    }
    
    // Get user vehicles as entities (for enhanced controllers)
    public List<Vehicle> getUserVehicles(@NotNull Long userId) {
        return vehicleRepository.findByUserId(userId);
    }

    // Get vehicles by user ID and type
    public List<VehicleResponseDTO> getVehiclesByUserIdAndType(@NotNull Long userId, @NotNull VehicleType vehicleType) {
        return vehicleRepository.findByUserIdAndVehicleType(userId, vehicleType)
                .stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());
    }

    // FASTag-specific methods removed in Schema B (wallet moved to User)

    // ===== NEW METHODS FOR VEHICLE DISPLAY FUNCTIONALITY =====

    // Get all vehicles as entities (for display templates)
    public List<Vehicle> findAllVehicles() {
        return vehicleRepository.findAllOrderByCreatedAtDesc();
    }

    // Find vehicle by registration number (alias for license plate)
    public Optional<Vehicle> findByRegistrationNumber(String regNumber) {
        return vehicleRepository.findByRegistrationNumber(regNumber);
    }

    // Search vehicles by vehicle type (case-insensitive)
    public List<Vehicle> searchByVehicleType(String vehicleType) {
        if (vehicleType == null || vehicleType.trim().isEmpty()) {
            return findAllVehicles();
        }
        return vehicleRepository.findByVehicleTypeContainingIgnoreCase(vehicleType.trim());
    }

    // Search vehicles by owner name (case-insensitive)
    public List<Vehicle> searchByOwnerName(String ownerName) {
        if (ownerName == null || ownerName.trim().isEmpty()) {
            return findAllVehicles();
        }
        return vehicleRepository.findByOwnerNameContainingIgnoreCase(ownerName.trim());
    }

    // Find vehicles by year range
    public List<Vehicle> findByYearRange(Integer startYear, Integer endYear) {
        if (startYear == null && endYear == null) {
            return findAllVehicles();
        }
        
        if (startYear == null) startYear = 1900;
        if (endYear == null) endYear = LocalDateTime.now().getYear() + 1;
        
        return vehicleRepository.findByYearBetween(startYear, endYear);
    }

    // Combined search functionality
    public List<Vehicle> searchVehicles(String searchTerm) {
        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return findAllVehicles();
        }
        
        String trimmedTerm = searchTerm.trim();
        List<Vehicle> results = new ArrayList<>();
        
        // First try exact license plate match
        Optional<Vehicle> exactMatch = vehicleRepository.findByRegistrationNumber(trimmedTerm);
        if (exactMatch.isPresent()) {
            results.add(exactMatch.get());
            return results;
        }
        
        // Then search by various criteria and combine results
        List<Vehicle> allResults = new ArrayList<>();
        allResults.addAll(vehicleRepository.findByLicensePlateContaining(trimmedTerm));
        allResults.addAll(vehicleRepository.findByOwnerNameContainingIgnoreCase(trimmedTerm));
        allResults.addAll(vehicleRepository.findByVehicleTypeContainingIgnoreCase(trimmedTerm));
        allResults.addAll(vehicleRepository.findByMakeContainingIgnoreCase(trimmedTerm));
        allResults.addAll(vehicleRepository.findByModelContainingIgnoreCase(trimmedTerm));
        
        // Remove duplicates and return
        return allResults.stream()
                .distinct()
                .collect(Collectors.toList());
    }

    // Advanced search with multiple criteria
    public List<Vehicle> advancedSearch(String licensePlate, String vehicleType, String make, 
                                      String model, Integer year, Long userId) {
        VehicleType enumType = null;
        if (vehicleType != null && !vehicleType.trim().isEmpty()) {
            try {
                enumType = VehicleType.valueOf(vehicleType.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                // Invalid vehicle type, ignore
            }
        }
        
        return vehicleRepository.findVehiclesByCriteria(
            licensePlate != null && !licensePlate.trim().isEmpty() ? licensePlate.trim() : null,
            enumType,
            make != null && !make.trim().isEmpty() ? make.trim() : null,
            model != null && !model.trim().isEmpty() ? model.trim() : null,
            year,
            userId
        );
    }

    // Get vehicle statistics
    public long getTotalVehicleCount() {
        return vehicleRepository.getTotalVehicleCount();
    }

    public long getDistinctOwnerCount() {
        return vehicleRepository.getDistinctOwnerCount();
    }

    public List<Object[]> getVehicleCountByYear() {
        return vehicleRepository.getVehicleCountByYear();
    }

    public List<Object[]> getVehicleCountByType() {
        return vehicleRepository.getVehicleCountByType();
    }

    public List<Object[]> getVehicleCountByMake() {
        return vehicleRepository.getVehicleCountByMake();
    }

    // Get recently added vehicles (last 30 days)
    public List<Vehicle> getRecentlyAddedVehicles() {
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
        return vehicleRepository.findRecentlyAddedVehicles(thirtyDaysAgo);
    }

    // Find vehicles with missing details
    public List<Vehicle> getVehiclesWithMissingDetails() {
        return vehicleRepository.findVehiclesWithMissingDetails();
    }

    // Pagination support
    public Page<Vehicle> findAllVehiclesPaginated(Pageable pageable) {
        return vehicleRepository.findAllVehiclesPaginated(pageable);
    }

    public Page<Vehicle> searchVehiclesPaginated(String searchTerm, Pageable pageable) {
        return vehicleRepository.searchVehiclesPaginated(searchTerm, pageable);
    }

    // ===== EXISTING CRUD AND BUSINESS LOGIC METHODS =====

    // Create new vehicle
    public VehicleResponseDTO createVehicle(@Valid VehicleRequestDTO vehicleRequestDTO) {
        // Validate license plate format
        String licensePlate = vehicleRequestDTO.getLicensePlate().trim().toUpperCase();
        if (!isValidLicensePlate(licensePlate)) {
            throw new IllegalArgumentException("Invalid license plate format. Expected format: State Code + District + Series + Number (e.g., MH12AB1234)");
        }
        
        // Check if license plate already exists
        if (vehicleRepository.existsByLicensePlate(licensePlate)) {
            throw new IllegalArgumentException("Vehicle with license plate " + licensePlate + " already exists");
        }

        // Check if user exists
        Optional<User> userOpt = userRepository.findById(vehicleRequestDTO.getUserId());
        if (userOpt.isEmpty()) {
            throw new IllegalArgumentException("User with ID " + vehicleRequestDTO.getUserId() + " not found");
        }

        // Check if user already has too many vehicles (optional limit)
        long vehicleCount = vehicleRepository.countByUserId(vehicleRequestDTO.getUserId());
        if (vehicleCount >= 10) { // Limit to 10 vehicles per user
            throw new IllegalArgumentException("Maximum number of vehicles (10) reached for this user");
        }

        Vehicle vehicle = convertRequestToEntity(vehicleRequestDTO);
        vehicle.setLicensePlate(licensePlate); // Ensure uppercase
        vehicle.setUser(userOpt.get());
        
        // FASTag fields removed in Schema B

        Vehicle savedVehicle = vehicleRepository.save(vehicle);
        return convertToResponseDTO(savedVehicle);
    }

    // Update existing vehicle
    public VehicleResponseDTO updateVehicle(@NotNull Long id, @Valid VehicleRequestDTO vehicleRequestDTO) {
        Optional<Vehicle> existingVehicleOpt = vehicleRepository.findById(id);
        
        if (existingVehicleOpt.isEmpty()) {
            throw new IllegalArgumentException("Vehicle with ID " + id + " not found");
        }

        Vehicle existingVehicle = existingVehicleOpt.get();
        
        // Validate license plate format if it's being changed
        String newLicensePlate = vehicleRequestDTO.getLicensePlate().trim().toUpperCase();
        if (!newLicensePlate.equals(existingVehicle.getLicensePlate())) {
            if (!isValidLicensePlate(newLicensePlate)) {
                throw new IllegalArgumentException("Invalid license plate format. Expected format: State Code + District + Series + Number (e.g., MH12AB1234)");
            }
            
            // Check if new license plate already exists
            if (vehicleRepository.existsByLicensePlate(newLicensePlate)) {
                throw new IllegalArgumentException("Vehicle with license plate " + newLicensePlate + " already exists");
            }
        }

        // If user ID is being changed, check if new user exists
        if (!vehicleRequestDTO.getUserId().equals(existingVehicle.getUserId())) {
            Optional<User> newUserOpt = userRepository.findById(vehicleRequestDTO.getUserId());
            if (newUserOpt.isEmpty()) {
                throw new IllegalArgumentException("User with ID " + vehicleRequestDTO.getUserId() + " not found");
            }
            existingVehicle.setUser(newUserOpt.get());
        }

        // Update fields
        existingVehicle.setLicensePlate(newLicensePlate);
        existingVehicle.setVehicleType(vehicleRequestDTO.getVehicleType());
        
        // Note: VehicleRequestDTO only has basic fields, additional fields not supported
        
        // FASTag fields removed in Schema B

        Vehicle updatedVehicle = vehicleRepository.save(existingVehicle);
        return convertToResponseDTO(updatedVehicle);
    }

    // FASTag operations removed in Schema B

    // Delete vehicle by ID
    public boolean deleteVehicle(@NotNull Long id) {
        if (!vehicleRepository.existsById(id)) {
            throw new IllegalArgumentException("Vehicle with ID " + id + " not found");
        }
        vehicleRepository.deleteById(id);
        return true;
    }

    // Check if vehicle exists by ID
    public boolean vehicleExists(@NotNull Long id) {
        return vehicleRepository.existsById(id);
    }

    // Check if license plate exists
    public boolean licensePlateExists(@NotNull String licensePlate) {
        return vehicleRepository.existsByLicensePlate(licensePlate);
    }
    
    // Save vehicle entity (for enhanced controllers)
    public Vehicle saveVehicle(@NotNull Vehicle vehicle) {
        return vehicleRepository.save(vehicle);
    }

    // Get count of vehicles by type
    public long getCountByType(@NotNull VehicleType vehicleType) {
        return vehicleRepository.countByVehicleType(vehicleType);
    }

    // Get count of vehicles by user
    public long getCountByUserId(@NotNull Long userId) {
        return vehicleRepository.countByUserId(userId);
    }

    // Get all vehicle types
    public VehicleType[] getAllVehicleTypes() {
        return VehicleType.values();
    }

    // Validate vehicle for transaction (used by other services)
    public boolean validateVehicleForTransaction(@NotNull String licensePlate, @NotNull Double tollAmount) {
        // In Schema B, wallet is on User; here we just ensure the vehicle exists
        return vehicleRepository.findByLicensePlate(licensePlate).isPresent();
    }

    // ===== VALIDATION METHODS =====

    // Validate license plate format
    private boolean isValidLicensePlate(String licensePlate) {
        if (licensePlate == null || licensePlate.trim().isEmpty()) {
            return false;
        }
        
        // Indian license plate format: State Code (2 letters) + District (2 digits) + Series (1-2 letters) + Number (4 digits)
        String pattern = "^[A-Z]{2}[0-9]{2}[A-Z]{1,2}[0-9]{4}$";
        return licensePlate.matches(pattern);
    }

    // ===== CONVERSION METHODS =====

    // Convert Entity to Response DTO
    private VehicleResponseDTO convertToResponseDTO(Vehicle vehicle) {
        VehicleResponseDTO dto = new VehicleResponseDTO();
        dto.setId(vehicle.getId());
        dto.setLicensePlate(vehicle.getLicensePlate());
        dto.setVehicleType(vehicle.getVehicleType());
        dto.setFastagBalance(null);
        dto.setFastagEnabled(null);
        dto.setUserId(vehicle.getUserId());
        
        // Note: VehicleResponseDTO only has basic fields
        
        // Set user name if user is available
        if (vehicle.getUser() != null) {
            dto.setUserName(vehicle.getUser().getUsername());
        }
        
        return dto;
    }


    // Convert Request DTO to Entity
    private Vehicle convertRequestToEntity(VehicleRequestDTO vehicleRequestDTO) {
        Vehicle vehicle = new Vehicle();
        vehicle.setLicensePlate(vehicleRequestDTO.getLicensePlate());
        vehicle.setVehicleType(vehicleRequestDTO.getVehicleType());
        // FASTag fields removed in Schema B
        
        // Note: VehicleRequestDTO only has basic fields
        
        return vehicle;
    }

}