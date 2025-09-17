package com.example.toll_plaza_system.entity;

/**
 * Enum representing different fuel types for vehicles
 */
public enum FuelType {
    PETROL("Petrol", "Gasoline powered vehicle"),
    DIESEL("Diesel", "Diesel powered vehicle"),
    CNG("CNG", "Compressed Natural Gas powered vehicle"),
    LPG("LPG", "Liquefied Petroleum Gas powered vehicle"),
    ELECTRIC("Electric", "Battery electric vehicle"),
    HYBRID_PETROL("Hybrid (Petrol)", "Petrol-electric hybrid vehicle"),
    HYBRID_DIESEL("Hybrid (Diesel)", "Diesel-electric hybrid vehicle"),
    HYDROGEN("Hydrogen", "Hydrogen fuel cell vehicle"),
    ETHANOL("Ethanol", "Ethanol blended fuel vehicle"),
    BIO_DIESEL("Bio-Diesel", "Biodiesel powered vehicle"),
    OTHER("Other", "Other fuel type");

    private final String displayName;
    private final String description;

    FuelType(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    /**
     * Check if the fuel type is environment friendly
     */
    public boolean isEcoFriendly() {
        return this == ELECTRIC || this == HYDROGEN || this == CNG || 
               this == HYBRID_PETROL || this == HYBRID_DIESEL || this == BIO_DIESEL;
    }

    /**
     * Check if the vehicle qualifies for green tax benefits
     */
    public boolean qualifiesForGreenBenefit() {
        return this == ELECTRIC || this == HYDROGEN || this == CNG;
    }

    /**
     * Get emission category for toll pricing
     */
    public String getEmissionCategory() {
        return switch (this) {
            case ELECTRIC, HYDROGEN -> "ZERO_EMISSION";
            case CNG, LPG, HYBRID_PETROL, HYBRID_DIESEL, BIO_DIESEL -> "LOW_EMISSION";
            case PETROL, ETHANOL -> "MEDIUM_EMISSION";
            case DIESEL -> "HIGH_EMISSION";
            case OTHER -> "UNKNOWN";
        };
    }

    /**
     * Get discount percentage for eco-friendly vehicles
     */
    public double getEcoDiscountPercentage() {
        return switch (this) {
            case ELECTRIC, HYDROGEN -> 0.20; // 20% discount
            case CNG, LPG -> 0.15; // 15% discount
            case HYBRID_PETROL, HYBRID_DIESEL, BIO_DIESEL -> 0.10; // 10% discount
            default -> 0.0; // No discount
        };
    }
}
