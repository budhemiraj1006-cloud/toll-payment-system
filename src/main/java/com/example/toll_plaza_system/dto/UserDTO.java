package com.example.toll_plaza_system.dto;

import com.example.toll_plaza_system.entity.User;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@JsonInclude(JsonInclude.Include.NON_NULL) // Only include non-null fields in JSON
public class UserDTO {
    
    private Long id; // Changed back to 'id' to match entity
    
    // Note: User entity doesn't have username field, only name
    
    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name; // Added name field from entity
    
    @NotBlank(message = "Email is required")
    @Email(message = "Email should be valid")
    private String email;
    
    @Pattern(regexp = "^[+]?[0-9]{10,15}$", message = "Phone number should be valid")
    private String phone; // Added phone field from entity
    
    // Password field - only used for input, never returned in responses
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) // Only accept in requests, never return
    @Size(min = 6, message = "Password must be at least 6 characters")
    private String password;
    
    // Constructors
    public UserDTO() {}
    
    // Constructor for registration (with password) - removed username
    public UserDTO(String name, String email, String phone, String password) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.password = password;
    }
    
    // Constructor for responses (without password) - removed username
    public UserDTO(Long id, String name, String email, String phone) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
    }
    
    // Constructor for login responses (minimal info) - removed username
    public UserDTO(Long id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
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
    
    public String getEmail() {
        return email;
    }
    
    public void setEmail(String email) {
        this.email = email;
    }
    
    public String getPhone() {
        return phone;
    }
    
    public void setPhone(String phone) {
        this.phone = phone;
    }
    
    @JsonIgnore // Additional safety - never expose password
    public String getPassword() {
        return password;
    }
    
    public void setPassword(String password) {
        this.password = password;
    }
    
    // Convert Entity to DTO (for responses - no password)
    public static UserDTO fromEntity(User user) {
        if (user == null) {
            return null;
        }
        return new UserDTO(
            user.getId(), 
            user.getUsername(), 
            user.getEmail(), 
            null // User entity has no phone field
        );
    }
    
    // Convert Entity to DTO with minimal info (for authentication responses)
    public static UserDTO fromEntityMinimal(User user) {
        if (user == null) {
            return null;
        }
        return new UserDTO(
            user.getId(), 
            user.getUsername(), 
            user.getEmail()
        );
    }
    
    // Convert DTO to Entity (for creation/updates)
    public User toEntity() {
        User user = new User();
        user.setId(this.id);
        user.setUsername(this.name);
        user.setEmail(this.email);
        // User entity has no phone field
        // Note: Password is NOT set here - should be handled separately with encryption
        return user;
    }
    
    // Update existing entity with DTO data (excluding password and ID)
    public void updateEntity(User user) {
        if (user == null) {
            return;
        }
        if (this.name != null) {
            user.setUsername(this.name);
        }
        if (this.email != null) {
            user.setEmail(this.email);
        }
        if (this.phone != null) {
            // User entity has no phone field
        }
        // Note: Password updates should be handled separately with proper encryption
    }
    
    // Validation helper methods
    public boolean hasRequiredFields() {
        return name != null && !name.trim().isEmpty() &&
               email != null && !email.trim().isEmpty();
    }
    
    public boolean hasPassword() {
        return password != null && !password.trim().isEmpty();
    }
    
    @Override
    public String toString() {
        return "UserDTO{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", email='" + email + '\'' +
                ", phone='" + phone + '\'' +
                '}'; // Note: Password is excluded from toString for security
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UserDTO userDTO = (UserDTO) o;
        return id != null && id.equals(userDTO.id);
    }
    
    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }
}