package com.example.toll_plaza_system.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Transaction {

    // -------------------------------
    // Enums
    // -------------------------------
    public enum TransactionType {
        TOLL_PAYMENT, ENTRY, EXIT
    }

    public enum PaymentStatus {
        PENDING, COMPLETED, FAILED, CANCELLED, REFUNDED
    }

    // -------------------------------
    // Fields
    // -------------------------------
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false)
    private TransactionType transactionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false)
    private PaymentStatus paymentStatus;

    @Column(name = "transaction_time", nullable = false)
    private LocalDateTime transactionTime;

    @Column(name = "payment_method")
    private String paymentMethod;

    @Column(name = "transaction_reference")
    private String transactionReference;

    @Column(name = "payment_gateway_transaction_id")
    private String paymentGatewayTransactionId;

    @Column(name = "failure_reason")
    private String failureReason;
    
    // Enhanced payment gateway tracking fields
    @Column(name = "payment_gateway")
    private String paymentGateway; // RAZORPAY, STRIPE, PAYPAL, INTERNAL
    
    @Column(name = "gateway_order_id")
    private String gatewayOrderId;
    
    @Column(name = "gateway_payment_id")
    private String gatewayPaymentId;
    
    @Column(name = "gateway_signature")
    private String gatewaySignature;
    
    @Column(name = "payment_currency", length = 3)
    private String paymentCurrency = "INR";
    
    @Column(name = "gateway_fee", precision = 10, scale = 2)
    private BigDecimal gatewayFee;
    
    @Column(name = "tax_amount", precision = 10, scale = 2)
    private BigDecimal taxAmount;
    
    @Column(name = "discount_amount", precision = 10, scale = 2)
    private BigDecimal discountAmount;
    
    @Column(name = "net_amount", precision = 12, scale = 2)
    private BigDecimal netAmount;
    
    // Payment method category for analytics
    @Column(name = "payment_category")
    private String paymentCategory; // UPI, CARD, WALLET, NET_BANKING, etc.
    
    // Customer details for payment
    @Column(name = "customer_email")
    private String customerEmail;
    
    @Column(name = "customer_phone")
    private String customerPhone;
    
    // Transaction metadata as JSON
    @Column(name = "transaction_metadata", columnDefinition = "TEXT")
    private String transactionMetadata;
    
    // Refund details
    @Column(name = "refund_id")
    private String refundId;
    
    @Column(name = "refund_amount", precision = 12, scale = 2)
    private BigDecimal refundAmount;
    
    @Column(name = "refund_reason")
    private String refundReason;
    
    @Column(name = "refund_processed_at")
    private LocalDateTime refundProcessedAt;
    
    // Settlement details
    @Column(name = "settlement_id")
    private String settlementId;
    
    @Column(name = "settled_at")
    private LocalDateTime settledAt;
    
    // Retry and reconciliation
    @Column(name = "retry_count")
    private Integer retryCount = 0;
    
    @Column(name = "last_retry_at")
    private LocalDateTime lastRetryAt;
    
    @Column(name = "reconciled")
    private Boolean reconciled = false;
    
    @Column(name = "reconciled_at")
    private LocalDateTime reconciledAt;

    // -------------------------------
    // Relationships
    // -------------------------------
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "toll_plaza_id", nullable = true)
    private TollPlaza tollPlaza;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_id", nullable = true)
    private Vehicle vehicle;

    // Schema B: no toll_rate association

    // -------------------------------
    // Constructors
    // -------------------------------
    public Transaction() {
        this.transactionTime = LocalDateTime.now();
        this.paymentStatus = PaymentStatus.PENDING;
    }

    public Transaction(BigDecimal amount, TransactionType transactionType,
                       User user, TollPlaza tollPlaza, Vehicle vehicle) {
        this();
        this.amount = amount;
        this.transactionType = transactionType;
        this.user = user;
        this.tollPlaza = tollPlaza;
        this.vehicle = vehicle;
    }

    // -------------------------------
    // Business Methods
    // -------------------------------
    public void markAsCompleted(String paymentMethod, String transactionReference) {
        this.paymentStatus = PaymentStatus.COMPLETED;
        this.paymentMethod = paymentMethod;
        this.transactionReference = transactionReference;
    }

    public void markAsFailed(String failureReason) {
        this.paymentStatus = PaymentStatus.FAILED;
        this.failureReason = failureReason;
    }

    public void markAsRefunded() {
        this.paymentStatus = PaymentStatus.REFUNDED;
    }

    // -------------------------------
    // Getters and Setters
    // -------------------------------
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public TransactionType getTransactionType() { return transactionType; }
    public void setTransactionType(TransactionType transactionType) { this.transactionType = transactionType; }

    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }

    public LocalDateTime getTransactionTime() { return transactionTime; }
    public void setTransactionTime(LocalDateTime transactionTime) { this.transactionTime = transactionTime; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public String getTransactionReference() { return transactionReference; }
    public void setTransactionReference(String transactionReference) { this.transactionReference = transactionReference; }

    public String getPaymentGatewayTransactionId() { return paymentGatewayTransactionId; }
    public void setPaymentGatewayTransactionId(String paymentGatewayTransactionId) {
        this.paymentGatewayTransactionId = paymentGatewayTransactionId;
    }

    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public TollPlaza getTollPlaza() { return tollPlaza; }
    public void setTollPlaza(TollPlaza tollPlaza) { this.tollPlaza = tollPlaza; }

    public Vehicle getVehicle() { return vehicle; }
    public void setVehicle(Vehicle vehicle) { this.vehicle = vehicle; }

    // Enhanced payment gateway getters and setters
    public String getPaymentGateway() { return paymentGateway; }
    public void setPaymentGateway(String paymentGateway) { this.paymentGateway = paymentGateway; }

    public String getGatewayOrderId() { return gatewayOrderId; }
    public void setGatewayOrderId(String gatewayOrderId) { this.gatewayOrderId = gatewayOrderId; }

    public String getGatewayPaymentId() { return gatewayPaymentId; }
    public void setGatewayPaymentId(String gatewayPaymentId) { this.gatewayPaymentId = gatewayPaymentId; }

    public String getGatewaySignature() { return gatewaySignature; }
    public void setGatewaySignature(String gatewaySignature) { this.gatewaySignature = gatewaySignature; }

    public String getPaymentCurrency() { return paymentCurrency; }
    public void setPaymentCurrency(String paymentCurrency) { this.paymentCurrency = paymentCurrency; }

    public BigDecimal getGatewayFee() { return gatewayFee; }
    public void setGatewayFee(BigDecimal gatewayFee) { this.gatewayFee = gatewayFee; }

    public BigDecimal getTaxAmount() { return taxAmount; }
    public void setTaxAmount(BigDecimal taxAmount) { this.taxAmount = taxAmount; }

    public BigDecimal getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(BigDecimal discountAmount) { this.discountAmount = discountAmount; }

    public BigDecimal getNetAmount() { return netAmount; }
    public void setNetAmount(BigDecimal netAmount) { this.netAmount = netAmount; }

    public String getPaymentCategory() { return paymentCategory; }
    public void setPaymentCategory(String paymentCategory) { this.paymentCategory = paymentCategory; }

    public String getCustomerEmail() { return customerEmail; }
    public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }

    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }

    public String getTransactionMetadata() { return transactionMetadata; }
    public void setTransactionMetadata(String transactionMetadata) { this.transactionMetadata = transactionMetadata; }

    public String getRefundId() { return refundId; }
    public void setRefundId(String refundId) { this.refundId = refundId; }

    public BigDecimal getRefundAmount() { return refundAmount; }
    public void setRefundAmount(BigDecimal refundAmount) { this.refundAmount = refundAmount; }

    public String getRefundReason() { return refundReason; }
    public void setRefundReason(String refundReason) { this.refundReason = refundReason; }

    public LocalDateTime getRefundProcessedAt() { return refundProcessedAt; }
    public void setRefundProcessedAt(LocalDateTime refundProcessedAt) { this.refundProcessedAt = refundProcessedAt; }

    public String getSettlementId() { return settlementId; }
    public void setSettlementId(String settlementId) { this.settlementId = settlementId; }

    public LocalDateTime getSettledAt() { return settledAt; }
    public void setSettledAt(LocalDateTime settledAt) { this.settledAt = settledAt; }

    public Integer getRetryCount() { return retryCount; }
    public void setRetryCount(Integer retryCount) { this.retryCount = retryCount; }

    public LocalDateTime getLastRetryAt() { return lastRetryAt; }
    public void setLastRetryAt(LocalDateTime lastRetryAt) { this.lastRetryAt = lastRetryAt; }

    public Boolean getReconciled() { return reconciled; }
    public void setReconciled(Boolean reconciled) { this.reconciled = reconciled; }

    public LocalDateTime getReconciledAt() { return reconciledAt; }
    public void setReconciledAt(LocalDateTime reconciledAt) { this.reconciledAt = reconciledAt; }

    // Enhanced business methods
    public void markAsCompletedWithGateway(String paymentMethod, String transactionReference, 
                                          String paymentGateway, String gatewayOrderId, String gatewayPaymentId) {
        this.paymentStatus = PaymentStatus.COMPLETED;
        this.paymentMethod = paymentMethod;
        this.transactionReference = transactionReference;
        this.paymentGateway = paymentGateway;
        this.gatewayOrderId = gatewayOrderId;
        this.gatewayPaymentId = gatewayPaymentId;
    }

    public void processRefund(String refundId, BigDecimal refundAmount, String reason) {
        this.paymentStatus = PaymentStatus.REFUNDED;
        this.refundId = refundId;
        this.refundAmount = refundAmount;
        this.refundReason = reason;
        this.refundProcessedAt = LocalDateTime.now();
    }

    public void incrementRetry() {
        this.retryCount = (this.retryCount == null ? 0 : this.retryCount) + 1;
        this.lastRetryAt = LocalDateTime.now();
    }

    public void markAsReconciled() {
        this.reconciled = true;
        this.reconciledAt = LocalDateTime.now();
    }

    // Utility methods for payment analytics
    public boolean isSuccessful() {
        return paymentStatus == PaymentStatus.COMPLETED;
    }

    public boolean isPending() {
        return paymentStatus == PaymentStatus.PENDING;
    }

    public boolean isFailed() {
        return paymentStatus == PaymentStatus.FAILED;
    }

    public boolean isRefunded() {
        return paymentStatus == PaymentStatus.REFUNDED;
    }

    public BigDecimal getTotalAmount() {
        BigDecimal total = amount;
        if (gatewayFee != null) total = total.add(gatewayFee);
        if (taxAmount != null) total = total.add(taxAmount);
        if (discountAmount != null) total = total.subtract(discountAmount);
        return total;
    }

    // Additional methods for compatibility
    public String getStatus() {
        return paymentStatus != null ? paymentStatus.toString() : null;
    }
    
    public LocalDateTime getCreatedAt() {
        return transactionTime;
    }
    
    public LocalDateTime getUpdatedAt() {
        return transactionTime; // In a real system, this would be a separate field
    }
    
    // Extended gateway data (could be stored as JSON in transactionMetadata)
    public java.util.Map<String, Object> getExtendedGatewayData() {
        // For simplicity, returning empty map - in real implementation would parse JSON
        return new java.util.HashMap<>();
    }
    
    public void setExtendedGatewayData(java.util.Map<String, Object> data) {
        // For simplicity, doing nothing - in real implementation would serialize to JSON
        // this.transactionMetadata = new ObjectMapper().writeValueAsString(data);
    }
    
    // Alias method for paymentId
    public String getPaymentId() {
        return gatewayPaymentId;
    }
    
    public void setPaymentId(String paymentId) {
        this.gatewayPaymentId = paymentId;
    }

    // No tollRate in Schema B
}
