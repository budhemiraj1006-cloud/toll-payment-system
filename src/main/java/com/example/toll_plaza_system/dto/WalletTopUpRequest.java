package com.example.toll_plaza_system.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public class WalletTopUpRequest {

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "10.0", inclusive = true, message = "Minimum top-up amount is ₹10.00")
    @JsonProperty("amount")
    private BigDecimal amount;

    @NotBlank(message = "Payment method is required")
    @Pattern(regexp = "^(RAZORPAY|STRIPE|UPI_GOOGLEPAY|UPI_PHONEPE|UPI_PAYTM|NET_BANKING|CARD)$", 
             message = "Invalid payment method")
    @JsonProperty("paymentMethod")
    private String paymentMethod;

    @JsonProperty("description")
    private String description;

    @JsonProperty("customerEmail")
    private String customerEmail;

    @JsonProperty("customerPhone")
    private String customerPhone;

    @JsonProperty("customerName")
    private String customerName;

    @JsonProperty("returnUrl")
    private String returnUrl;

    @JsonProperty("cancelUrl")
    private String cancelUrl;

    @JsonProperty("metadata")
    private Object metadata;

    // Constructors
    public WalletTopUpRequest() {}

    public WalletTopUpRequest(BigDecimal amount, String paymentMethod) {
        this.amount = amount;
        this.paymentMethod = paymentMethod;
    }

    public WalletTopUpRequest(BigDecimal amount, String paymentMethod, String description) {
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.description = description;
    }

    // Getters and Setters
    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public void setCustomerEmail(String customerEmail) {
        this.customerEmail = customerEmail;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getReturnUrl() {
        return returnUrl;
    }

    public void setReturnUrl(String returnUrl) {
        this.returnUrl = returnUrl;
    }

    public String getCancelUrl() {
        return cancelUrl;
    }

    public void setCancelUrl(String cancelUrl) {
        this.cancelUrl = cancelUrl;
    }

    public Object getMetadata() {
        return metadata;
    }

    public void setMetadata(Object metadata) {
        this.metadata = metadata;
    }

    // Utility methods
    public boolean isRazorpayPayment() {
        return "RAZORPAY".equals(paymentMethod) || paymentMethod.startsWith("UPI_");
    }

    public boolean isStripePayment() {
        return "STRIPE".equals(paymentMethod) || "CARD".equals(paymentMethod);
    }

    public boolean isUpiPayment() {
        return paymentMethod.startsWith("UPI_");
    }

    public String getDefaultDescription() {
        return description != null ? description : "Wallet top-up of ₹" + amount;
    }

    @Override
    public String toString() {
        return "WalletTopUpRequest{" +
                "amount=" + amount +
                ", paymentMethod='" + paymentMethod + '\'' +
                ", description='" + description + '\'' +
                ", customerEmail='" + customerEmail + '\'' +
                ", customerPhone='" + customerPhone + '\'' +
                ", customerName='" + customerName + '\'' +
                '}';
    }
}