// src/main/java/com/example/toll_plaza_system/controller/TollRateController.java
package com.example.toll_plaza_system.controller;

import java.util.List;
import java.util.Map;
import java.util.HashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.toll_plaza_system.entity.TollRate;
import com.example.toll_plaza_system.service.TollRateService;

@RestController
@RequestMapping("/api/toll-rates")
@CrossOrigin(origins = "*")
public class TollRateController {
    
    @Autowired
    private TollRateService tollRateService;
    
    @GetMapping
    public List<TollRate> getAllTollRates() {
        return tollRateService.getAllTollRates();
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<TollRate> getTollRateById(@PathVariable Long id) {
        return tollRateService.getTollRateById(id)
                .map(tollRate -> ResponseEntity.ok().body(tollRate))
                .orElse(ResponseEntity.notFound().build());
    }
    
    @GetMapping("/plaza/{plazaId}")
    public List<TollRate> getTollRatesByPlaza(@PathVariable Long plazaId) {
        return tollRateService.getTollRatesByPlaza(plazaId);
    }
    
    @GetMapping("/plaza/{plazaId}/vehicle-type/{vehicleType}")
    public ResponseEntity<TollRate> getTollRateByPlazaAndVehicleType(
            @PathVariable Long plazaId, 
            @PathVariable String vehicleType) {
        return tollRateService.getTollRateByPlazaAndVehicleType(plazaId, vehicleType)
                .map(tollRate -> ResponseEntity.ok().body(tollRate))
                .orElse(ResponseEntity.notFound().build());
    }
    
    @PostMapping
    public TollRate createTollRate(@RequestBody TollRate tollRate) {
        return tollRateService.saveTollRate(tollRate);
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<TollRate> updateTollRate(@PathVariable Long id, @RequestBody TollRate tollRate) {
        return tollRateService.getTollRateById(id)
                .map(existingRate -> {
                    return ResponseEntity.ok(tollRateService.saveTollRate(tollRate));
                })
                .orElse(ResponseEntity.notFound().build());
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTollRate(@PathVariable Long id) {
        return tollRateService.getTollRateById(id)
                .map(tollRate -> {
                    tollRateService.deleteTollRate(id);
                    return ResponseEntity.ok().build();
                })
                .orElse(ResponseEntity.notFound().build());
    }
    
    // =================== PUBLIC REAL-TIME TOLL RATES API ===================
    
    @GetMapping("/active")
    public ResponseEntity<Map<String, Object>> getActiveTollRates() {
        try {
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("tollRates", tollRateService.getActiveTollRates());
            response.put("lastUpdated", java.time.LocalDateTime.now());
            response.put("message", "Active toll rates retrieved successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error retrieving active toll rates: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    @GetMapping("/plaza/{plazaId}/active")
    public ResponseEntity<Map<String, Object>> getActiveTollRatesByPlaza(@PathVariable Long plazaId) {
        try {
            List<TollRate> activeTollRates = tollRateService.getActiveTollRatesByPlaza(plazaId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("plazaId", plazaId);
            response.put("tollRates", activeTollRates);
            response.put("ratesCount", activeTollRates.size());
            response.put("lastUpdated", java.time.LocalDateTime.now());
            response.put("message", "Active toll rates for plaza retrieved successfully");
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error retrieving toll rates for plaza: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    @GetMapping("/plaza/{plazaId}/vehicle/{vehicleType}/active")
    public ResponseEntity<Map<String, Object>> getActiveTollRateForVehicleType(
            @PathVariable Long plazaId, 
            @PathVariable String vehicleType) {
        try {
            java.util.Optional<TollRate> tollRateOpt = tollRateService.getActiveTollRateByPlazaAndVehicleType(plazaId, vehicleType.toUpperCase());
            
            Map<String, Object> response = new HashMap<>();
            
            if (tollRateOpt.isPresent()) {
                TollRate tollRate = tollRateOpt.get();
                response.put("success", true);
                response.put("plazaId", plazaId);
                response.put("vehicleType", vehicleType.toUpperCase());
                response.put("tollRate", tollRate);
                response.put("rate", tollRate.getRate());
                response.put("description", tollRate.getDescription());
                response.put("plazaName", tollRate.getTollPlaza().getName());
                response.put("plazaLocation", tollRate.getTollPlaza().getLocation());
                response.put("lastUpdated", tollRate.getUpdatedAt());
                response.put("message", "Toll rate found for " + vehicleType.toUpperCase() + " at " + tollRate.getTollPlaza().getName());
            } else {
                response.put("success", false);
                response.put("plazaId", plazaId);
                response.put("vehicleType", vehicleType.toUpperCase());
                response.put("message", "No active toll rate found for " + vehicleType.toUpperCase() + " at the specified plaza");
                return ResponseEntity.notFound().build();
            }
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error retrieving toll rate: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    @GetMapping("/calculate")
    public ResponseEntity<Map<String, Object>> calculateTollAmount(
            @RequestParam Long plazaId,
            @RequestParam String vehicleType) {
        try {
            java.util.Optional<TollRate> tollRateOpt = tollRateService.getActiveTollRateByPlazaAndVehicleType(plazaId, vehicleType.toUpperCase());
            
            Map<String, Object> response = new HashMap<>();
            
            if (tollRateOpt.isPresent()) {
                TollRate tollRate = tollRateOpt.get();
                response.put("success", true);
                response.put("plazaId", plazaId);
                response.put("vehicleType", vehicleType.toUpperCase());
                response.put("tollAmount", tollRate.getRate());
                response.put("currency", "INR");
                response.put("plazaName", tollRate.getTollPlaza().getName());
                response.put("plazaLocation", tollRate.getTollPlaza().getLocation());
                response.put("description", tollRate.getDescription());
                response.put("calculatedAt", java.time.LocalDateTime.now());
                response.put("message", "Toll amount calculated successfully");
            } else {
                response.put("success", false);
                response.put("plazaId", plazaId);
                response.put("vehicleType", vehicleType.toUpperCase());
                response.put("message", "No toll rate available for " + vehicleType.toUpperCase() + " at the specified plaza");
                return ResponseEntity.notFound().build();
            }
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error calculating toll amount: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    @GetMapping("/rates-by-plaza")
    public ResponseEntity<Map<String, Object>> getAllRatesByPlaza() {
        try {
            List<TollRate> allRates = tollRateService.getActiveTollRates();
            
            // Group rates by plaza
            Map<String, List<TollRate>> ratesByPlaza = allRates.stream()
                .filter(rate -> rate.getTollPlaza() != null)
                .collect(java.util.stream.Collectors.groupingBy(
                    rate -> rate.getTollPlaza().getName(),
                    java.util.LinkedHashMap::new,
                    java.util.stream.Collectors.toList()
                ));
            
            // Create structured response with plaza information
            Map<String, Object> structuredRates = new HashMap<>();
            for (Map.Entry<String, List<TollRate>> entry : ratesByPlaza.entrySet()) {
                String plazaName = entry.getKey();
                List<TollRate> plazaRates = entry.getValue();
                
                if (!plazaRates.isEmpty()) {
                    TollRate firstRate = plazaRates.get(0);
                    Map<String, Object> plazaInfo = new HashMap<>();
                    plazaInfo.put("plazaId", firstRate.getTollPlaza().getId());
                    plazaInfo.put("plazaName", plazaName);
                    plazaInfo.put("location", firstRate.getTollPlaza().getLocation());
                    plazaInfo.put("highway", firstRate.getTollPlaza().getHighway());
                    
                    // Create rates map by vehicle type
                    Map<String, Object> vehicleRates = new HashMap<>();
                    for (TollRate rate : plazaRates) {
                        Map<String, Object> rateInfo = new HashMap<>();
                        rateInfo.put("rate", rate.getRate());
                        rateInfo.put("description", rate.getDescription());
                        rateInfo.put("lastUpdated", rate.getUpdatedAt());
                        vehicleRates.put(rate.getVehicleType(), rateInfo);
                    }
                    plazaInfo.put("rates", vehicleRates);
                    
                    structuredRates.put(plazaName, plazaInfo);
                }
            }
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("plazasCount", structuredRates.size());
            response.put("totalActiveRates", allRates.size());
            response.put("tollRatesByPlaza", structuredRates);
            response.put("lastUpdated", java.time.LocalDateTime.now());
            response.put("message", "All active toll rates grouped by plaza retrieved successfully");
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error retrieving toll rates by plaza: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
}
