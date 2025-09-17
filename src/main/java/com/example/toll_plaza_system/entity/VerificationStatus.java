package com.example.toll_plaza_system.entity;

/**
 * Enum representing the verification status of a vehicle through government databases
 */
public enum VerificationStatus {
    PENDING("Pending", "Verification is pending"),
    IN_PROGRESS("In Progress", "Verification is being processed"),
    VERIFIED("Verified", "Vehicle is successfully verified"),
    FAILED("Failed", "Verification failed - invalid details"),
    EXPIRED("Expired", "Verification has expired"),
    REJECTED("Rejected", "Vehicle registration rejected by authorities"),
    BLOCKED("Blocked", "Vehicle is blocked/blacklisted");

    private final String displayName;
    private final String description;

    VerificationStatus(String displayName, String description) {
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
     * Check if the vehicle is verified and can be used for toll payments
     */
    public boolean isVerified() {
        return this == VERIFIED;
    }

    /**
     * Check if the status allows toll transactions
     */
    public boolean canMakeTransactions() {
        return this == VERIFIED || this == PENDING;
    }

    /**
     * Check if verification needs renewal
     */
    public boolean needsRenewal() {
        return this == EXPIRED || this == FAILED;
    }

    /**
     * Get color code for UI display
     */
    public String getColorCode() {
        return switch (this) {
            case VERIFIED -> "success";
            case PENDING, IN_PROGRESS -> "warning";
            case FAILED, REJECTED, BLOCKED -> "danger";
            case EXPIRED -> "info";
        };
    }
}
