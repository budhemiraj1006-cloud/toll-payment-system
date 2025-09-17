package com.example.toll_plaza_system.dto;

import com.example.toll_plaza_system.entity.WalletTransaction.WalletTransactionStatus;
import com.example.toll_plaza_system.entity.WalletTransaction.WalletTransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class WalletTransactionResponse {
    
    private Long id;
    private String transactionId;
    private Long userId;
    private BigDecimal amount;
    private WalletTransactionType transactionType;
    private WalletTransactionStatus status;
    private BigDecimal balanceBefore;
    private BigDecimal balanceAfter;
    private String description;
    
    // Payment gateway details
    private String paymentGateway;
    private String gatewayTransactionId;
    private String gatewayOrderId;
    private String gatewayPaymentId;
    
    // Related entities
    private Long tollPlazaId;
    private String tollPlazaName;
    private Long vehicleId;
    private String vehicleNumber;
    private String referenceTransactionId;
    
    // Timestamps
    private LocalDateTime createdAt;
    private LocalDateTime processedAt;
    private LocalDateTime updatedAt;
    
    // Additional metadata
    private String failureReason;
    private String customerEmail;
    private String customerPhone;
    private String metadata;
    
    // Display fields
    private String formattedAmount;
    private String formattedBalanceBefore;
    private String formattedBalanceAfter;
    private String displayStatus;
    private String displayType;
    private String relativeTime;
    
    // Constructors
    public WalletTransactionResponse() {}
    
    // Helper methods
    public String getFormattedAmount() {
        return "₹" + (amount != null ? amount.toString() : "0.00");
    }
    
    public String getFormattedBalanceBefore() {
        return "₹" + (balanceBefore != null ? balanceBefore.toString() : "0.00");
    }
    
    public String getFormattedBalanceAfter() {
        return "₹" + (balanceAfter != null ? balanceAfter.toString() : "0.00");
    }
    
    public String getDisplayStatus() {
        if (status == null) return "Unknown";
        
        switch (status) {
            case COMPLETED: return "Completed";
            case PENDING: return "Pending";
            case FAILED: return "Failed";
            case CANCELLED: return "Cancelled";
            case REVERSED: return "Reversed";
            default: return status.toString();
        }
    }
    
    public String getDisplayType() {
        if (transactionType == null) return "Unknown";
        
        switch (transactionType) {
            case TOP_UP: return "Top Up";
            case DEDUCTION: return "Payment";
            case REFUND: return "Refund";
            case ADJUSTMENT: return "Adjustment";
            case TRANSFER_IN: return "Transfer In";
            case TRANSFER_OUT: return "Transfer Out";
            default: return transactionType.toString().replace("_", " ");
        }
    }
    
    public boolean isCredit() {
        return transactionType == WalletTransactionType.TOP_UP || 
               transactionType == WalletTransactionType.REFUND ||
               transactionType == WalletTransactionType.TRANSFER_IN ||
               (transactionType == WalletTransactionType.ADJUSTMENT && 
                balanceAfter != null && balanceBefore != null && 
                balanceAfter.compareTo(balanceBefore) > 0);
    }
    
    public boolean isDebit() {
        return !isCredit();
    }
    
    public String getCssClass() {
        if (status == WalletTransactionStatus.FAILED || status == WalletTransactionStatus.CANCELLED) {
            return "transaction-failed";
        } else if (status == WalletTransactionStatus.PENDING) {
            return "transaction-pending";
        } else if (isCredit()) {
            return "transaction-credit";
        } else {
            return "transaction-debit";
        }
    }
    
    public String getIcon() {
        if (transactionType == WalletTransactionType.TOP_UP) {
            return "fas fa-plus-circle text-success";
        } else if (transactionType == WalletTransactionType.DEDUCTION) {
            return "fas fa-minus-circle text-danger";
        } else if (transactionType == WalletTransactionType.REFUND) {
            return "fas fa-undo text-info";
        } else {
            return "fas fa-exchange-alt text-secondary";
        }
    }
    
    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
    
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    
    public WalletTransactionType getTransactionType() { return transactionType; }
    public void setTransactionType(WalletTransactionType transactionType) { this.transactionType = transactionType; }
    
    public WalletTransactionStatus getStatus() { return status; }
    public void setStatus(WalletTransactionStatus status) { this.status = status; }
    
    public BigDecimal getBalanceBefore() { return balanceBefore; }
    public void setBalanceBefore(BigDecimal balanceBefore) { this.balanceBefore = balanceBefore; }
    
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public void setBalanceAfter(BigDecimal balanceAfter) { this.balanceAfter = balanceAfter; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public String getPaymentGateway() { return paymentGateway; }
    public void setPaymentGateway(String paymentGateway) { this.paymentGateway = paymentGateway; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    
    public String getGatewayTransactionId() { return gatewayTransactionId; }
    public void setGatewayTransactionId(String gatewayTransactionId) { this.gatewayTransactionId = gatewayTransactionId; }
    
    public String getGatewayOrderId() { return gatewayOrderId; }
    public void setGatewayOrderId(String gatewayOrderId) { this.gatewayOrderId = gatewayOrderId; }
    
    public Long getTollPlazaId() { return tollPlazaId; }
    public void setTollPlazaId(Long tollPlazaId) { this.tollPlazaId = tollPlazaId; }
    
    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    
    public String getReferenceTransactionId() { return referenceTransactionId; }
    public void setReferenceTransactionId(String referenceTransactionId) { this.referenceTransactionId = referenceTransactionId; }
    
    public LocalDateTime getProcessedAt() { return processedAt; }
    public void setProcessedAt(LocalDateTime processedAt) { this.processedAt = processedAt; }
    
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
    
    public String getMetadata() { return metadata; }
    public void setMetadata(String metadata) { this.metadata = metadata; }
    
    // Static factory methods
    public static WalletTransactionResponse fromEntity(com.example.toll_plaza_system.entity.WalletTransaction transaction) {
        WalletTransactionResponse response = new WalletTransactionResponse();
        response.setId(transaction.getId());
        response.setTransactionId(transaction.getTransactionId());
        response.setUserId(transaction.getUser().getId());
        response.setAmount(transaction.getAmount());
        response.setTransactionType(transaction.getTransactionType());
        response.setStatus(transaction.getStatus());
        response.setBalanceBefore(transaction.getBalanceBefore());
        response.setBalanceAfter(transaction.getBalanceAfter());
        response.setDescription(transaction.getDescription());
        response.setPaymentGateway(transaction.getPaymentGateway());
        response.setGatewayTransactionId(transaction.getGatewayTransactionId());
        response.setGatewayOrderId(transaction.getGatewayOrderId());
        response.setTollPlazaId(transaction.getTollPlazaId());
        response.setVehicleId(transaction.getVehicleId());
        response.setReferenceTransactionId(transaction.getReferenceTransactionId());
        response.setCreatedAt(transaction.getCreatedAt());
        response.setProcessedAt(transaction.getProcessedAt());
        response.setUpdatedAt(transaction.getUpdatedAt());
        response.setFailureReason(transaction.getFailureReason());
        response.setMetadata(transaction.getMetadata());
        return response;
    }
}