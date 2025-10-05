package com.example.toll_plaza_system.config;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.toll_plaza_system.entity.Role;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.repository.RoleRepository;
import com.example.toll_plaza_system.repository.UserRepository;
import com.tollplaza.management.entity.Administrator;
import com.tollplaza.management.repository.AdministratorRepository;

@Component
@Order(1) // Run before DataInitializationComponent
public class ForceCreateAdminComponent implements CommandLineRunner {

    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private RoleRepository roleRepository;
    
    @Autowired
    private PasswordEncoder passwordEncoder;
    
    @Autowired
    private AdministratorRepository administratorRepository;
    
    @Override
    @Transactional
    public void run(String... args) throws Exception {
        System.out.println("🔐 FORCE CREATING ADMIN ACCOUNT...");
        
        try {
            // Ensure ROLE_ADMIN exists
            Role adminRole = roleRepository.findByName("ROLE_ADMIN").orElse(null);
            if (adminRole == null) {
                adminRole = new Role("ROLE_ADMIN", "Administrator role with full system access");
                adminRole = roleRepository.save(adminRole);
                System.out.println("✅ Created ROLE_ADMIN");
            }
            
            // Re-fetch the role to ensure it's attached to the current session
            adminRole = roleRepository.findByName("ROLE_ADMIN").orElse(adminRole);
            
            // Check if admin user already exists
            Optional<User> existingAdmin = userRepository.findByUsername("budhemiraj26@gmail.com");
            
            if (existingAdmin.isPresent()) {
                // Update existing admin user
                User adminUser = existingAdmin.get();
                
                // Update password (in case it was wrong)
                adminUser.setPassword(passwordEncoder.encode("india@11"));
                
                // Clear existing roles and add fresh admin role
                adminUser.getRoles().clear();
                adminUser.getRoles().add(adminRole);
                System.out.println("✅ Added ROLE_ADMIN to existing user");
                
                // Ensure user is enabled
                adminUser.setEnabled(true);
                
                // Update user details
                adminUser.setFullName("Miraj Manoj Budhe");
                adminUser.setEmail("budhemiraj26@gmail.com");
                
                userRepository.save(adminUser);
                System.out.println("✅ UPDATED ADMIN USER: " + adminUser.getUsername() + " with ROLE_ADMIN");
                
            } else {
                // Create new admin user
                User adminUser = new User(
                    "budhemiraj26@gmail.com", 
                    passwordEncoder.encode("india@11"), 
                    "budhemiraj26@gmail.com", 
                    "Miraj Manoj Budhe"
                );
                adminUser.setEnabled(true);
                
                // Use direct collection manipulation instead of helper method
                adminUser.getRoles().add(adminRole);
                
                userRepository.save(adminUser);
                System.out.println("✅ CREATED NEW ADMIN USER: " + adminUser.getUsername() + " with ROLE_ADMIN");
            }
            
            // Verify admin user exists and has correct role
            Optional<User> verifyAdmin = userRepository.findByUsername("budhemiraj26@gmail.com");
            if (verifyAdmin.isPresent()) {
                User admin = verifyAdmin.get();
                boolean hasAdminRole = admin.getRoles().stream()
                    .anyMatch(role -> "ROLE_ADMIN".equals(role.getName()));
                
                System.out.println("🔍 ADMIN VERIFICATION:");
                System.out.println("  Username: " + admin.getUsername());
                System.out.println("  Email: " + admin.getEmail());
                System.out.println("  Enabled: " + admin.isEnabled());
                System.out.println("  Has ROLE_ADMIN: " + hasAdminRole);
                System.out.println("  Roles: " + admin.getRoles().stream()
                    .map(Role::getName).toArray());
                
                if (hasAdminRole && admin.isEnabled()) {
                    System.out.println("🎉 ADMIN ACCOUNT READY FOR LOGIN!");
                } else {
                    System.err.println("❌ ADMIN ACCOUNT SETUP FAILED!");
                }
            }
            
            // Create administrator entry in ADMINISTRATORS table
            createAdministratorEntry();
            
        } catch (Exception e) {
            System.err.println("❌ Error creating admin account: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void createAdministratorEntry() {
        try {
            // Check if administrator entry already exists
            Optional<Administrator> existingAdmin = administratorRepository.findByEmail("budhemiraj26@gmail.com");
            
            if (!existingAdmin.isPresent()) {
                // Create new administrator entry
                Administrator administrator = new Administrator();
                administrator.setName("Miraj Manoj Budhe");
                administrator.setEmail("budhemiraj26@gmail.com");
                administrator.setPassword(passwordEncoder.encode("india@11"));
                administrator.setPhoneNumber("+91-9876543210"); // Default phone number
                administrator.setIsActive(true);
                administrator.setCreatedAt(LocalDateTime.now());
                
                administratorRepository.save(administrator);
                System.out.println("✅ CREATED ADMINISTRATOR ENTRY: " + administrator.getEmail());
            } else {
                // Update existing administrator
                Administrator administrator = existingAdmin.get();
                administrator.setPassword(passwordEncoder.encode("india@11"));
                administrator.setIsActive(true);
                administratorRepository.save(administrator);
                System.out.println("✅ UPDATED ADMINISTRATOR ENTRY: " + administrator.getEmail());
            }
        } catch (Exception e) {
            System.err.println("❌ Error creating administrator entry: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
