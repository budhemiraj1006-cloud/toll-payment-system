package com.example.toll_plaza_system.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.example.toll_plaza_system.entity.User;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    
    // Find user by email - for login/authentication
    Optional<User> findByEmail(String email);
    
    // Find user by username - for authentication
    Optional<User> findByUsername(String username);
    
    // Check if email already exists - for registration validation
    boolean existsByEmail(String email);
    
    // Check if username already exists - for registration validation
    boolean existsByUsername(String username);
    
    // Search users by username (case-insensitive) - for admin search functionality
    List<User> findByUsernameContainingIgnoreCase(String username);
    
    // Count total users - for dashboard statistics
    @Query("SELECT COUNT(u) FROM User u")
    long countTotalUsers();
    
    // =================== OPTIMIZED QUERIES FOR ADMIN DASHBOARD ===================
    
    /**
     * Find all users with roles eagerly loaded for admin dashboard
     * Uses JOIN FETCH to prevent N+1 query problems
     */
    @Query("SELECT DISTINCT u FROM User u LEFT JOIN FETCH u.roles ORDER BY u.id DESC")
    List<User> findAllWithRolesForAdmin();
    
    /**
     * Find users with roles by status for admin dashboard
     */
    @Query("SELECT DISTINCT u FROM User u LEFT JOIN FETCH u.roles WHERE u.enabled = :enabled ORDER BY u.id DESC")
    List<User> findAllWithRolesByEnabledStatus(boolean enabled);
    
    /**
     * Find user by ID with roles eagerly loaded
     */
    @Query("SELECT u FROM User u LEFT JOIN FETCH u.roles WHERE u.id = :id")
    Optional<User> findByIdWithRoles(Long id);
    
    /**
     * Find users with wallet balance greater than specified amount
     */
    @Query("SELECT DISTINCT u FROM User u LEFT JOIN FETCH u.roles WHERE u.walletBalance >= :minBalance ORDER BY u.walletBalance DESC")
    List<User> findUsersWithMinWalletBalance(java.math.BigDecimal minBalance);
    
    /**
     * Count active users
     */
    @Query("SELECT COUNT(u) FROM User u WHERE u.enabled = true")
    long countActiveUsers();
    
    /**
     * Count inactive users
     */
    @Query("SELECT COUNT(u) FROM User u WHERE u.enabled = false")
    long countInactiveUsers();
}
