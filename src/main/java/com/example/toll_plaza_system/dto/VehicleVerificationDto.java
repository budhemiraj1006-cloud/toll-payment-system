package com.example.toll_plaza_system.dto;

import com.example.toll_plaza_system.entity.VerificationStatus;
import java.time.LocalDateTime;

/**
 * DTO for vehicle verification responses
 */
public class VehicleVerificationDto {
    
    private Long vehicleId;
    private VerificationStatus status;
    private String message;
    private String verificationRef;
    private LocalDateTime estimatedCompletionTime;
    private LocalDateTime lastUpdated;
    private String ownerName;
    private String registrationState;
    private String registrationRto;
    private LocalDateTime registrationDate;
    private String engineNumber;
    private String chassisNumber;
    private String fuelType;
    private String insuranceCompany;
    private LocalDateTime insuranceExpiryDate;
    private LocalDateTime pucExpiryDate;

    // Constructors
    public VehicleVerificationDto() {}

    // Builder pattern
    public static Builder builder() {
        return new Builder();
    }

    // Getters and Setters
    public Long getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Long vehicleId) {
        this.vehicleId = vehicleId;
    }

    public VerificationStatus getStatus() {
        return status;
    }

    public void setStatus(VerificationStatus status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getVerificationRef() {
        return verificationRef;
    }

    public void setVerificationRef(String verificationRef) {
        this.verificationRef = verificationRef;
    }

    public LocalDateTime getEstimatedCompletionTime() {
        return estimatedCompletionTime;
    }

    public void setEstimatedCompletionTime(LocalDateTime estimatedCompletionTime) {
        this.estimatedCompletionTime = estimatedCompletionTime;
    }

    public LocalDateTime getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(LocalDateTime lastUpdated) {
        this.lastUpdated = lastUpdated;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public String getRegistrationState() {
        return registrationState;
    }

    public void setRegistrationState(String registrationState) {
        this.registrationState = registrationState;
    }

    public String getRegistrationRto() {
        return registrationRto;
    }

    public void setRegistrationRto(String registrationRto) {
        this.registrationRto = registrationRto;
    }

    public LocalDateTime getRegistrationDate() {
        return registrationDate;
    }

    public void setRegistrationDate(LocalDateTime registrationDate) {
        this.registrationDate = registrationDate;
    }

    public String getEngineNumber() {
        return engineNumber;
    }

    public void setEngineNumber(String engineNumber) {
        this.engineNumber = engineNumber;
    }

    public String getChassisNumber() {
        return chassisNumber;
    }

    public void setChassisNumber(String chassisNumber) {
        this.chassisNumber = chassisNumber;
    }

    public String getFuelType() {
        return fuelType;
    }

    public void setFuelType(String fuelType) {
        this.fuelType = fuelType;
    }

    public String getInsuranceCompany() {
        return insuranceCompany;
    }

    public void setInsuranceCompany(String insuranceCompany) {
        this.insuranceCompany = insuranceCompany;
    }

    public LocalDateTime getInsuranceExpiryDate() {
        return insuranceExpiryDate;
    }

    public void setInsuranceExpiryDate(LocalDateTime insuranceExpiryDate) {
        this.insuranceExpiryDate = insuranceExpiryDate;
    }

    public LocalDateTime getPucExpiryDate() {
        return pucExpiryDate;
    }

    public void setPucExpiryDate(LocalDateTime pucExpiryDate) {
        this.pucExpiryDate = pucExpiryDate;
    }

    /**
     * Builder class
     */
    public static class Builder {
        private VehicleVerificationDto dto = new VehicleVerificationDto();

        public Builder vehicleId(Long vehicleId) {
            dto.vehicleId = vehicleId;
            return this;
        }

        public Builder status(VerificationStatus status) {
            dto.status = status;
            return this;
        }

        public Builder message(String message) {
            dto.message = message;
            return this;
        }

        public Builder verificationRef(String verificationRef) {
            dto.verificationRef = verificationRef;
            return this;
        }

        public Builder estimatedCompletionTime(LocalDateTime estimatedCompletionTime) {
            dto.estimatedCompletionTime = estimatedCompletionTime;
            return this;
        }

        public Builder lastUpdated(LocalDateTime lastUpdated) {
            dto.lastUpdated = lastUpdated;
            return this;
        }

        public Builder ownerName(String ownerName) {
            dto.ownerName = ownerName;
            return this;
        }

        public Builder registrationState(String registrationState) {
            dto.registrationState = registrationState;
            return this;
        }

        public Builder registrationRto(String registrationRto) {
            dto.registrationRto = registrationRto;
            return this;
        }

        public Builder registrationDate(LocalDateTime registrationDate) {
            dto.registrationDate = registrationDate;
            return this;
        }

        public Builder engineNumber(String engineNumber) {
            dto.engineNumber = engineNumber;
            return this;
        }

        public Builder chassisNumber(String chassisNumber) {
            dto.chassisNumber = chassisNumber;
            return this;
        }

        public Builder fuelType(String fuelType) {
            dto.fuelType = fuelType;
            return this;
        }

        public Builder insuranceCompany(String insuranceCompany) {
            dto.insuranceCompany = insuranceCompany;
            return this;
        }

        public Builder insuranceExpiryDate(LocalDateTime insuranceExpiryDate) {
            dto.insuranceExpiryDate = insuranceExpiryDate;
            return this;
        }

        public Builder pucExpiryDate(LocalDateTime pucExpiryDate) {
            dto.pucExpiryDate = pucExpiryDate;
            return this;
        }

        public VehicleVerificationDto build() {
            return dto;
        }
    }

    @Override
    public String toString() {
        return "VehicleVerificationDto{" +
                "vehicleId=" + vehicleId +
                ", status=" + status +
                ", message='" + message + '\'' +
                ", verificationRef='" + verificationRef + '\'' +
                ", lastUpdated=" + lastUpdated +
                '}';
    }
}
