package com.example.toll_plaza_system.entity;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

@Entity
@Table(name = "vehicles")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Vehicle {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotBlank(message = "License plate is required")
    // @Pattern(regexp = "^[A-Z]{2}[0-9]{2}[A-Z]{1,2}[0-9]{4}$", 
    //          message = "Invalid license plate format (e.g., MH12AB1234)")
    @Column(name = "license_plate", nullable = false, unique = true)
    private String licensePlate;

    // FASTag/Tag number for electronic toll collection
    @Column(name = "tag_number", unique = true, nullable = true)
    private String tagNumber;
    
    // Vehicle number (alternative to license plate)
    @Column(name = "vehicle_no", unique = true, nullable = true)
    private String vehicleNo;
    
    // Vehicle verification status through government databases
    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false)
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;
    
    // Government database verification reference ID
    @Column(name = "govt_verification_ref")
    private String govtVerificationRef;
    
    // Registration certificate document path/URL
    @Column(name = "rc_document_path")
    private String rcDocumentPath;
    
    // Insurance details
    @Column(name = "insurance_company")
    private String insuranceCompany;
    
    @Column(name = "insurance_policy_number")
    private String insurancePolicyNumber;
    
    @Column(name = "insurance_expiry_date")
    private LocalDateTime insuranceExpiryDate;
    
    // PUC (Pollution Under Control) certificate details
    @Column(name = "puc_certificate_number")
    private String pucCertificateNumber;
    
    @Column(name = "puc_expiry_date")
    private LocalDateTime pucExpiryDate;
    
    // Vehicle owner details (may differ from app user)
    @Column(name = "owner_name")
    private String ownerName;
    
    @Column(name = "owner_phone")
    private String ownerPhone;
    
    // Vehicle registration details
    @Column(name = "registration_state")
    private String registrationState;
    
    @Column(name = "registration_rto")
    private String registrationRto;
    
    @Column(name = "registration_date")
    private LocalDateTime registrationDate;
    
    // Engine and chassis details
    @Column(name = "engine_number")
    private String engineNumber;
    
    @Column(name = "chassis_number")
    private String chassisNumber;
    
    // Fuel type
    @Enumerated(EnumType.STRING)
    @Column(name = "fuel_type")
    private FuelType fuelType;
    
    @NotNull(message = "Vehicle type is required")
    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false)
    private VehicleType vehicleType;
    
    // Additional fields for better display (optional - can be null)
    @Column(name = "make")
    private String make;
    
    @Column(name = "model")
    private String model;
    
    @Column(name = "vehicle_year")
    private Integer year;
    
    @Column(name = "color")
    private String color;
    
    // Timestamp fields
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    // Many vehicles belong to one user (Foreign Key)
    @NotNull(message = "User is required")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;
    
    // One vehicle can have many transactions
    @OneToMany(mappedBy = "vehicle", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnore
    private List<Transaction> transactions;
    
    // JPA lifecycle methods
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    // Constructors
    public Vehicle() {}
    
    public Vehicle(String licensePlate, VehicleType vehicleType, User user) {
        this.licensePlate = licensePlate;
        this.vehicleType = vehicleType;
        this.user = user;
    }
    
    // Alternative constructor without user (for cases where user is set separately)
    public Vehicle(String licensePlate, VehicleType vehicleType) {
        this.licensePlate = licensePlate;
        this.vehicleType = vehicleType;
    }
    
    // Removed FASTag-specific constructor in Schema B
    
    // Constructor with additional vehicle details
    public Vehicle(String licensePlate, VehicleType vehicleType, User user, String make, String model, Integer year, String color) {
        this.licensePlate = licensePlate;
        this.vehicleType = vehicleType;
        this.user = user;
        this.make = make;
        this.model = model;
        this.year = year;
        this.color = color;
    }
    
    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getLicensePlate() { return licensePlate; }
    public void setLicensePlate(String licensePlate) { this.licensePlate = licensePlate; }
    
    // Alias method for template compatibility
    public String getRegistrationNumber() { return licensePlate; }
    public void setRegistrationNumber(String registrationNumber) { this.licensePlate = registrationNumber; }
    
    public String getTagNumber() { return tagNumber; }
    public void setTagNumber(String tagNumber) { this.tagNumber = tagNumber; }
    
    public String getVehicleNo() { return vehicleNo; }
    public void setVehicleNo(String vehicleNo) { this.vehicleNo = vehicleNo; }
    
    public VerificationStatus getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(VerificationStatus verificationStatus) { this.verificationStatus = verificationStatus; }
    
    public String getGovtVerificationRef() { return govtVerificationRef; }
    public void setGovtVerificationRef(String govtVerificationRef) { this.govtVerificationRef = govtVerificationRef; }
    
    public String getRcDocumentPath() { return rcDocumentPath; }
    public void setRcDocumentPath(String rcDocumentPath) { this.rcDocumentPath = rcDocumentPath; }
    
    public String getInsuranceCompany() { return insuranceCompany; }
    public void setInsuranceCompany(String insuranceCompany) { this.insuranceCompany = insuranceCompany; }
    
    public String getInsurancePolicyNumber() { return insurancePolicyNumber; }
    public void setInsurancePolicyNumber(String insurancePolicyNumber) { this.insurancePolicyNumber = insurancePolicyNumber; }
    
    public LocalDateTime getInsuranceExpiryDate() { return insuranceExpiryDate; }
    public void setInsuranceExpiryDate(LocalDateTime insuranceExpiryDate) { this.insuranceExpiryDate = insuranceExpiryDate; }
    
    public String getPucCertificateNumber() { return pucCertificateNumber; }
    public void setPucCertificateNumber(String pucCertificateNumber) { this.pucCertificateNumber = pucCertificateNumber; }
    
    public LocalDateTime getPucExpiryDate() { return pucExpiryDate; }
    public void setPucExpiryDate(LocalDateTime pucExpiryDate) { this.pucExpiryDate = pucExpiryDate; }
    
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    
    public String getOwnerPhone() { return ownerPhone; }
    public void setOwnerPhone(String ownerPhone) { this.ownerPhone = ownerPhone; }
    
    public String getRegistrationState() { return registrationState; }
    public void setRegistrationState(String registrationState) { this.registrationState = registrationState; }
    
    public String getRegistrationRto() { return registrationRto; }
    public void setRegistrationRto(String registrationRto) { this.registrationRto = registrationRto; }
    
    public LocalDateTime getRegistrationDate() { return registrationDate; }
    public void setRegistrationDate(LocalDateTime registrationDate) { this.registrationDate = registrationDate; }
    
    public String getEngineNumber() { return engineNumber; }
    public void setEngineNumber(String engineNumber) { this.engineNumber = engineNumber; }
    
    public String getChassisNumber() { return chassisNumber; }
    public void setChassisNumber(String chassisNumber) { this.chassisNumber = chassisNumber; }
    
    public FuelType getFuelType() { return fuelType; }
    public void setFuelType(FuelType fuelType) { this.fuelType = fuelType; }
    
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
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    
    public List<Transaction> getTransactions() { return transactions; }
    public void setTransactions(List<Transaction> transactions) { this.transactions = transactions; }
    
    // Utility method to get user ID directly
    public Long getUserId() {
        return user != null ? user.getId() : null;
    }
    
    // Utility method to get owner name for display (uses user's full name if available)
    public String getOwnerNameFromUser() {
        return user != null ? user.getFullName() : "Unknown";
    }
    
    // Method to get vehicle type as string for display
    public String getVehicleTypeDisplay() {
        return vehicleType != null ? vehicleType.getDisplayName() : "Unknown";
    }
    
    // FASTag helpers removed in Schema B (wallet is on User)
    
    // Utility method for display purposes
    public String getFullVehicleInfo() {
        StringBuilder info = new StringBuilder();
        if (make != null) info.append(make);
        if (model != null) {
            if (info.length() > 0) info.append(" ");
            info.append(model);
        }
        if (year != null) {
            if (info.length() > 0) info.append(" ");
            info.append("(").append(year).append(")");
        }
        return info.length() > 0 ? info.toString() : vehicleType.getDisplayName();
    }
    
    // Override toString method for better debugging
    @Override
    public String toString() {
        return "Vehicle{" +
                "id=" + id +
                ", licensePlate='" + licensePlate + '\'' +
                ", vehicleType=" + vehicleType +
                ", make='" + make + '\'' +
                ", model='" + model + '\'' +
                ", year=" + year +
                ", userId=" + (user != null ? user.getId() : null) +
                '}';
    }
    
    // Override equals and hashCode for proper entity comparison
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Vehicle vehicle = (Vehicle) o;
        return id != null && id.equals(vehicle.id);
    }
    
    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}