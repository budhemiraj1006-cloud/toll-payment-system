package com.example.toll_plaza_system.dto;

import com.example.toll_plaza_system.entity.Transaction;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO class for admin transaction responses
 * Provides structured data with user, vehicle, and toll plaza information
 */
public class AdminTransactionDTO {
    private Long id;
    private BigDecimal amount;
    private String paymentStatus;
    private String transactionType;
    private LocalDateTime transactionTime;
    private String transactionReference;
    private String paymentGatewayTransactionId;
    private String paymentMethod;
    private String paymentGateway;
    
    // User information
    private Long userId;
    private String username;
    private String userFullName;
    private String userEmail;
    
    // Vehicle information
    private Long vehicleId;
    private String licensePlate;
    private String vehicleType;
    private String vehicleMake;
    private String vehicleModel;
    
    // Toll Plaza information
    private Long tollPlazaId;
    private String tollPlazaName;
    private String tollPlazaLocation;
    private String tollPlazaHighway;
    
    // Payment details
    private BigDecimal netAmount;
    private BigDecimal taxAmount;
    private BigDecimal gatewayFee;
    private String customerEmail;
    private String customerPhone;
    
    public AdminTransactionDTO() {}
    
    /**
     * Constructor to create DTO from Transaction entity
     */
    public AdminTransactionDTO(Transaction transaction) {
        this.id = transaction.getId();
        this.amount = transaction.getAmount();
        this.paymentStatus = transaction.getPaymentStatus() != null ? transaction.getPaymentStatus().toString() : "";
        this.transactionType = transaction.getTransactionType() != null ? transaction.getTransactionType().toString() : "";
        this.transactionTime = transaction.getTransactionTime();
        this.transactionReference = transaction.getTransactionReference();
        this.paymentGatewayTransactionId = transaction.getPaymentGatewayTransactionId();
        this.paymentMethod = transaction.getPaymentMethod();
        this.paymentGateway = transaction.getPaymentGateway();
        this.netAmount = transaction.getNetAmount();
        this.taxAmount = transaction.getTaxAmount();
        this.gatewayFee = transaction.getGatewayFee();
        this.customerEmail = transaction.getCustomerEmail();
        this.customerPhone = transaction.getCustomerPhone();
        
        // User information
        if (transaction.getUser() != null) {
            this.userId = transaction.getUser().getId();
            this.username = transaction.getUser().getUsername();
            this.userFullName = transaction.getUser().getFullName();
            this.userEmail = transaction.getUser().getEmail();
        }
        
        // Vehicle information
        if (transaction.getVehicle() != null) {
            this.vehicleId = transaction.getVehicle().getId();
            this.licensePlate = transaction.getVehicle().getLicensePlate();
            this.vehicleType = transaction.getVehicle().getVehicleType() != null ? 
                transaction.getVehicle().getVehicleType().toString() : "";
            this.vehicleMake = transaction.getVehicle().getMake();
            this.vehicleModel = transaction.getVehicle().getModel();
        }
        
        // Toll Plaza information
        if (transaction.getTollPlaza() != null) {
            this.tollPlazaId = transaction.getTollPlaza().getId();
            this.tollPlazaName = transaction.getTollPlaza().getName();
            this.tollPlazaLocation = transaction.getTollPlaza().getLocation();
            this.tollPlazaHighway = transaction.getTollPlaza().getHighway();
        }
    }
    
    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
    
    public String getTransactionType() { return transactionType; }
    public void setTransactionType(String transactionType) { this.transactionType = transactionType; }
    
    public LocalDateTime getTransactionTime() { return transactionTime; }
    public void setTransactionTime(LocalDateTime transactionTime) { this.transactionTime = transactionTime; }
    
    public String getTransactionReference() { return transactionReference; }
    public void setTransactionReference(String transactionReference) { this.transactionReference = transactionReference; }
    
    public String getPaymentGatewayTransactionId() { return paymentGatewayTransactionId; }
    public void setPaymentGatewayTransactionId(String paymentGatewayTransactionId) { 
        this.paymentGatewayTransactionId = paymentGatewayTransactionId; 
    }
    
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    
    public String getPaymentGateway() { return paymentGateway; }
    public void setPaymentGateway(String paymentGateway) { this.paymentGateway = paymentGateway; }
    
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public String getUserFullName() { return userFullName; }
    public void setUserFullName(String userFullName) { this.userFullName = userFullName; }
    
    public String getUserEmail() { return userEmail; }
    public void setUserEmail(String userEmail) { this.userEmail = userEmail; }
    
    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    
    public String getLicensePlate() { return licensePlate; }
    public void setLicensePlate(String licensePlate) { this.licensePlate = licensePlate; }
    
    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }
    
    public String getVehicleMake() { return vehicleMake; }
    public void setVehicleMake(String vehicleMake) { this.vehicleMake = vehicleMake; }
    
    public String getVehicleModel() { return vehicleModel; }
    public void setVehicleModel(String vehicleModel) { this.vehicleModel = vehicleModel; }
    
    public Long getTollPlazaId() { return tollPlazaId; }
    public void setTollPlazaId(Long tollPlazaId) { this.tollPlazaId = tollPlazaId; }
    
    public String getTollPlazaName() { return tollPlazaName; }
    public void setTollPlazaName(String tollPlazaName) { this.tollPlazaName = tollPlazaName; }
    
    public String getTollPlazaLocation() { return tollPlazaLocation; }
    public void setTollPlazaLocation(String tollPlazaLocation) { this.tollPlazaLocation = tollPlazaLocation; }
    
    public String getTollPlazaHighway() { return tollPlazaHighway; }
    public void setTollPlazaHighway(String tollPlazaHighway) { this.tollPlazaHighway = tollPlazaHighway; }
    
    public BigDecimal getNetAmount() { return netAmount; }
    public void setNetAmount(BigDecimal netAmount) { this.netAmount = netAmount; }
    
    public BigDecimal getTaxAmount() { return taxAmount; }
    public void setTaxAmount(BigDecimal taxAmount) { this.taxAmount = taxAmount; }
    
    public BigDecimal getGatewayFee() { return gatewayFee; }
    public void setGatewayFee(BigDecimal gatewayFee) { this.gatewayFee = gatewayFee; }
    
    public String getCustomerEmail() { return customerEmail; }
    public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }
    
    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }
}
