// src/main/java/com/example/toll_plaza_system/controller/TollRateController.java
package com.example.toll_plaza_system.controller;

import java.util.List;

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
}