// src/main/java/com/example/toll_plaza_system/service/TollRateService.java
package com.example.toll_plaza_system.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.HashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.toll_plaza_system.entity.TollRate;
import com.example.toll_plaza_system.entity.TollPlaza;
import com.example.toll_plaza_system.repository.TollRateRepository;
import com.example.toll_plaza_system.repository.TollPlazaRepository;

@Service
@Transactional
public class TollRateService {
    
    @Autowired
    private TollRateRepository tollRateRepository;
    
    @Autowired
    private TollPlazaRepository tollPlazaRepository;
    
    public List<TollRate> getAllTollRates() {
        return tollRateRepository.findAll();
    }
    
    public List<TollRate> getActiveTollRates() {
        return tollRateRepository.findAll().stream()
            .filter(rate -> Boolean.TRUE.equals(rate.getIsActive()))
            .collect(java.util.stream.Collectors.toList());
    }
    
    public Optional<TollRate> getTollRateById(Long id) {
        return tollRateRepository.findById(id);
    }
    
    public Optional<TollRate> findByTollPlazaAndVehicleType(Long tollPlazaId, String vehicleType) {
        return tollRateRepository.findByTollPlazaIdAndVehicleType(tollPlazaId, vehicleType);
    }
    
    public List<TollRate> getTollRatesByPlaza(Long plazaId) {
        return tollRateRepository.findByTollPlazaId(plazaId);
    }
    
    public List<TollRate> getActiveTollRatesByPlaza(Long plazaId) {
        Optional<TollPlaza> plaza = tollPlazaRepository.findById(plazaId);
        if (plaza.isPresent()) {
            return tollRateRepository.findByTollPlazaAndIsActive(plaza.get(), true);
        }
        return java.util.Collections.emptyList();
    }
    
    public Optional<TollRate> getTollRateByPlazaAndVehicleType(Long plazaId, String vehicleType) {
        return tollRateRepository.findByTollPlazaIdAndVehicleType(plazaId, vehicleType);
    }
    
    public Optional<TollRate> getActiveTollRateByPlazaAndVehicleType(Long plazaId, String vehicleType) {
        Optional<TollPlaza> plaza = tollPlazaRepository.findById(plazaId);
        if (plaza.isPresent()) {
            return tollRateRepository.findByTollPlazaAndVehicleTypeAndIsActive(plaza.get(), vehicleType, true);
        }
        return Optional.empty();
    }
    
    public TollRate saveTollRate(TollRate tollRate) {
        if (tollRate.getTollRateId() == null) {
            // New toll rate
            tollRate.setCreatedAt(LocalDateTime.now());
        }
        tollRate.setUpdatedAt(LocalDateTime.now());
        return tollRateRepository.save(tollRate);
    }
    
    public TollRate createTollRate(Long plazaId, String vehicleType, BigDecimal rate, String description) {
        Optional<TollPlaza> plaza = tollPlazaRepository.findById(plazaId);
        if (plaza.isEmpty()) {
            throw new IllegalArgumentException("Toll plaza not found with ID: " + plazaId);
        }
        
        // Check if rate already exists for this plaza and vehicle type
        Optional<TollRate> existing = getTollRateByPlazaAndVehicleType(plazaId, vehicleType);
        if (existing.isPresent()) {
            throw new IllegalArgumentException("Toll rate already exists for " + vehicleType + " at " + plaza.get().getName());
        }
        
        TollRate tollRate = new TollRate();
        tollRate.setTollPlaza(plaza.get());
        tollRate.setVehicleType(vehicleType);
        tollRate.setRate(rate);
        tollRate.setDescription(description);
        tollRate.setIsActive(true);
        tollRate.setCreatedAt(LocalDateTime.now());
        tollRate.setUpdatedAt(LocalDateTime.now());
        
        return tollRateRepository.save(tollRate);
    }
    
    public TollRate updateTollRate(Long rateId, BigDecimal newRate, String description, Boolean isActive) {
        Optional<TollRate> existing = getTollRateById(rateId);
        if (existing.isEmpty()) {
            throw new IllegalArgumentException("Toll rate not found with ID: " + rateId);
        }
        
        TollRate tollRate = existing.get();
        if (newRate != null) {
            tollRate.setRate(newRate);
        }
        if (description != null) {
            tollRate.setDescription(description);
        }
        if (isActive != null) {
            tollRate.setIsActive(isActive);
        }
        tollRate.setUpdatedAt(LocalDateTime.now());
        
        return tollRateRepository.save(tollRate);
    }
    
    public TollRate toggleTollRateStatus(Long rateId) {
        Optional<TollRate> existing = getTollRateById(rateId);
        if (existing.isEmpty()) {
            throw new IllegalArgumentException("Toll rate not found with ID: " + rateId);
        }
        
        TollRate tollRate = existing.get();
        tollRate.setIsActive(!Boolean.TRUE.equals(tollRate.getIsActive()));
        tollRate.setUpdatedAt(LocalDateTime.now());
        
        return tollRateRepository.save(tollRate);
    }
    
    public void deleteTollRate(Long id) {
        if (!tollRateRepository.existsById(id)) {
            throw new IllegalArgumentException("Toll rate not found with ID: " + id);
        }
        tollRateRepository.deleteById(id);
    }
    
    public void bulkUpdateRates(List<Long> rateIds, BigDecimal newRate) {
        for (Long rateId : rateIds) {
            updateTollRate(rateId, newRate, null, null);
        }
    }
    
    public void bulkToggleStatus(List<Long> rateIds, Boolean isActive) {
        for (Long rateId : rateIds) {
            updateTollRate(rateId, null, null, isActive);
        }
    }
    
    public Map<String, Object> getTollRateStatistics() {
        Map<String, Object> stats = new HashMap<>();
        List<TollRate> allRates = getAllTollRates();
        
        long totalRates = allRates.size();
        long activeRates = allRates.stream().filter(r -> Boolean.TRUE.equals(r.getIsActive())).count();
        long inactiveRates = totalRates - activeRates;
        
        // Get unique plazas with rates
        long plazasWithRates = allRates.stream()
            .filter(r -> r.getTollPlaza() != null)
            .map(r -> r.getTollPlaza().getId())
            .distinct()
            .count();
        
        // Get vehicle type breakdown
        Map<String, Long> vehicleTypeBreakdown = allRates.stream()
            .filter(r -> Boolean.TRUE.equals(r.getIsActive()))
            .collect(java.util.stream.Collectors.groupingBy(
                TollRate::getVehicleType,
                java.util.stream.Collectors.counting()
            ));
        
        stats.put("totalRates", totalRates);
        stats.put("activeRates", activeRates);
        stats.put("inactiveRates", inactiveRates);
        stats.put("plazasWithRates", plazasWithRates);
        stats.put("vehicleTypeBreakdown", vehicleTypeBreakdown);
        stats.put("lastUpdated", LocalDateTime.now());
        
        return stats;
    }
    
    public List<String> getSupportedVehicleTypes() {
        return java.util.Arrays.asList("CAR", "MOTORCYCLE", "TRUCK", "BUS", "AUTO_RICKSHAW");
    }
}
