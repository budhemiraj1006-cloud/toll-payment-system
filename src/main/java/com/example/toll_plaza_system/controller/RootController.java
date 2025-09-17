package com.example.toll_plaza_system.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Controller
public class RootController {

    @GetMapping("/system-info")
    @ResponseBody
    public Map<String, Object> systemInfo() {
        Map<String, Object> response = new HashMap<>();
        response.put("message", "🚗 Toll Plaza Management System API");
        response.put("status", "UP");
        response.put("timestamp", LocalDateTime.now());
        response.put("version", "1.0.0");
        response.put("description", "API endpoints for toll plaza management system");
        
        Map<String, String> availableEndpoints = new HashMap<>();
        availableEndpoints.put("API Info", "/api");
        availableEndpoints.put("API Status", "/api/status");
        availableEndpoints.put("API Test", "/api/info");
        availableEndpoints.put("Health Check", "/health");
        availableEndpoints.put("Dashboard", "/dashboard");
        availableEndpoints.put("Admin", "/admin");
        availableEndpoints.put("Login", "/login");
        availableEndpoints.put("Register", "/register");
        
        response.put("available_endpoints", availableEndpoints);
        response.put("note", "The application is running successfully! Try the endpoints above.");
        
        return response;
    }

    @GetMapping("/health")
    @ResponseBody
    public Map<String, Object> health() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        response.put("timestamp", LocalDateTime.now());
        response.put("application", "Toll Plaza Management System");
        response.put("message", "Application is healthy and running");
        return response;
    }
}
