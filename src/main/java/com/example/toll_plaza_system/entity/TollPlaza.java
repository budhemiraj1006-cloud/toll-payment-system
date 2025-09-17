package com.example.toll_plaza_system.entity;

import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.tollplaza.management.entity.Administrator;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

@Entity
@Table(name = "toll_plazas", 
       indexes = {
           @Index(name = "idx_toll_plaza_name", columnList = "name"),
           @Index(name = "idx_toll_plaza_location", columnList = "location"),
           @Index(name = "idx_toll_plaza_highway", columnList = "highway"),
           @Index(name = "idx_toll_plaza_active", columnList = "is_active")
       })
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class TollPlaza {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotBlank(message = "Toll plaza name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    @Pattern(regexp = "^[a-zA-Z0-9\\s\\-_]+$", 
             message = "Name can only contain letters, numbers, spaces, hyphens, and underscores")
    @Column(nullable = false, length = 100)
    private String name;
    
    @NotBlank(message = "Location is required")
    @Size(min = 5, max = 200, message = "Location must be between 5 and 200 characters")
    @Column(nullable = false, length = 200)
    private String location;
    
    @Size(max = 100, message = "Highway name cannot exceed 100 characters")
    @Pattern(regexp = "^[a-zA-Z0-9\\s\\-_]*$", 
             message = "Highway name can only contain letters, numbers, spaces, hyphens, and underscores")
    @Column(length = 100)
    private String highway;

    // Schema B: flat rate per plaza
    @Column(name = "rate", precision = 12, scale = 2)
    private BigDecimal rate;
    
    // Audit fields
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @NotNull(message = "Active status is required")
    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;
    
    // Additional validation fields
    @Size(max = 500, message = "Description cannot exceed 500 characters")
    @Column(length = 500)
    private String description;
    
    @Pattern(regexp = "^[+]?[0-9]{10,15}$", 
             message = "Contact number must be between 10-15 digits")
    @Column(name = "contact_number", length = 15)
    private String contactNumber;
    
    @Pattern(regexp = "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$", 
             message = "Please provide a valid email address")
    @Column(name = "email", length = 100)
    private String email;
    
    @Size(max = 50, message = "State name cannot exceed 50 characters")
    @Pattern(regexp = "^[a-zA-Z\\s\\-]*$", 
             message = "State name can only contain letters, spaces, and hyphens")
    @Column(name = "state", length = 50)
    private String state;
    
    // Many toll plazas can be managed by one administrator
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "administrator_id")
    @JsonIgnore
    private Administrator administrator;
    
    // One toll plaza can have many toll rates (for different vehicle types)
    @OneToMany(mappedBy = "tollPlaza", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @JsonIgnore
    private List<TollRate> tollRates = new ArrayList<>();
    
    // JPA lifecycle callbacks
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (isActive == null) {
            isActive = true;
        }
        // Trim whitespace from string fields
        trimStringFields();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
        // Trim whitespace from string fields
        trimStringFields();
    }
    
    /**
     * Utility method to trim whitespace from string fields
     */
    private void trimStringFields() {
        if (name != null) {
            name = name.trim();
        }
        if (location != null) {
            location = location.trim();
        }
        if (highway != null) {
            highway = highway.trim();
        }
        if (description != null) {
            description = description.trim();
        }
        if (contactNumber != null) {
            contactNumber = contactNumber.trim().replaceAll("\\s+", "");
        }
        if (email != null) {
            email = email.trim().toLowerCase();
        }
        if (state != null) {
            state = state.trim();
        }
    }
    
    // Constructors
    public TollPlaza() {}
    
    public TollPlaza(String name, String location, String highway) {
        this.name = name;
        this.location = location;
        this.highway = highway;
        this.isActive = true;
    }
    
    public TollPlaza(String name, String location, String highway, Administrator administrator) {
        this.name = name;
        this.location = location;
        this.highway = highway;
        this.administrator = administrator;
        this.isActive = true;
    }
    
    // Enhanced constructor with all basic fields
    public TollPlaza(String name, String location, String highway, String description, 
                     String contactNumber, String email, Administrator administrator) {
        this.name = name;
        this.location = location;
        this.highway = highway;
        this.description = description;
        this.contactNumber = contactNumber;
        this.email = email;
        this.administrator = administrator;
        this.isActive = true;
    }
    
    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    
    public String getHighway() { return highway; }
    public void setHighway(String highway) { this.highway = highway; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public BigDecimal getRate() { return rate; }
    public void setRate(BigDecimal rate) { this.rate = rate; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    
    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }
    
    public Administrator getAdministrator() { return administrator; }
    public void setAdministrator(Administrator administrator) { this.administrator = administrator; }
    
    public List<TollRate> getTollRates() { return tollRates; }
    public void setTollRates(List<TollRate> tollRates) { 
        this.tollRates.clear();
        if (tollRates != null) {
            this.tollRates.addAll(tollRates);
        }
    }
    
    // UTILITY METHODS - Enhanced with better validation
    /**
     * Helper method to add a toll rate to this toll plaza
     * @param tollRate the toll rate to add
     */
    public void addTollRate(TollRate tollRate) {
        if (tollRate == null) {
            throw new IllegalArgumentException("TollRate cannot be null");
        }
        
        if (tollRates == null) {
            tollRates = new ArrayList<>();
        }
        
        // Check for duplicate vehicle types
        boolean duplicateExists = tollRates.stream()
                .anyMatch(existingRate -> existingRate.getVehicleType() != null && 
                         existingRate.getVehicleType().equals(tollRate.getVehicleType()));
        
        if (duplicateExists) {
            throw new IllegalArgumentException("A toll rate for this vehicle type already exists");
        }
        
        tollRates.add(tollRate);
        tollRate.setTollPlaza(this);
    }
    
    /**
     * Helper method to remove a toll rate from this toll plaza
     * @param tollRate the toll rate to remove
     */
    public void removeTollRate(TollRate tollRate) {
        if (tollRate == null || tollRates == null) {
            return;
        }
        
        tollRates.remove(tollRate);
        tollRate.setTollPlaza(null);
    }
    
    /**
     * Clear all toll rates from this toll plaza
     */
    public void clearTollRates() {
        if (tollRates != null) {
            for (TollRate tollRate : new ArrayList<>(tollRates)) {
                removeTollRate(tollRate);
            }
        }
    }
    
    /**
     * Get the number of toll rates configured for this plaza
     * @return count of toll rates
     */
    public int getTollRateCount() {
        return tollRates != null ? tollRates.size() : 0;
    }
    
    /**
     * Check if this toll plaza is currently active
     * @return true if active, false otherwise
     */
    public boolean isActive() {
        return isActive != null && isActive;
    }
    
    /**
     * Soft delete - mark as inactive instead of deleting
     */
    public void deactivate() {
        this.isActive = false;
    }
    
    /**
     * Reactivate a deactivated toll plaza
     */
    public void activate() {
        this.isActive = true;
    }
    
    /**
     * Validate if the toll plaza has all required information
     * @return true if valid, false otherwise
     */
    public boolean isValidForOperation() {
        return name != null && !name.trim().isEmpty() &&
               location != null && !location.trim().isEmpty() &&
               isActive != null && isActive &&
               tollRates != null && !tollRates.isEmpty();
    }
    
    /**
     * Get a formatted display name for the toll plaza
     * @return formatted name
     */
    public String getDisplayName() {
        StringBuilder displayName = new StringBuilder(name);
        if (highway != null && !highway.trim().isEmpty()) {
            displayName.append(" (").append(highway).append(")");
        }
        return displayName.toString();
    }
    
    @Override
    public String toString() {
        return "TollPlaza{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", location='" + location + '\'' +
                ", highway='" + highway + '\'' +
                ", isActive=" + isActive +
                ", tollRateCount=" + getTollRateCount() +
                ", contactNumber='" + contactNumber + '\'' +
                ", email='" + email + '\'' +
                '}';
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TollPlaza)) return false;
        TollPlaza tollPlaza = (TollPlaza) o;
        return id != null && id.equals(tollPlaza.id);
    }
    
    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}