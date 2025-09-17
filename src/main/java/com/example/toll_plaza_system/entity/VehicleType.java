// src/main/java/com/example/toll_plaza_system/entity/VehicleType.java

package com.example.toll_plaza_system.entity;

public enum VehicleType {
    CAR("Car"),
    TRUCK("Truck"),
    BUS("Bus"),
    MOTORCYCLE("Motorcycle"),
    AUTO_RICKSHAW("Auto Rickshaw");

    private final String displayName;

    VehicleType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    // Helper method to create VehicleType from string (for backward compatibility)
    public static VehicleType fromString(String vehicleTypeStr) {
        if (vehicleTypeStr == null || vehicleTypeStr.trim().isEmpty()) {
            throw new IllegalArgumentException("Vehicle type cannot be null or empty");
        }
        
        String normalized = vehicleTypeStr.trim().toUpperCase().replace(" ", "_");
        for (VehicleType type : values()) {
            if (type.name().equals(normalized)) {
                return type;
            }
        }
        
        throw new IllegalArgumentException("Invalid vehicle type: " + vehicleTypeStr);
    }
}