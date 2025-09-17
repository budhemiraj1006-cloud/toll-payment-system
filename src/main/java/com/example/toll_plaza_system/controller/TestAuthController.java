package com.example.toll_plaza_system.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.repository.UserRepository;

@RestController
@RequestMapping("/api/test")
public class TestAuthController {

    @Autowired
    private UserRepository userRepository;

    @GetMapping("/auth")
    public ResponseEntity<Map<String, Object>> getCurrentAuth() {
        Map<String, Object> result = new HashMap<>();
        
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            result.put("username", auth.getName());
            result.put("authenticated", auth.isAuthenticated());
            
            List<String> authorities = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());
            result.put("authorities", authorities);
            result.put("hasAdmin", authorities.contains("ROLE_ADMIN"));
        } else {
            result.put("auth", "No authentication found");
        }

        return ResponseEntity.ok(result);
    }

    @GetMapping("/admin-users")
    public ResponseEntity<List<User>> getAdminUsers() {
        List<User> users = userRepository.findAll();
        return ResponseEntity.ok(users);
    }
}
