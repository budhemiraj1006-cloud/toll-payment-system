package com.example.toll_plaza_system.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "wallet_transactions")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class WalletTransaction {

    // -------------------------------
    // Enums
    // -------------------------------
    public enum WalletTransactionType {
        TOP_UP,           // Adding money to wallet via payment gateway
        DEDUCTION,        // Deducting money for toll payment
        REFUND,           // Refund to wallet
        ADJUSTMENT,       // Admin adjustment
        TRANSFER_IN,      // Transfer from another user
        TRANSFER_OUT      // Transfer to another user
    }

    public enum WalletTransactionStatus {
        PENDING,          // Transaction initiated but not completed
        COMPLETED,        // Successfully completed
        FAILED,           // Transaction failed
        CANCELLED,        // Transaction cancelled
        REVERSED          // Transaction reversed/refunded
    }

    // -------------------------------
    // Fields
    // -------------------------------
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_id", unique = true, nullable = false)
    private String transactionId;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "balance_before", precision = 12, scale = 2)
    private BigDecimal balanceBefore;

    @Column(name = "balance_after", precision = 12, scale = 2)
    private BigDecimal balanceAfter;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false)
    private WalletTransactionType transactionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private WalletTransactionStatus status;

    @Column(name = "description")
    private String description;

    @Column(name = "reference_transaction_id")
    private String referenceTransactionId;

    @Column(name = "payment_gateway")
    private String paymentGateway; // RAZORPAY, STRIPE, INTERNAL, etc.

    @Column(name = "gateway_transaction_id")
    private String gatewayTransactionId;

    @Column(name = "gateway_order_id")
    private String gatewayOrderId;

    @Column(name = "gateway_payment_id")
    private String gatewayPaymentId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @Column(name = "failure_reason")
    private String failureReason;

    @Column(name = "metadata", columnDefinition = "TEXT")
    private String metadata; // JSON metadata for additional information

    // Toll payment specific fields
    @Column(name = "toll_plaza_id")
    private Long tollPlazaId;

    @Column(name = "vehicle_id")
    private Long vehicleId;

    @Column(name = "toll_payment_reference")
    private String tollPaymentReference;

    // -------------------------------
    // Relationships
    // -------------------------------
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Optional relationship to main transaction table
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "related_transaction_id")
    private Transaction relatedTransaction;

    // -------------------------------
    // Constructors
    // -------------------------------
    public WalletTransaction() {
        this.createdAt = LocalDateTime.now();
        this.status = WalletTransactionStatus.PENDING;
    }

    public WalletTransaction(User user, BigDecimal amount, WalletTransactionType transactionType, String description) {
        this();
        this.user = user;
        this.amount = amount;
        this.transactionType = transactionType;
        this.description = description;
        this.transactionId = generateTransactionId();
    }

    // -------------------------------
    // Business Methods
    // -------------------------------
    public void markAsCompleted() {
        this.status = WalletTransactionStatus.COMPLETED;
        this.processedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public void markAsFailed(String failureReason) {
        this.status = WalletTransactionStatus.FAILED;
        this.failureReason = failureReason;
        this.processedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public void markAsCancelled() {
        this.status = WalletTransactionStatus.CANCELLED;
        this.processedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public void markAsReversed() {
        this.status = WalletTransactionStatus.REVERSED;
        this.processedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public void updateBalance(BigDecimal balanceBefore, BigDecimal balanceAfter) {
        this.balanceBefore = balanceBefore;
        this.balanceAfter = balanceAfter;
        this.updatedAt = LocalDateTime.now();
    }

    private String generateTransactionId() {
        return "WT_" + System.currentTimeMillis() + "_" + (user != null ? user.getId() : "0");
    }

    // -------------------------------
    // Getters and Setters
    // -------------------------------
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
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

    public WalletTransactionType getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(WalletTransactionType transactionType) {
        this.transactionType = transactionType;
    }

    public WalletTransactionStatus getStatus() {
        return status;
    }

    public void setStatus(WalletTransactionStatus status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getReferenceTransactionId() {
        return referenceTransactionId;
    }

    public void setReferenceTransactionId(String referenceTransactionId) {
        this.referenceTransactionId = referenceTransactionId;
    }

    public String getPaymentGateway() {
        return paymentGateway;
    }

    public void setPaymentGateway(String paymentGateway) {
        this.paymentGateway = paymentGateway;
    }

    public String getGatewayTransactionId() {
        return gatewayTransactionId;
    }

    public void setGatewayTransactionId(String gatewayTransactionId) {
        this.gatewayTransactionId = gatewayTransactionId;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(LocalDateTime processedAt) {
        this.processedAt = processedAt;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }

    public String getMetadata() {
        return metadata;
    }

    public void setMetadata(String metadata) {
        this.metadata = metadata;
    }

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

    public String getTollPaymentReference() {
        return tollPaymentReference;
    }

    public void setTollPaymentReference(String tollPaymentReference) {
        this.tollPaymentReference = tollPaymentReference;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Transaction getRelatedTransaction() {
        return relatedTransaction;
    }

    public void setRelatedTransaction(Transaction relatedTransaction) {
        this.relatedTransaction = relatedTransaction;
    }

    // -------------------------------
    // Utility Methods
    // -------------------------------
    public boolean isCompleted() {
        return status == WalletTransactionStatus.COMPLETED;
    }

    public boolean isPending() {
        return status == WalletTransactionStatus.PENDING;
    }

    public boolean isFailed() {
        return status == WalletTransactionStatus.FAILED;
    }

    public boolean isCredit() {
        return transactionType == WalletTransactionType.TOP_UP || 
               transactionType == WalletTransactionType.REFUND ||
               transactionType == WalletTransactionType.TRANSFER_IN;
    }

    public boolean isDebit() {
        return transactionType == WalletTransactionType.DEDUCTION ||
               transactionType == WalletTransactionType.TRANSFER_OUT;
    }

    public String getDisplayAmount() {
        if (amount == null) return "₹0.00";
        String sign = isCredit() ? "+" : "-";
        return sign + "₹" + amount.toString();
    }

    @Override
    public String toString() {
        return "WalletTransaction{" +
                "id=" + id +
                ", transactionId='" + transactionId + '\'' +
                ", amount=" + amount +
                ", transactionType=" + transactionType +
                ", status=" + status +
                ", description='" + description + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}