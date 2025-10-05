package com.example.toll_plaza_system.service;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.toll_plaza_system.dto.UserRegistrationDto;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.entity.Role;
import com.example.toll_plaza_system.repository.UserRepository;
import com.example.toll_plaza_system.repository.RoleRepository;
import com.example.toll_plaza_system.service.EmailService;

@Service
public class UserService {
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private RoleRepository roleRepository;
    
    @Autowired
    private PasswordEncoder passwordEncoder;
    
    @Autowired
    private EmailService emailService;
    
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }
    
    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }
    
    public Optional<User> getUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }
    
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }
    
    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }
    
    public User saveUser(User user) {
        return userRepository.save(user);
    }
    
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }
    
    public List<User> getUsersWithVehicles() {
        return userRepository.findAll();
    }
    
    /**
     * Register a new user from web form
     */
    public User registerNewUser(UserRegistrationDto registrationDto) {
        // Create new user entity
        User user = new User();
        user.setUsername(registrationDto.getUsername().trim());
        user.setEmail(registrationDto.getEmail().trim());
        user.setFullName(registrationDto.getFullName().trim());
        user.setPassword(passwordEncoder.encode(registrationDto.getPassword()));
        user.setEnabled(true);
        
        // Set wallet balance to 0
        user.setWalletBalance(java.math.BigDecimal.ZERO);
        
        // Find or create ROLE_USER
        Role userRole = roleRepository.findByName("ROLE_USER")
            .orElseGet(() -> {
                Role newRole = new Role();
                newRole.setName("ROLE_USER");
                newRole.setDescription("Standard user role");
                return roleRepository.save(newRole);
            });
        
        // Assign role to user
        user.getRoles().add(userRole);
        
        // Save the user
        User savedUser = userRepository.save(user);
        
        // Send welcome email asynchronously (don't fail registration if email fails)
        try {
            emailService.sendWelcomeEmail(
                savedUser.getEmail(),
                savedUser.getFullName(),
                savedUser.getUsername()
            );
        } catch (Exception e) {
            // Log email sending failure but don't fail the registration
            System.err.println("Failed to send welcome email to " + savedUser.getEmail() + ": " + e.getMessage());
        }
        
        return savedUser;
    }
}
