package com.example.toll_plaza_system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Email;

public class TollPlazaCreateRequest {
    
    @NotBlank(message = "Toll plaza name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    @Pattern(regexp = "^[a-zA-Z0-9\\s\\-_]+$", 
             message = "Name can only contain letters, numbers, spaces, hyphens, and underscores")
    private String name;
    
    @NotBlank(message = "Location is required")
    @Size(min = 5, max = 200, message = "Location must be between 5 and 200 characters")
    private String location;
    
    @Size(max = 100, message = "Highway name cannot exceed 100 characters")
    @Pattern(regexp = "^[a-zA-Z0-9\\s\\-_]*$", 
             message = "Highway name can only contain letters, numbers, spaces, hyphens, and underscores")
    private String highway;
    
    // Optional fields with validation
    @Size(max = 500, message = "Description cannot exceed 500 characters")
    private String description;
    
    @Pattern(regexp = "^[+]?[0-9]{10,15}$", 
             message = "Contact number must be between 10-15 digits")
    private String contactNumber;
    
    @Email(message = "Please provide a valid email address")
    @Size(max = 100, message = "Email cannot exceed 100 characters")
    private String email;
    
    @NotBlank(message = "State is required")
    @Size(min = 2, max = 50, message = "State must be between 2 and 50 characters")
    @Pattern(regexp = "^[a-zA-Z\\s\\-]+$", 
             message = "State can only contain letters, spaces, and hyphens")
    private String state;
    
    // Constructors
    public TollPlazaCreateRequest() {}
    
    public TollPlazaCreateRequest(String name, String location, String highway, String state) {
        this.name = name;
        this.location = location;
        this.highway = highway;
        this.state = state;
    }
    
    public TollPlazaCreateRequest(String name, String location, String highway, String state,
                                  String description, String contactNumber, String email) {
        this.name = name;
        this.location = location;
        this.highway = highway;
        this.state = state;
        this.description = description;
        this.contactNumber = contactNumber;
        this.email = email;
    }
    
    // Getters and Setters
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
    
    public String getDescription() {
        return description;
    }
    
    public void setDescription(String description) {
        this.description = description != null ? description.trim() : null;
    }
    
    public String getContactNumber() {
        return contactNumber;
    }
    
    public void setContactNumber(String contactNumber) {
        this.contactNumber = contactNumber != null ? 
            contactNumber.trim().replaceAll("\\s+", "") : null;
    }
    
    public String getEmail() {
        return email;
    }
    
    public void setEmail(String email) {
        this.email = email != null ? email.trim().toLowerCase() : null;
    }
    
    public String getState() {
        return state;
    }
    
    public void setState(String state) {
        this.state = state != null ? state.trim() : null;
    }
    
    // Utility method to validate required fields
    public boolean hasRequiredFields() {
        return name != null && !name.trim().isEmpty() &&
               location != null && !location.trim().isEmpty() &&
               state != null && !state.trim().isEmpty();
    }
    
    @Override
    public String toString() {
        return "TollPlazaCreateRequest{" +
                "name='" + name + '\'' +
                ", location='" + location + '\'' +
                ", highway='" + highway + '\'' +
                ", state='" + state + '\'' +
                ", description='" + description + '\'' +
                ", contactNumber='" + contactNumber + '\'' +
                ", email='" + email + '\'' +
                '}';
    }
}