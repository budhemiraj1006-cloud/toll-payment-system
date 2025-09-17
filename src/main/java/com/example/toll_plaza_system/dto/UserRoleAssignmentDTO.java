package com.example.toll_plaza_system.dto;

import java.util.Set;

public class UserRoleAssignmentDTO {
    private Long userId;
    private Set<String> roleNames;
    
    // Constructors
    public UserRoleAssignmentDTO() {}
    
    public UserRoleAssignmentDTO(Long userId, Set<String> roleNames) {
        this.userId = userId;
        this.roleNames = roleNames;
    }
    
    // Getters and Setters
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    
    public Set<String> getRoleNames() { return roleNames; }
    public void setRoleNames(Set<String> roleNames) { this.roleNames = roleNames; }
}