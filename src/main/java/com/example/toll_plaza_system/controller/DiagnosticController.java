// DiagnosticController.java - Create this in controller package for debugging
package com.example.toll_plaza_system.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.toll_plaza_system.repository.TollPlazaRepository;
import com.example.toll_plaza_system.repository.TransactionRepository;
import com.example.toll_plaza_system.repository.UserRepository;
import com.example.toll_plaza_system.repository.VehicleRepository;

@RestController
@RequestMapping("/api/diagnostic")
public class DiagnosticController {
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private TollPlazaRepository tollPlazaRepository;
    
    @Autowired
    private VehicleRepository vehicleRepository;
    
    @Autowired
    private TransactionRepository transactionRepository;
    
    @GetMapping("/status")
    public Map<String, Object> getDatabaseStatus() {
        Map<String, Object> status = new HashMap<>();
        
        status.put("application_status", "RUNNING");
        status.put("database_connection", "OK");
        status.put("user_count", userRepository.count());
        status.put("toll_plaza_count", tollPlazaRepository.count());
        status.put("vehicle_count", vehicleRepository.count());
        status.put("transaction_count", transactionRepository.count());
        
        // Sample data for verification
        status.put("sample_users", userRepository.findAll().stream().limit(2).toList());
        status.put("sample_toll_plazas", tollPlazaRepository.findAll().stream().limit(2).toList());
        
        return status;
    }
    
    @GetMapping("/health")
    public Map<String, String> getHealthCheck() {
        Map<String, String> health = new HashMap<>();
        health.put("status", "UP");
        health.put("database", "CONNECTED");
        health.put("message", "Toll Plaza Management System is running successfully");
        return health;
    }
}