package com.example.toll_plaza_system.dto;

import com.example.toll_plaza_system.entity.VehicleType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * DTO for vehicle creation and update requests
 */
public class VehicleRequestDTO {
    
    @NotBlank(message = "License plate is required")
    @Pattern(regexp = "^[A-Z]{2}[0-9]{2}[A-Z]{1,2}[0-9]{4}$", 
             message = "Invalid license plate format (e.g., MH12AB1234)")
    private String licensePlate;
    
    @NotNull(message = "Vehicle type is required")
    private VehicleType vehicleType;
    
    @DecimalMin(value = "0.0", message = "FASTag balance cannot be negative")
    private Double fastagBalance = 0.0;
    
    private Boolean fastagEnabled = false;
    
    @NotNull(message = "User ID is required")
    private Long userId;

    // Default constructor
    public VehicleRequestDTO() {}

    // Constructor
    public VehicleRequestDTO(String licensePlate, VehicleType vehicleType, Long userId) {
        this.licensePlate = licensePlate;
        this.vehicleType = vehicleType;
        this.userId = userId;
    }

    // Full constructor
    public VehicleRequestDTO(String licensePlate, VehicleType vehicleType, Double fastagBalance, 
                           Boolean fastagEnabled, Long userId) {
        this.licensePlate = licensePlate;
        this.vehicleType = vehicleType;
        this.fastagBalance = fastagBalance;
        this.fastagEnabled = fastagEnabled;
        this.userId = userId;
    }

    // Getters and Setters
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

    @Override
    public String toString() {
        return "VehicleRequestDTO{" +
                "licensePlate='" + licensePlate + '\'' +
                ", vehicleType=" + vehicleType +
                ", fastagBalance=" + fastagBalance +
                ", fastagEnabled=" + fastagEnabled +
                ", userId=" + userId +
                '}';
    }
}