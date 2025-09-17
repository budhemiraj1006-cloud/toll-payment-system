// TransactionHistoryDTO.java
package com.example.toll_plaza_system.dto;

import com.example.toll_plaza_system.entity.Transaction;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

public class TransactionHistoryDTO {
    private Long id;
    private Long userId;
    private String userName;
    private Long tollPlazaId;
    private String tollPlazaName;
    private String tollPlazaLocation; // Added for better context
    private Long vehicleId;
    private String vehicleNumber;
    private String vehicleType; // Added to display vehicle type
    
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime transactionDate;
    
    private Double amount;
    private Transaction.PaymentStatus transactionStatus;
    private String paymentMethod;
    private String referenceNumber;
    
    // Additional useful fields
    private Double tollRate; // Base rate for the vehicle type
    private String description; // Transaction description
    private String receiptNumber; // For receipt generation

    // Constructors
    public TransactionHistoryDTO() {}

    public TransactionHistoryDTO(Long id, Long userId, String userName, Long tollPlazaId, 
                                String tollPlazaName, String tollPlazaLocation, Long vehicleId, 
                                String vehicleNumber, String vehicleType, LocalDateTime transactionDate, 
                                Double amount, Transaction.PaymentStatus transactionStatus, String paymentMethod, 
                                String referenceNumber, Double tollRate, String description, 
                                String receiptNumber) {
        this.id = id;
        this.userId = userId;
        this.userName = userName;
        this.tollPlazaId = tollPlazaId;
        this.tollPlazaName = tollPlazaName;
        this.tollPlazaLocation = tollPlazaLocation;
        this.vehicleId = vehicleId;
        this.vehicleNumber = vehicleNumber;
        this.vehicleType = vehicleType;
        this.transactionDate = transactionDate;
        this.amount = amount;
        this.transactionStatus = transactionStatus;
        this.paymentMethod = paymentMethod;
        this.referenceNumber = referenceNumber;
        this.tollRate = tollRate;
        this.description = description;
        this.receiptNumber = receiptNumber;
    }

    // Simplified constructor for basic data
    public TransactionHistoryDTO(Long id, String vehicleNumber, String tollPlazaName, 
                                LocalDateTime transactionDate, Double amount, 
                                Transaction.PaymentStatus transactionStatus) {
        this.id = id;
        this.vehicleNumber = vehicleNumber;
        this.tollPlazaName = tollPlazaName;
        this.transactionDate = transactionDate;
        this.amount = amount;
        this.transactionStatus = transactionStatus;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public Long getTollPlazaId() { return tollPlazaId; }
    public void setTollPlazaId(Long tollPlazaId) { this.tollPlazaId = tollPlazaId; }

    public String getTollPlazaName() { return tollPlazaName; }
    public void setTollPlazaName(String tollPlazaName) { this.tollPlazaName = tollPlazaName; }

    public String getTollPlazaLocation() { return tollPlazaLocation; }
    public void setTollPlazaLocation(String tollPlazaLocation) { this.tollPlazaLocation = tollPlazaLocation; }

    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }

    public String getVehicleNumber() { return vehicleNumber; }
    public void setVehicleNumber(String vehicleNumber) { this.vehicleNumber = vehicleNumber; }

    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }

    public LocalDateTime getTransactionDate() { return transactionDate; }
    public void setTransactionDate(LocalDateTime transactionDate) { this.transactionDate = transactionDate; }

    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }

    public Transaction.PaymentStatus getTransactionStatus() { return transactionStatus; }
    public void setTransactionStatus(Transaction.PaymentStatus transactionStatus) { this.transactionStatus = transactionStatus; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public String getReferenceNumber() { return referenceNumber; }
    public void setReferenceNumber(String referenceNumber) { this.referenceNumber = referenceNumber; }

    public Double getTollRate() { return tollRate; }
    public void setTollRate(Double tollRate) { this.tollRate = tollRate; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getReceiptNumber() { return receiptNumber; }
    public void setReceiptNumber(String receiptNumber) { this.receiptNumber = receiptNumber; }

    // Utility methods
    public String getFormattedAmount() {
        return amount != null ? String.format("₹%.2f", amount) : "₹0.00";
    }

    public String getStatusDisplayName() {
        if (transactionStatus == null) return "Unknown";
        return transactionStatus.name().toLowerCase().replace('_', ' ');
    }

    // Override toString for debugging
    @Override
    public String toString() {
        return "TransactionHistoryDTO{" +
                "id=" + id +
                ", vehicleNumber='" + vehicleNumber + '\'' +
                ", tollPlazaName='" + tollPlazaName + '\'' +
                ", amount=" + amount +
                ", transactionStatus=" + transactionStatus +
                ", transactionDate=" + transactionDate +
                '}';
    }
}
