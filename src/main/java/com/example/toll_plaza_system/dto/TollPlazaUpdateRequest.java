package com.example.toll_plaza_system.dto;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

public class TollPlazaUpdateRequest {
    
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    @Pattern(regexp = "^[a-zA-Z0-9\\s\\-_]+$", 
             message = "Name can only contain letters, numbers, spaces, hyphens, and underscores")
    private String name;
    
    @Size(min = 5, max = 200, message = "Location must be between 5 and 200 characters")
    private String location;
    
    @Size(max = 100, message = "Highway name cannot exceed 100 characters")
    @Pattern(regexp = "^[a-zA-Z0-9\\s\\-_]*$", 
             message = "Highway name can only contain letters, numbers, spaces, hyphens, and underscores")
    private String highway;
    
    private Boolean isActive;
    
    // Constructor
    public TollPlazaUpdateRequest() {}
    
    // Getters and Setters with basic data cleanup
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name != null ? name.trim() : null;
    }
    
    public String getLocation() {
        return location;
    }
    
    public void setLocation(String location) {
        this.location = location != null ? location.trim() : null;
    }
    
    public String getHighway() {
        return highway;
    }
    
    public void setHighway(String highway) {
        this.highway = highway != null ? highway.trim() : null;
    }
    
    public Boolean getIsActive() {
        return isActive;
    }
    
    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }
    
    // Utility method to check if any field is being updated
    public boolean hasUpdates() {
        return name != null || location != null || highway != null || isActive != null;
    }
    
    @Override
    public String toString() {
        return "TollPlazaUpdateRequest{" +
                "name='" + name + '\'' +
                ", location='" + location + '\'' +
                ", highway='" + highway + '\'' +
                ", isActive=" + isActive +
                '}';
    }
}