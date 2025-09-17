package com.example.toll_plaza_system.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.example.toll_plaza_system.entity.Transaction;
import com.fasterxml.jackson.annotation.JsonFormat;

public class PaymentResponse {
    private Long transactionId;
    private Transaction.PaymentStatus paymentStatus;  // Using your Transaction's PaymentStatus enum
    private String message;
    private BigDecimal amount;
    
    // Additional useful fields for toll payment system
    private String referenceNumber;      // Maps to transactionReference in Transaction
    private String vehicleNumber;
    private String tollPlazaName;
    private String paymentMode;          // Maps to paymentMethod in Transaction
    private BigDecimal discountApplied;
    private String paymentGatewayTransactionId;  // For gateway reference
    private String failureReason;
    
    // Additional fields for complete workflow
    private boolean success;
    private BigDecimal walletBalance;
    private String transactionReference;
    private LocalDateTime transactionTime;
    private String refundId;
    private BigDecimal refundAmount;
    
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime transactionDateTime;
    
    // Default constructor
    public PaymentResponse() {
        this.transactionDateTime = LocalDateTime.now();
    }
    
    // Constructor for success response
    public PaymentResponse(Long transactionId, Transaction.PaymentStatus paymentStatus, String message, 
                          BigDecimal amount, String referenceNumber) {
        this();
        this.transactionId = transactionId;
        this.paymentStatus = paymentStatus;
        this.message = message;
        this.amount = amount;
        this.referenceNumber = referenceNumber;
    }
    
    // Constructor for failure response
    public PaymentResponse(Transaction.PaymentStatus paymentStatus, String message) {
        this();
        this.paymentStatus = paymentStatus;
        this.message = message;
    }
    
    // Full constructor
    public PaymentResponse(Long transactionId, Transaction.PaymentStatus paymentStatus, String message, 
                          BigDecimal amount, String referenceNumber, String vehicleNumber, 
                          String tollPlazaName, String paymentMode, BigDecimal discountApplied) {
        this();
        this.transactionId = transactionId;
        this.paymentStatus = paymentStatus;
        this.message = message;
        this.amount = amount;
        this.referenceNumber = referenceNumber;
        this.vehicleNumber = vehicleNumber;
        this.tollPlazaName = tollPlazaName;
        this.paymentMode = paymentMode;
        this.discountApplied = discountApplied;
    }

    // Getters and Setters
    public Long getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(Long transactionId) {
        this.transactionId = transactionId;
    }

    public Transaction.PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(Transaction.PaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    // Backward compatibility method for String status
    public void setPaymentStatus(String paymentStatus) {
        try {
            this.paymentStatus = Transaction.PaymentStatus.valueOf(paymentStatus.toUpperCase());
        } catch (IllegalArgumentException e) {
            this.paymentStatus = Transaction.PaymentStatus.FAILED;
        }
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getReferenceNumber() {
        return referenceNumber;
    }

    public void setReferenceNumber(String referenceNumber) {
        this.referenceNumber = referenceNumber;
    }

    public String getVehicleNumber() {
        return vehicleNumber;
    }

    public void setVehicleNumber(String vehicleNumber) {
        this.vehicleNumber = vehicleNumber;
    }

    public String getTollPlazaName() {
        return tollPlazaName;
    }

    public void setTollPlazaName(String tollPlazaName) {
        this.tollPlazaName = tollPlazaName;
    }

    public String getPaymentMode() {
        return paymentMode;
    }

    public void setPaymentMode(String paymentMode) {
        this.paymentMode = paymentMode;
    }

    public BigDecimal getDiscountApplied() {
        return discountApplied;
    }

    public void setDiscountApplied(BigDecimal discountApplied) {
        this.discountApplied = discountApplied;
    }

    public LocalDateTime getTransactionDateTime() {
        return transactionDateTime;
    }

    public void setTransactionDateTime(LocalDateTime transactionDateTime) {
        this.transactionDateTime = transactionDateTime;
    }

    public String getPaymentGatewayTransactionId() {
        return paymentGatewayTransactionId;
    }

    public void setPaymentGatewayTransactionId(String paymentGatewayTransactionId) {
        this.paymentGatewayTransactionId = paymentGatewayTransactionId;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }

    // New getters and setters
    public void setSuccess(boolean success) {
        this.success = success;
    }

    public BigDecimal getWalletBalance() {
        return walletBalance;
    }

    public void setWalletBalance(BigDecimal walletBalance) {
        this.walletBalance = walletBalance;
    }

    public String getTransactionReference() {
        return transactionReference;
    }

    public void setTransactionReference(String transactionReference) {
        this.transactionReference = transactionReference;
    }

    public LocalDateTime getTransactionTime() {
        return transactionTime;
    }

    public void setTransactionTime(LocalDateTime transactionTime) {
        this.transactionTime = transactionTime;
    }

    public String getRefundId() {
        return refundId;
    }

    public void setRefundId(String refundId) {
        this.refundId = refundId;
    }

    public BigDecimal getRefundAmount() {
        return refundAmount;
    }

    public void setRefundAmount(BigDecimal refundAmount) {
        this.refundAmount = refundAmount;
    }

    // Utility methods using your Transaction's PaymentStatus enum
    public boolean isSuccess() {
        return Transaction.PaymentStatus.COMPLETED.equals(this.paymentStatus);
    }

    public boolean isFailure() {
        return Transaction.PaymentStatus.FAILED.equals(this.paymentStatus);
    }

    public boolean isPending() {
        return Transaction.PaymentStatus.PENDING.equals(this.paymentStatus);
    }

    public boolean isCancelled() {
        return Transaction.PaymentStatus.CANCELLED.equals(this.paymentStatus);
    }

    public boolean isRefunded() {
        return Transaction.PaymentStatus.REFUNDED.equals(this.paymentStatus);
    }

    @Override
    public String toString() {
        return "PaymentResponse{" +
                "transactionId=" + transactionId +
                ", paymentStatus=" + paymentStatus +
                ", message='" + message + '\'' +
                ", amount=" + amount +
                ", referenceNumber='" + referenceNumber + '\'' +
                ", vehicleNumber='" + vehicleNumber + '\'' +
                ", tollPlazaName='" + tollPlazaName + '\'' +
                ", paymentMode='" + paymentMode + '\'' +
                ", discountApplied=" + discountApplied +
                ", transactionDateTime=" + transactionDateTime +
                '}';
    }
}