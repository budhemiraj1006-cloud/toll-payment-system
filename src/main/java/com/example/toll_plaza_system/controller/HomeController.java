package com.example.toll_plaza_system.controller;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HomeController {
    
    @GetMapping("/api/info")
    public Map<String, Object> root() {
        Map<String, Object> response = new HashMap<>();
        response.put("message", "🚗 Welcome to Toll Plaza Management System");
        response.put("status", "UP");
        response.put("timestamp", LocalDateTime.now());
        response.put("version", "1.0.0");
        response.put("description", "A comprehensive toll plaza management system");
        response.put("note", "This is a REST API. Use the endpoints below to interact with the system.");
        
        Map<String, String> endpoints = new HashMap<>();
        endpoints.put("test", "/api/test");
        endpoints.put("health", "/api/test/health");
        endpoints.put("status", "/api/status");
        endpoints.put("api_info", "/api");
        
        response.put("available_endpoints", endpoints);
        return response;
    }
    
    @GetMapping("/api/status")
    public Map<String, Object> home() {
        Map<String, Object> response = new HashMap<>();
        response.put("message", "🚗 Welcome to Toll Plaza Management System");
        response.put("status", "UP");
        response.put("timestamp", LocalDateTime.now());
        response.put("version", "1.0.0");
        response.put("description", "A comprehensive toll plaza management system");
        
        Map<String, String> endpoints = new HashMap<>();
        endpoints.put("test", "/test");
        endpoints.put("health", "/test/health");
        endpoints.put("users", "/api/users");
        endpoints.put("vehicles", "/api/vehicles");
        endpoints.put("toll-plazas", "/api/toll-plazas");
        endpoints.put("transactions", "/api/transactions");
        endpoints.put("administrators", "/api/administrators");
        
        response.put("available_endpoints", endpoints);
        return response;
    }
    
    @GetMapping("/api")
    public Map<String, Object> apiInfo() {
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Toll Plaza Management System API");
        response.put("status", "UP");
        response.put("timestamp", LocalDateTime.now());
        
        Map<String, String> endpoints = new HashMap<>();
        endpoints.put("users", "/api/users");
        endpoints.put("vehicles", "/api/vehicles");
        endpoints.put("toll-plazas", "/api/toll-plazas");
        endpoints.put("transactions", "/api/transactions");
        endpoints.put("administrators", "/api/administrators");
        
        response.put("endpoints", endpoints);
        return response;
    }
}
