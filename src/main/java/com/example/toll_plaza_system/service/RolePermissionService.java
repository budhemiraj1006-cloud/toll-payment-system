package com.example.toll_plaza_system.service;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.toll_plaza_system.dto.RoleDTO;
import com.example.toll_plaza_system.dto.UserRoleAssignmentDTO;
import com.example.toll_plaza_system.entity.Permission;
import com.example.toll_plaza_system.entity.Role;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.repository.PermissionRepository;
import com.example.toll_plaza_system.repository.RoleRepository;
import com.example.toll_plaza_system.repository.UserRepository;

@Service
@Transactional
public class RolePermissionService {
    
    @Autowired
    private RoleRepository roleRepository;
    
    @Autowired
    private PermissionRepository permissionRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    // Permission Management
    public Permission createPermission(String name, String description) {
        if (permissionRepository.existsByName(name)) {
            throw new RuntimeException("Permission already exists: " + name);
        }
        Permission permission = new Permission(name, description);
        return permissionRepository.save(permission);
    }
    
    public List<Permission> getAllPermissions() {
        return permissionRepository.findAll();
    }
    
    public Optional<Permission> getPermissionByName(String name) {
        return permissionRepository.findByName(name);
    }
    
    // Role Management
    public Role createRole(RoleDTO roleDTO) {
        if (roleRepository.existsByName(roleDTO.getName())) {
            throw new RuntimeException("Role already exists: " + roleDTO.getName());
        }
        
        Role role = new Role(roleDTO.getName(), roleDTO.getDescription());
        
        // Add permissions to role
        if (roleDTO.getPermissions() != null) {
            Set<Permission> permissions = new HashSet<>();
            for (String permissionName : roleDTO.getPermissions()) {
                Permission permission = permissionRepository.findByName(permissionName)
                    .orElseThrow(() -> new RuntimeException("Permission not found: " + permissionName));
                permissions.add(permission);
            }
            role.setPermissions(permissions);
        }
        
        return roleRepository.save(role);
    }
    
    public List<Role> getAllRoles() {
        return roleRepository.findAll();
    }
    
    public Optional<Role> getRoleByName(String name) {
        return roleRepository.findByNameWithPermissions(name);
    }
    
    public Role addPermissionToRole(String roleName, String permissionName) {
        Role role = roleRepository.findByName(roleName)
            .orElseThrow(() -> new RuntimeException("Role not found: " + roleName));
        
        Permission permission = permissionRepository.findByName(permissionName)
            .orElseThrow(() -> new RuntimeException("Permission not found: " + permissionName));
        
        role.addPermission(permission);
        return roleRepository.save(role);
    }
    
    public Role removePermissionFromRole(String roleName, String permissionName) {
        Role role = roleRepository.findByNameWithPermissions(roleName)
            .orElseThrow(() -> new RuntimeException("Role not found: " + roleName));
        
        Permission permission = permissionRepository.findByName(permissionName)
            .orElseThrow(() -> new RuntimeException("Permission not found: " + permissionName));
        
        role.removePermission(permission);
        return roleRepository.save(role);
    }
    
    // User Role Assignment
    public User assignRolesToUser(UserRoleAssignmentDTO assignmentDTO) {
        User user = userRepository.findById(assignmentDTO.getUserId())
            .orElseThrow(() -> new RuntimeException("User not found"));
        
        // Clear existing roles
        user.getRoles().clear();
        
        // Add new roles
        for (String roleName : assignmentDTO.getRoleNames()) {
            Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new RuntimeException("Role not found: " + roleName));
            user.addRole(role);
        }
        
        return userRepository.save(user);
    }
    
    public User addRoleToUser(Long userId, String roleName) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));
        
        Role role = roleRepository.findByName(roleName)
            .orElseThrow(() -> new RuntimeException("Role not found: " + roleName));
        
        user.addRole(role);
        return userRepository.save(user);
    }
    
    public User removeRoleFromUser(Long userId, String roleName) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));
        
        Role role = roleRepository.findByName(roleName)
            .orElseThrow(() -> new RuntimeException("Role not found: " + roleName));
        
        user.removeRole(role);
        return userRepository.save(user);
    }
    
    // Helper methods
    public Set<String> getUserPermissions(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));
        
        return user.getRoles().stream()
            .flatMap(role -> role.getPermissions().stream())
            .map(Permission::getName)
            .collect(Collectors.toSet());
    }
    
    public boolean userHasPermission(Long userId, String permissionName) {
        return getUserPermissions(userId).contains(permissionName);
    }
}