package com.example.toll_plaza_system.dto;

import com.example.toll_plaza_system.entity.VehicleType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public class VehicleDTO {
    private Long id;
    
    @NotBlank(message = "License plate is required")
    @Pattern(regexp = "^[A-Z]{2}[0-9]{2}[A-Z]{1,2}[0-9]{4}$", 
             message = "Invalid license plate format (e.g., MH12AB1234)")
    private String licensePlate;
    
    @NotNull(message = "Vehicle type is required")
    private VehicleType vehicleType;
    
    @DecimalMin(value = "0.0", message = "FASTag balance cannot be negative")
    private Double fastagBalance;
    
    private Boolean fastagEnabled;
    
    @NotNull(message = "User ID is required")
    private Long userId;
    
    private String userName; // For display purposes (read-only)

    // Default constructor
    public VehicleDTO() {}

    // Constructor with all parameters
    public VehicleDTO(Long id, String licensePlate, VehicleType vehicleType, Double fastagBalance, 
                     Boolean fastagEnabled, Long userId, String userName) {
        this.id = id;
        this.licensePlate = licensePlate;
        this.vehicleType = vehicleType;
        this.fastagBalance = fastagBalance;
        this.fastagEnabled = fastagEnabled;
        this.userId = userId;
        this.userName = userName;
    }

    // Constructor without id (for creation)
    public VehicleDTO(String licensePlate, VehicleType vehicleType, Double fastagBalance, 
                     Boolean fastagEnabled, Long userId) {
        this.licensePlate = licensePlate;
        this.vehicleType = vehicleType;
        this.fastagBalance = fastagBalance;
        this.fastagEnabled = fastagEnabled;
        this.userId = userId;
    }

    // Constructor for basic vehicle creation (most common use case)
    public VehicleDTO(String licensePlate, VehicleType vehicleType, Long userId) {
        this.licensePlate = licensePlate;
        this.vehicleType = vehicleType;
        this.userId = userId;
        this.fastagEnabled = false; // Default to false
        this.fastagBalance = 0.0;   // Default to 0
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getLicensePlate() {
        return licensePlate;
    }

    public void setLicensePlate(String licensePlate) {
        this.licensePlate = licensePlate;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    public void setVehicleType(VehicleType vehicleType) {
        this.vehicleType = vehicleType;
    }

    public Double getFastagBalance() {
        return fastagBalance;
    }

    public void setFastagBalance(Double fastagBalance) {
        this.fastagBalance = fastagBalance;
    }

    public Boolean getFastagEnabled() {
        return fastagEnabled;
    }

    public void setFastagEnabled(Boolean fastagEnabled) {
        this.fastagEnabled = fastagEnabled;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    // Utility methods
    public boolean canUseFastag() {
        return fastagEnabled != null && fastagEnabled && fastagBalance != null && fastagBalance > 0;
    }

    // Helper method to set vehicle type from string (for backward compatibility)
    public void setVehicleTypeFromString(String vehicleTypeStr) {
        if (vehicleTypeStr != null && !vehicleTypeStr.trim().isEmpty()) {
            try {
                this.vehicleType = VehicleType.fromString(vehicleTypeStr);
            } catch (IllegalArgumentException e) {
                // Let validation handle the error
                this.vehicleType = null;
            }
        }
    }

    // Helper method to get vehicle type as string (for JSON serialization)
    public String getVehicleTypeAsString() {
        return vehicleType != null ? vehicleType.name() : null;
    }

    // Helper method to get vehicle type display name
    public String getVehicleTypeDisplayName() {
        return vehicleType != null ? vehicleType.getDisplayName() : null;
    }

    @Override
    public String toString() {
        return "VehicleDTO{" +
                "id=" + id +
                ", licensePlate='" + licensePlate + '\'' +
                ", vehicleType=" + vehicleType +
                ", fastagBalance=" + fastagBalance +
                ", fastagEnabled=" + fastagEnabled +
                ", userId=" + userId +
                ", userName='" + userName + '\'' +
                '}';
    }

    // Override equals and hashCode for proper comparison
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        VehicleDTO that = (VehicleDTO) o;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }
}