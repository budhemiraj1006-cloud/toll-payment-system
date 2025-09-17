package com.example.toll_plaza_system.controller;

import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.toll_plaza_system.dto.RoleDTO;
import com.example.toll_plaza_system.dto.UserRoleAssignmentDTO;
import com.example.toll_plaza_system.entity.Permission;
import com.example.toll_plaza_system.entity.Role;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.service.RolePermissionService;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class RolePermissionController {
    
    @Autowired
    private RolePermissionService rolePermissionService;
    
    // Permission endpoints
    @PostMapping("/permissions")
    public ResponseEntity<Permission> createPermission(
            @RequestParam String name, 
            @RequestParam String description) {
        try {
            Permission permission = rolePermissionService.createPermission(name, description);
            return ResponseEntity.ok(permission);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @GetMapping("/permissions")
    public ResponseEntity<List<Permission>> getAllPermissions() {
        return ResponseEntity.ok(rolePermissionService.getAllPermissions());
    }
    
    // Role endpoints
    @PostMapping("/roles")
    public ResponseEntity<Role> createRole(@RequestBody RoleDTO roleDTO) {
        try {
            Role role = rolePermissionService.createRole(roleDTO);
            return ResponseEntity.ok(role);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @GetMapping("/roles")
    public ResponseEntity<List<Role>> getAllRoles() {
        return ResponseEntity.ok(rolePermissionService.getAllRoles());
    }
    
    @PostMapping("/roles/{roleName}/permissions/{permissionName}")
    public ResponseEntity<Role> addPermissionToRole(
            @PathVariable String roleName, 
            @PathVariable String permissionName) {
        try {
            Role role = rolePermissionService.addPermissionToRole(roleName, permissionName);
            return ResponseEntity.ok(role);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @DeleteMapping("/roles/{roleName}/permissions/{permissionName}")
    public ResponseEntity<Role> removePermissionFromRole(
            @PathVariable String roleName, 
            @PathVariable String permissionName) {
        try {
            Role role = rolePermissionService.removePermissionFromRole(roleName, permissionName);
            return ResponseEntity.ok(role);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    // User role assignment endpoints
    @PostMapping("/users/assign-roles")
    public ResponseEntity<User> assignRolesToUser(@RequestBody UserRoleAssignmentDTO assignmentDTO) {
        try {
            User user = rolePermissionService.assignRolesToUser(assignmentDTO);
            return ResponseEntity.ok(user);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @PostMapping("/users/{userId}/roles/{roleName}")
    public ResponseEntity<User> addRoleToUser(
            @PathVariable Long userId, 
            @PathVariable String roleName) {
        try {
            User user = rolePermissionService.addRoleToUser(userId, roleName);
            return ResponseEntity.ok(user);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @DeleteMapping("/users/{userId}/roles/{roleName}")
    public ResponseEntity<User> removeRoleFromUser(
            @PathVariable Long userId, 
            @PathVariable String roleName) {
        try {
            User user = rolePermissionService.removeRoleFromUser(userId, roleName);
            return ResponseEntity.ok(user);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @GetMapping("/users/{userId}/permissions")
    public ResponseEntity<Set<String>> getUserPermissions(@PathVariable Long userId) {
        try {
            Set<String> permissions = rolePermissionService.getUserPermissions(userId);
            return ResponseEntity.ok(permissions);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }
}