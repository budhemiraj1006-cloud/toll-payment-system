package com.example.toll_plaza_system.dto;

import java.time.LocalDateTime;

public class TollPlazaResponse {
    
    private Long id;
    private String name;
    private String location;
    private String highway;
    private Boolean isActive;
    
    // Audit fields - useful for API consumers
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    // Relationship information
    private Integer tollRateCount;
    private Long administratorId;
    private String administratorName;
    
    // Constructors
    public TollPlazaResponse() {}
    
    public TollPlazaResponse(Long id, String name, String location, String highway, Boolean isActive) {
        this.id = id;
        this.name = name;
        this.location = location;
        this.highway = highway;
        this.isActive = isActive;
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public String getLocation() {
        return location;
    }
    
    public void setLocation(String location) {
        this.location = location;
    }
    
    public String getHighway() {
        return highway;
    }
    
    public void setHighway(String highway) {
        this.highway = highway;
    }
    
    public Boolean getIsActive() {
        return isActive;
    }
    
    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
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
    
    public Integer getTollRateCount() {
        return tollRateCount;
    }
    
    public void setTollRateCount(Integer tollRateCount) {
        this.tollRateCount = tollRateCount;
    }
    
    public Long getAdministratorId() {
        return administratorId;
    }
    
    public void setAdministratorId(Long administratorId) {
        this.administratorId = administratorId;
    }
    
    public String getAdministratorName() {
        return administratorName;
    }
    
    public void setAdministratorName(String administratorName) {
        this.administratorName = administratorName;
    }
    
    @Override
    public String toString() {
        return "TollPlazaResponse{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", location='" + location + '\'' +
                ", highway='" + highway + '\'' +
                ", isActive=" + isActive +
                ", tollRateCount=" + tollRateCount +
                '}';
    }
}