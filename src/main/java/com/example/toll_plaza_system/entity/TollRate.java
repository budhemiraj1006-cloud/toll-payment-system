// src/main/java/com/example/toll_plaza_system/entity/TollRate.java
package com.example.toll_plaza_system.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "toll_rates")
public class TollRate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long tollRateId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "toll_plaza_id")
    private TollPlaza tollPlaza;
    
    @Column(name = "vehicle_type", nullable = false)
    private String vehicleType;
    
    @Column(name = "rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal rate;
    
    @Column(name = "description")
    private String description;
    
    @Column(name = "is_active")
    private Boolean isActive;
    
    @Column(name = "created_at")
    private java.time.LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private java.time.LocalDateTime updatedAt;
    
    // Constructors, getters, and setters
    public TollRate() {}
    
    public TollRate(TollPlaza tollPlaza, String vehicleType, BigDecimal rate) {
        this.tollPlaza = tollPlaza;
        this.vehicleType = vehicleType;
        this.rate = rate;
        this.isActive = true;
        this.createdAt = java.time.LocalDateTime.now();
        this.updatedAt = java.time.LocalDateTime.now();
    }
    
    // Getters and setters
    public Long getTollRateId() {
        return tollRateId;
    }
    
    public void setTollRateId(Long tollRateId) {
        this.tollRateId = tollRateId;
    }
    
    public TollPlaza getTollPlaza() {
        return tollPlaza;
    }
    
    public void setTollPlaza(TollPlaza tollPlaza) {
        this.tollPlaza = tollPlaza;
    }
    
    public String getVehicleType() {
        return vehicleType;
    }
    
    public void setVehicleType(String vehicleType) {
        this.vehicleType = vehicleType;
    }
    
    public BigDecimal getRate() {
        return rate;
    }
    
    public void setRate(BigDecimal rate) {
        this.rate = rate;
    }
    
    public String getDescription() {
        return description;
    }
    
    public void setDescription(String description) {
        this.description = description;
    }
    
    public Boolean getIsActive() {
        return isActive;
    }
    
    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }
    
    public java.time.LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(java.time.LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    public java.time.LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
    
    public void setUpdatedAt(java.time.LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}