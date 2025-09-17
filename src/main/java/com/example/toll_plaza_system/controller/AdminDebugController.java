package com.example.toll_plaza_system.controller;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.toll_plaza_system.entity.Role;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.repository.UserRepository;

@RestController
@RequestMapping("/api/debug")
public class AdminDebugController {

    @Autowired
    private UserRepository userRepository;
    
    @Autowired 
    private PasswordEncoder passwordEncoder;

    @GetMapping("/admin-status")
    public ResponseEntity<Map<String, Object>> checkAdminStatus() {
        Map<String, Object> response = new HashMap<>();
        
        try {
            Optional<User> adminOpt = userRepository.findByUsername("budhemiraj26@gmail.com");
            
            if (adminOpt.isPresent()) {
                User admin = adminOpt.get();
                boolean hasAdminRole = admin.getRoles().stream()
                    .anyMatch(role -> "ROLE_ADMIN".equals(role.getName()));
                
                // Check if password matches
                boolean passwordMatches = passwordEncoder.matches("india@11", admin.getPassword());
                
                response.put("exists", true);
                response.put("username", admin.getUsername());
                response.put("email", admin.getEmail());
                response.put("fullName", admin.getFullName());
                response.put("enabled", admin.isEnabled());
                response.put("hasAdminRole", hasAdminRole);
                response.put("passwordMatches", passwordMatches);
                response.put("roles", admin.getRoles().stream()
                    .map(Role::getName).toArray());
                response.put("roleCount", admin.getRoles().size());
                
                if (hasAdminRole && admin.isEnabled() && passwordMatches) {
                    response.put("status", "READY_FOR_LOGIN");
                    response.put("message", "Admin account is properly configured and ready for login");
                } else {
                    response.put("status", "NEEDS_FIXING");
                    response.put("message", "Admin account exists but has configuration issues");
                }
                
            } else {
                response.put("exists", false);
                response.put("status", "NOT_FOUND");
                response.put("message", "Admin account does not exist");
            }
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("error", true);
            response.put("message", "Error checking admin status: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    @GetMapping("/all-users") 
    public ResponseEntity<Map<String, Object>> getAllUsers() {
        Map<String, Object> response = new HashMap<>();
        
        try {
            var users = userRepository.findAll();
            response.put("totalUsers", users.size());
            response.put("users", users.stream().map(user -> {
                Map<String, Object> userInfo = new HashMap<>();
                userInfo.put("id", user.getId());
                userInfo.put("username", user.getUsername());
                userInfo.put("email", user.getEmail());
                userInfo.put("fullName", user.getFullName());
                userInfo.put("enabled", user.isEnabled());
                userInfo.put("roles", user.getRoles().stream().map(Role::getName).toArray());
                return userInfo;
            }).toArray());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("error", true);
            response.put("message", "Error fetching users: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
}
