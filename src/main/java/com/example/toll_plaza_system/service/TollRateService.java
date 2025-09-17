// src/main/java/com/example/toll_plaza_system/service/TollRateService.java
package com.example.toll_plaza_system.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.toll_plaza_system.entity.TollRate;
import com.example.toll_plaza_system.repository.TollRateRepository;

@Service
public class TollRateService {
    
    @Autowired
    private TollRateRepository tollRateRepository;
    
    public List<TollRate> getAllTollRates() {
        return tollRateRepository.findAll();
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
    
    public Optional<TollRate> getTollRateByPlazaAndVehicleType(Long plazaId, String vehicleType) {
        return tollRateRepository.findByTollPlazaIdAndVehicleType(plazaId, vehicleType);
    }
    
    public TollRate saveTollRate(TollRate tollRate) {
        return tollRateRepository.save(tollRate);
    }
    
    public void deleteTollRate(Long id) {
        tollRateRepository.deleteById(id);
    }
}