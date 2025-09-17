package com.example.toll_plaza_system.dto;

import com.example.toll_plaza_system.entity.VehicleType;

/**
 * DTO for vehicle API responses
 */
public class VehicleResponseDTO {
    private Long id;
    private String licensePlate;
    private VehicleType vehicleType;
    private String vehicleTypeDisplayName;
    private Double fastagBalance;
    private Boolean fastagEnabled;
    private Long userId;
    private String userName;
    private Boolean canUseFastag;

    // Default constructor
    public VehicleResponseDTO() {}

    // Constructor with all parameters
    public VehicleResponseDTO(Long id, String licensePlate, VehicleType vehicleType, 
                            Double fastagBalance, Boolean fastagEnabled, Long userId, String userName) {
        this.id = id;
        this.licensePlate = licensePlate;
        this.vehicleType = vehicleType;
        this.vehicleTypeDisplayName = vehicleType != null ? vehicleType.getDisplayName() : null;
        this.fastagBalance = fastagBalance;
        this.fastagEnabled = fastagEnabled;
        this.userId = userId;
        this.userName = userName;
        this.canUseFastag = calculateCanUseFastag();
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
        this.vehicleTypeDisplayName = vehicleType != null ? vehicleType.getDisplayName() : null;
    }

    public String getVehicleTypeDisplayName() {
        return vehicleTypeDisplayName;
    }

    public void setVehicleTypeDisplayName(String vehicleTypeDisplayName) {
        this.vehicleTypeDisplayName = vehicleTypeDisplayName;
    }

    public Double getFastagBalance() {
        return fastagBalance;
    }

    public void setFastagBalance(Double fastagBalance) {
        this.fastagBalance = fastagBalance;
        this.canUseFastag = calculateCanUseFastag();
    }

    public Boolean getFastagEnabled() {
        return fastagEnabled;
    }

    public void setFastagEnabled(Boolean fastagEnabled) {
        this.fastagEnabled = fastagEnabled;
        this.canUseFastag = calculateCanUseFastag();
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

    public Boolean getCanUseFastag() {
        return canUseFastag;
    }

    public void setCanUseFastag(Boolean canUseFastag) {
        this.canUseFastag = canUseFastag;
    }

    // Utility method
    private Boolean calculateCanUseFastag() {
        return fastagEnabled != null && fastagEnabled && fastagBalance != null && fastagBalance > 0;
    }

    @Override
    public String toString() {
        return "VehicleResponseDTO{" +
                "id=" + id +
                ", licensePlate='" + licensePlate + '\'' +
                ", vehicleType=" + vehicleType +
                ", vehicleTypeDisplayName='" + vehicleTypeDisplayName + '\'' +
                ", fastagBalance=" + fastagBalance +
                ", fastagEnabled=" + fastagEnabled +
                ", userId=" + userId +
                ", userName='" + userName + '\'' +
                ", canUseFastag=" + canUseFastag +
                '}';
    }
}