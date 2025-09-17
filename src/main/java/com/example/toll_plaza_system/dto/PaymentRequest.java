package com.example.toll_plaza_system.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class PaymentRequest {
    
    @NotNull(message = "Toll plaza ID is required")
    @JsonProperty("tollPlazaId")
    private Long tollPlazaId;
    
    @NotNull(message = "Vehicle ID is required")
    @JsonProperty("vehicleId")
    private Long vehicleId;
    
    // Optional - can be derived from Vehicle entity, but useful for validation
    @JsonProperty("vehicleType")
    private String vehicleType;
    
    @NotBlank(message = "Payment method is required")
    @Pattern(regexp = "^(CASH|CARD|UPI|WALLET|FASTAG|NETBANKING)$", 
             message = "Payment method must be one of: CASH, CARD, UPI, WALLET, FASTAG, NETBANKING")
    @JsonProperty("paymentMethod")
    private String paymentMethod;
    
    @Size(max = 500, message = "Note cannot exceed 500 characters")
    @JsonProperty("note")
    private String note;
    
    // Additional useful fields for enhanced functionality
    @JsonProperty("userId")
    private Long userId; // Optional - for user context
    
    @JsonProperty("expectedAmount")
    private BigDecimal expectedAmount; // Optional - for validation
    
    @JsonProperty("discountCode")
    private String discountCode; // Optional - for promotions
    
    @JsonProperty("priority")
    private Boolean priority = false; // For priority processing
    
    @Size(max = 20, message = "Vehicle number cannot exceed 20 characters")
    @JsonProperty("vehicleNumber")
    private String vehicleNumber; // Optional - for validation
    
    // Default constructor
    public PaymentRequest() {}
    
    // Essential fields constructor
    public PaymentRequest(Long tollPlazaId, Long vehicleId, String paymentMethod) {
        this.tollPlazaId = tollPlazaId;
        this.vehicleId = vehicleId;
        this.paymentMethod = paymentMethod;
    }
    
    // Full constructor
    public PaymentRequest(Long tollPlazaId, Long vehicleId, String vehicleType, 
                         String paymentMethod, String note, Long userId) {
        this.tollPlazaId = tollPlazaId;
        this.vehicleId = vehicleId;
        this.vehicleType = vehicleType;
        this.paymentMethod = paymentMethod;
        this.note = note;
        this.userId = userId;
    }

    // Existing getters and setters
    public Long getTollPlazaId() {
        return tollPlazaId;
    }

    public void setTollPlazaId(Long tollPlazaId) {
        this.tollPlazaId = tollPlazaId;
    }

    public Long getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Long vehicleId) {
        this.vehicleId = vehicleId;
    }

    public String getVehicleType() {
        return vehicleType;
    }

    public void setVehicleType(String vehicleType) {
        this.vehicleType = vehicleType;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    // New getters and setters
    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public BigDecimal getExpectedAmount() {
        return expectedAmount;
    }

    public void setExpectedAmount(BigDecimal expectedAmount) {
        this.expectedAmount = expectedAmount;
    }

    public String getDiscountCode() {
        return discountCode;
    }

    public void setDiscountCode(String discountCode) {
        this.discountCode = discountCode;
    }

    public Boolean getPriority() {
        return priority;
    }

    public void setPriority(Boolean priority) {
        this.priority = priority != null ? priority : false;
    }

    public String getVehicleNumber() {
        return vehicleNumber;
    }

    public void setVehicleNumber(String vehicleNumber) {
        this.vehicleNumber = vehicleNumber;
    }

    // Utility methods
    public boolean isElectronicPayment() {
        return "UPI".equalsIgnoreCase(paymentMethod) || 
               "CARD".equalsIgnoreCase(paymentMethod) || 
               "WALLET".equalsIgnoreCase(paymentMethod) || 
               "FASTAG".equalsIgnoreCase(paymentMethod) || 
               "NETBANKING".equalsIgnoreCase(paymentMethod);
    }

    public boolean isCashPayment() {
        return "CASH".equalsIgnoreCase(paymentMethod);
    }

    public boolean isPriorityProcessing() {
        return Boolean.TRUE.equals(priority);
    }

    public boolean hasDiscountCode() {
        return discountCode != null && !discountCode.trim().isEmpty();
    }

    public boolean hasNote() {
        return note != null && !note.trim().isEmpty();
    }

    // Validation method
    public boolean isValid() {
        return tollPlazaId != null && 
               vehicleId != null && 
               paymentMethod != null && 
               !paymentMethod.trim().isEmpty();
    }

    @Override
    public String toString() {
        return "PaymentRequest{" +
                "tollPlazaId=" + tollPlazaId +
                ", vehicleId=" + vehicleId +
                ", vehicleType='" + vehicleType + '\'' +
                ", paymentMethod='" + paymentMethod + '\'' +
                ", note='" + note + '\'' +
                ", userId=" + userId +
                ", expectedAmount=" + expectedAmount +
                ", discountCode='" + discountCode + '\'' +
                ", priority=" + priority +
                ", vehicleNumber='" + vehicleNumber + '\'' +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PaymentRequest)) return false;
        PaymentRequest that = (PaymentRequest) o;
        return tollPlazaId.equals(that.tollPlazaId) && 
               vehicleId.equals(that.vehicleId) && 
               paymentMethod.equals(that.paymentMethod);
    }

    @Override
    public int hashCode() {
        int result = tollPlazaId != null ? tollPlazaId.hashCode() : 0;
        result = 31 * result + (vehicleId != null ? vehicleId.hashCode() : 0);
        result = 31 * result + (paymentMethod != null ? paymentMethod.hashCode() : 0);
        return result;
    }
}