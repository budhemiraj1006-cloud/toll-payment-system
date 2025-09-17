package com.example.toll_plaza_system.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

public class WalletResponse {

    @JsonProperty("success")
    private boolean success;

    @JsonProperty("message")
    private String message;

    @JsonProperty("error")
    private String error;

    @JsonProperty("transactionId")
    private String transactionId;

    @JsonProperty("walletTransactionId")
    private String walletTransactionId;

    @JsonProperty("amount")
    private BigDecimal amount;

    @JsonProperty("balanceBefore")
    private BigDecimal balanceBefore;

    @JsonProperty("balanceAfter")
    private BigDecimal balanceAfter;

    @JsonProperty("currentBalance")
    private BigDecimal currentBalance;

    @JsonProperty("operationType")
    private String operationType; // TOP_UP, DEDUCTION, etc.

    @JsonProperty("paymentGateway")
    private String paymentGateway;

    @JsonProperty("gatewayOrderId")
    private String gatewayOrderId;

    @JsonProperty("gatewayPaymentId")
    private String gatewayPaymentId;

    @JsonProperty("paymentUrl")
    private String paymentUrl;

    @JsonProperty("qrCodeData")
    private String qrCodeData;

    @JsonProperty("status")
    private String status;

    @JsonProperty("description")
    private String description;

    @JsonProperty("timestamp")
    private LocalDateTime timestamp;

    @JsonProperty("gatewayData")
    private Map<String, Object> gatewayData;

    // Razorpay specific fields
    @JsonProperty("razorpayOrderId")
    private String razorpayOrderId;

    @JsonProperty("razorpayKey")
    private String razorpayKey;

    // Stripe specific fields
    @JsonProperty("clientSecret")
    private String clientSecret;

    @JsonProperty("publishableKey")
    private String publishableKey;

    // Constructors
    public WalletResponse() {
        this.timestamp = LocalDateTime.now();
    }

    public WalletResponse(boolean success, String message) {
        this();
        this.success = success;
        this.message = message;
    }

    // Static factory methods for common responses
    public static WalletResponse success(String message) {
        return new WalletResponse(true, message);
    }

    public static WalletResponse success(String message, BigDecimal amount, BigDecimal currentBalance) {
        WalletResponse response = new WalletResponse(true, message);
        response.setAmount(amount);
        response.setCurrentBalance(currentBalance);
        return response;
    }

    public static WalletResponse failure(String error) {
        WalletResponse response = new WalletResponse(false, null);
        response.setError(error);
        return response;
    }

    public static WalletResponse failure(String error, String message) {
        WalletResponse response = new WalletResponse(false, message);
        response.setError(error);
        return response;
    }

    public static WalletResponse insufficientBalance(BigDecimal available, BigDecimal required) {
        WalletResponse response = failure("INSUFFICIENT_BALANCE", 
            "Insufficient wallet balance. Available: ₹" + available + ", Required: ₹" + required);
        response.setCurrentBalance(available);
        return response;
    }

    public static WalletResponse topUpSuccess(String transactionId, BigDecimal amount, BigDecimal newBalance) {
        WalletResponse response = success("Wallet top-up initiated successfully");
        response.setTransactionId(transactionId);
        response.setAmount(amount);
        response.setCurrentBalance(newBalance);
        response.setOperationType("TOP_UP");
        return response;
    }

    public static WalletResponse deductionSuccess(BigDecimal amount, BigDecimal newBalance, String description) {
        WalletResponse response = success("Payment completed using wallet");
        response.setAmount(amount);
        response.setCurrentBalance(newBalance);
        response.setOperationType("DEDUCTION");
        response.setDescription(description);
        return response;
    }

    // Getters and Setters
    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public String getWalletTransactionId() {
        return walletTransactionId;
    }

    public void setWalletTransactionId(String walletTransactionId) {
        this.walletTransactionId = walletTransactionId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public BigDecimal getBalanceBefore() {
        return balanceBefore;
    }

    public void setBalanceBefore(BigDecimal balanceBefore) {
        this.balanceBefore = balanceBefore;
    }

    public BigDecimal getBalanceAfter() {
        return balanceAfter;
    }

    public void setBalanceAfter(BigDecimal balanceAfter) {
        this.balanceAfter = balanceAfter;
    }

    public BigDecimal getCurrentBalance() {
        return currentBalance;
    }

    public void setCurrentBalance(BigDecimal currentBalance) {
        this.currentBalance = currentBalance;
    }

    public String getOperationType() {
        return operationType;
    }

    public void setOperationType(String operationType) {
        this.operationType = operationType;
    }

    public String getPaymentGateway() {
        return paymentGateway;
    }

    public void setPaymentGateway(String paymentGateway) {
        this.paymentGateway = paymentGateway;
    }

    public String getGatewayOrderId() {
        return gatewayOrderId;
    }

    public void setGatewayOrderId(String gatewayOrderId) {
        this.gatewayOrderId = gatewayOrderId;
    }

    public String getGatewayPaymentId() {
        return gatewayPaymentId;
    }

    public void setGatewayPaymentId(String gatewayPaymentId) {
        this.gatewayPaymentId = gatewayPaymentId;
    }

    public String getPaymentUrl() {
        return paymentUrl;
    }

    public void setPaymentUrl(String paymentUrl) {
        this.paymentUrl = paymentUrl;
    }

    public String getQrCodeData() {
        return qrCodeData;
    }

    public void setQrCodeData(String qrCodeData) {
        this.qrCodeData = qrCodeData;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public Map<String, Object> getGatewayData() {
        return gatewayData;
    }

    public void setGatewayData(Map<String, Object> gatewayData) {
        this.gatewayData = gatewayData;
    }

    public String getRazorpayOrderId() {
        return razorpayOrderId;
    }

    public void setRazorpayOrderId(String razorpayOrderId) {
        this.razorpayOrderId = razorpayOrderId;
    }

    public String getRazorpayKey() {
        return razorpayKey;
    }

    public void setRazorpayKey(String razorpayKey) {
        this.razorpayKey = razorpayKey;
    }

    public String getClientSecret() {
        return clientSecret;
    }

    public void setClientSecret(String clientSecret) {
        this.clientSecret = clientSecret;
    }

    public String getPublishableKey() {
        return publishableKey;
    }

    public void setPublishableKey(String publishableKey) {
        this.publishableKey = publishableKey;
    }

    // Utility methods
    public void addGatewayData(String key, Object value) {
        if (this.gatewayData == null) {
            this.gatewayData = new java.util.HashMap<>();
        }
        this.gatewayData.put(key, value);
    }

    public boolean hasGatewayData() {
        return gatewayData != null && !gatewayData.isEmpty();
    }

    public boolean isRazorpayPayment() {
        return "RAZORPAY".equals(paymentGateway);
    }

    public boolean isStripePayment() {
        return "STRIPE".equals(paymentGateway);
    }

    public String getFormattedAmount() {
        return amount != null ? "₹" + amount.toString() : "₹0.00";
    }

    public String getFormattedBalance() {
        return currentBalance != null ? "₹" + currentBalance.toString() : "₹0.00";
    }

    @Override
    public String toString() {
        return "WalletResponse{" +
                "success=" + success +
                ", message='" + message + '\'' +
                ", error='" + error + '\'' +
                ", transactionId='" + transactionId + '\'' +
                ", amount=" + amount +
                ", currentBalance=" + currentBalance +
                ", operationType='" + operationType + '\'' +
                ", status='" + status + '\'' +
                ", timestamp=" + timestamp +
                '}';
    }
}