package com.example.toll_plaza_system.dto;

import java.math.BigDecimal;

public class WalletPaymentRequest {
    
    private BigDecimal amount;
    
    private String description;
    
    private Long tollPlazaId;
    
    private Long vehicleId;
    
    private String customerEmail;
    
    private String customerPhone;
    
    // Additional metadata
    private String metadata;
    
    // Constructors
    public WalletPaymentRequest() {}
    
    public WalletPaymentRequest(BigDecimal amount, String description, Long tollPlazaId, Long vehicleId) {
        this.amount = amount;
        this.description = description;
        this.tollPlazaId = tollPlazaId;
        this.vehicleId = vehicleId;
    }
    
    // Getters and Setters
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    
    public String getDescription() {
        if (description != null && !description.trim().isEmpty()) {
            return description;
        }
        
        // Generate default description based on context
        if (tollPlazaId != null && vehicleId != null) {
            return "Toll payment - Plaza: " + tollPlazaId + ", Vehicle: " + vehicleId;
        } else if (tollPlazaId != null) {
            return "Toll payment - Plaza: " + tollPlazaId;
        } else {
            return "Wallet payment";
        }
    }
    public void setDescription(String description) { this.description = description; }
    
    public Long getTollPlazaId() { return tollPlazaId; }
    public void setTollPlazaId(Long tollPlazaId) { this.tollPlazaId = tollPlazaId; }
    
    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    
    public String getCustomerEmail() { return customerEmail; }
    public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }
    
    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }
    
    public String getMetadata() { return metadata; }
    public void setMetadata(String metadata) { this.metadata = metadata; }
}