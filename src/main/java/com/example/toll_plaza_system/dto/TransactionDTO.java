package com.example.toll_plaza_system.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.example.toll_plaza_system.entity.Transaction;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public class TransactionDTO {
    
    private Long id;
    
    @NotNull(message = "Vehicle ID is required")
    private Long vehicleId;
    
    @NotNull(message = "Toll Plaza ID is required")
    private Long tollPlazaId;
    
    private LocalDateTime transactionDate;
    
    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Amount must be greater than 0")
    private BigDecimal amount;
    
    private String transactionType;
    
    // For display purposes
    private String vehicleNumber;
    private String tollPlazaName;
    private String tollPlazaLocation;
    private String username;
    
    // Constructors
    public TransactionDTO() {
        this.transactionDate = LocalDateTime.now();
        this.transactionType = "ENTRY";
    }
    
    public TransactionDTO(Long vehicleId, Long tollPlazaId, BigDecimal amount) {
        this.vehicleId = vehicleId;
        this.tollPlazaId = tollPlazaId;
        this.amount = amount;
        this.transactionDate = LocalDateTime.now();
        this.transactionType = "ENTRY";
    }
    
    public TransactionDTO(Long id, Long vehicleId, Long tollPlazaId, LocalDateTime transactionDate, 
                         BigDecimal amount, String transactionType,
                         String vehicleNumber, String tollPlazaName, String tollPlazaLocation, String username) {
        this.id = id;
        this.vehicleId = vehicleId;
        this.tollPlazaId = tollPlazaId;
        this.transactionDate = transactionDate;
        this.amount = amount;
        this.transactionType = transactionType;
        this.vehicleNumber = vehicleNumber;
        this.tollPlazaName = tollPlazaName;
        this.tollPlazaLocation = tollPlazaLocation;
        this.username = username;
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public Long getVehicleId() {
        return vehicleId;
    }
    
    public void setVehicleId(Long vehicleId) {
        this.vehicleId = vehicleId;
    }
    
    public Long getTollPlazaId() {
        return tollPlazaId;
    }
    
    public void setTollPlazaId(Long tollPlazaId) {
        this.tollPlazaId = tollPlazaId;
    }
    
    public LocalDateTime getTransactionDate() {
        return transactionDate;
    }
    
    public void setTransactionDate(LocalDateTime transactionDate) {
        this.transactionDate = transactionDate;
    }
    
    public BigDecimal getAmount() {
        return amount;
    }
    
    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
    
    public String getTransactionType() {
        return transactionType;
    }
    
    public void setTransactionType(String transactionType) {
        this.transactionType = transactionType;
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
    
    public String getTollPlazaLocation() {
        return tollPlazaLocation;
    }
    
    public void setTollPlazaLocation(String tollPlazaLocation) {
        this.tollPlazaLocation = tollPlazaLocation;
    }
    
    public String getUsername() {
        return username;
    }
    
    public void setUsername(String username) {
        this.username = username;
    }
    
    // Convert Entity to DTO
    public static TransactionDTO fromEntity(Transaction transaction) {
        TransactionDTO dto = new TransactionDTO();
        dto.setId(transaction.getId());
        dto.setTransactionDate(transaction.getTransactionTime());
        dto.setAmount(transaction.getAmount());
        dto.setVehicleNumber(transaction.getVehicle() != null ? transaction.getVehicle().getLicensePlate() : null);
        dto.setTransactionType(transaction.getTransactionType().name());
        dto.setUsername(transaction.getUser() != null ? transaction.getUser().getUsername() : null);
        // Note: vehicleId, tollPlazaId, tollPlazaName, tollPlazaLocation 
        // would need to be set separately as they require additional lookups
        return dto;
    }
    
    // Convert DTO to Entity
    public Transaction toEntity() {
        // Note: This method requires additional parameters (TollRate, Vehicle, User) 
        // to create a proper Transaction entity using the new constructor
        // For now, return a basic transaction with minimal data
        Transaction transaction = new Transaction();
        transaction.setId(this.id);
        transaction.setTransactionTime(this.transactionDate);
        transaction.setAmount(this.amount);
        // Note: transactionType, tollRate, vehicle, user would need to be set separately
        // as they require additional lookups or parameters
        return transaction;
    }
    
    @Override
    public String toString() {
        return "TransactionDTO{" +
                "id=" + id +
                ", vehicleId=" + vehicleId +
                ", tollPlazaId=" + tollPlazaId +
                ", transactionDate=" + transactionDate +
                ", amount=" + amount +
                ", transactionType='" + transactionType + '\'' +
                ", vehicleNumber='" + vehicleNumber + '\'' +
                ", tollPlazaName='" + tollPlazaName + '\'' +
                ", username='" + username + '\'' +
                '}';
    }
}
