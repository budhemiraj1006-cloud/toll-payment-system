package com.example.toll_plaza_system.event;

import com.example.toll_plaza_system.entity.Transaction;
import java.time.LocalDateTime;

/**
 * Event class for real-time transaction updates
 * Used to broadcast transaction changes to connected clients
 */
public class TransactionEvent {
    
    public enum EventType {
        CREATED,
        UPDATED,
        STATUS_CHANGED,
        COMPLETED,
        FAILED,
        REFUNDED
    }
    
    private Long transactionId;
    private EventType eventType;
    private Transaction.PaymentStatus newStatus;
    private Transaction.PaymentStatus oldStatus;
    private String transactionReference;
    private Long userId;
    private String username;
    private Long tollPlazaId;
    private String tollPlazaName;
    private Long vehicleId;
    private String vehicleLicensePlate;
    private java.math.BigDecimal amount;
    private String paymentMethod;
    private String paymentGateway;
    private LocalDateTime timestamp;
    private String message;
    
    // Default constructor
    public TransactionEvent() {
        this.timestamp = LocalDateTime.now();
    }
    
    // Constructor with transaction
    public TransactionEvent(Transaction transaction, EventType eventType) {
        this();
        this.transactionId = transaction.getId();
        this.eventType = eventType;
        this.newStatus = transaction.getPaymentStatus();
        this.transactionReference = transaction.getTransactionReference();
        this.amount = transaction.getAmount();
        this.paymentMethod = transaction.getPaymentMethod();
        this.paymentGateway = transaction.getPaymentGateway();
        
        // User information
        if (transaction.getUser() != null) {
            this.userId = transaction.getUser().getId();
            this.username = transaction.getUser().getUsername();
        }
        
        // Toll plaza information
        if (transaction.getTollPlaza() != null) {
            this.tollPlazaId = transaction.getTollPlaza().getId();
            this.tollPlazaName = transaction.getTollPlaza().getName();
        }
        
        // Vehicle information
        if (transaction.getVehicle() != null) {
            this.vehicleId = transaction.getVehicle().getId();
            this.vehicleLicensePlate = transaction.getVehicle().getLicensePlate();
        }
        
        // Set appropriate message
        this.message = generateEventMessage();
    }
    
    // Constructor for status changes
    public TransactionEvent(Transaction transaction, EventType eventType, 
                           Transaction.PaymentStatus oldStatus, Transaction.PaymentStatus newStatus) {
        this(transaction, eventType);
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.message = generateStatusChangeMessage();
    }
    
    private String generateEventMessage() {
        switch (eventType) {
            case CREATED:
                return String.format("New transaction created: %s for ₹%.2f", 
                    transactionReference, amount);
            case COMPLETED:
                return String.format("Transaction completed: %s for ₹%.2f", 
                    transactionReference, amount);
            case FAILED:
                return String.format("Transaction failed: %s for ₹%.2f", 
                    transactionReference, amount);
            case REFUNDED:
                return String.format("Transaction refunded: %s for ₹%.2f", 
                    transactionReference, amount);
            default:
                return String.format("Transaction updated: %s", transactionReference);
        }
    }
    
    private String generateStatusChangeMessage() {
        return String.format("Transaction %s status changed from %s to %s", 
            transactionReference, oldStatus, newStatus);
    }
    
    // Static factory methods
    public static TransactionEvent created(Transaction transaction) {
        return new TransactionEvent(transaction, EventType.CREATED);
    }
    
    public static TransactionEvent updated(Transaction transaction) {
        return new TransactionEvent(transaction, EventType.UPDATED);
    }
    
    public static TransactionEvent statusChanged(Transaction transaction, 
                                               Transaction.PaymentStatus oldStatus, 
                                               Transaction.PaymentStatus newStatus) {
        return new TransactionEvent(transaction, EventType.STATUS_CHANGED, oldStatus, newStatus);
    }
    
    public static TransactionEvent completed(Transaction transaction) {
        return new TransactionEvent(transaction, EventType.COMPLETED);
    }
    
    public static TransactionEvent failed(Transaction transaction) {
        return new TransactionEvent(transaction, EventType.FAILED);
    }
    
    public static TransactionEvent refunded(Transaction transaction) {
        return new TransactionEvent(transaction, EventType.REFUNDED);
    }
    
    // Getters and Setters
    public Long getTransactionId() { return transactionId; }
    public void setTransactionId(Long transactionId) { this.transactionId = transactionId; }
    
    public EventType getEventType() { return eventType; }
    public void setEventType(EventType eventType) { this.eventType = eventType; }
    
    public Transaction.PaymentStatus getNewStatus() { return newStatus; }
    public void setNewStatus(Transaction.PaymentStatus newStatus) { this.newStatus = newStatus; }
    
    public Transaction.PaymentStatus getOldStatus() { return oldStatus; }
    public void setOldStatus(Transaction.PaymentStatus oldStatus) { this.oldStatus = oldStatus; }
    
    public String getTransactionReference() { return transactionReference; }
    public void setTransactionReference(String transactionReference) { this.transactionReference = transactionReference; }
    
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public Long getTollPlazaId() { return tollPlazaId; }
    public void setTollPlazaId(Long tollPlazaId) { this.tollPlazaId = tollPlazaId; }
    
    public String getTollPlazaName() { return tollPlazaName; }
    public void setTollPlazaName(String tollPlazaName) { this.tollPlazaName = tollPlazaName; }
    
    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    
    public String getVehicleLicensePlate() { return vehicleLicensePlate; }
    public void setVehicleLicensePlate(String vehicleLicensePlate) { this.vehicleLicensePlate = vehicleLicensePlate; }
    
    public java.math.BigDecimal getAmount() { return amount; }
    public void setAmount(java.math.BigDecimal amount) { this.amount = amount; }
    
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    
    public String getPaymentGateway() { return paymentGateway; }
    public void setPaymentGateway(String paymentGateway) { this.paymentGateway = paymentGateway; }
    
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    
    @Override
    public String toString() {
        return String.format("TransactionEvent{id=%d, type=%s, status=%s, amount=%.2f, timestamp=%s}", 
            transactionId, eventType, newStatus, amount, timestamp);
    }
}
