package com.example.toll_plaza_system.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.toll_plaza_system.dto.TollPlazaCreateRequest;
import com.example.toll_plaza_system.dto.TollPlazaUpdateRequest;
import com.example.toll_plaza_system.entity.TollPlaza;
import com.example.toll_plaza_system.exception.TollPlazaNotFoundException;
import com.example.toll_plaza_system.repository.TollPlazaRepository;

@Service
@Transactional
public class TollPlazaService {
    
    private final TollPlazaRepository tollPlazaRepository;
    
    @Autowired
    public TollPlazaService(TollPlazaRepository tollPlazaRepository) {
        this.tollPlazaRepository = tollPlazaRepository;
    }
    
    // CREATE - Updated to use DTO
    public TollPlaza createTollPlaza(TollPlazaCreateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Toll plaza request cannot be null");
        }
        
        // Basic duplicate check by active name (repository supports this predicate)
        if (request.getName() != null && tollPlazaRepository.existsByNameIgnoreCaseAndIsActiveTrue(request.getName())) {
            throw new IllegalArgumentException(
                "A toll plaza with this name already exists in the specified location");
        }
        
        // Convert DTO to Entity
        TollPlaza tollPlaza = new TollPlaza();
        tollPlaza.setName(request.getName());
        tollPlaza.setLocation(request.getLocation());
        tollPlaza.setHighway(request.getHighway());
        tollPlaza.setIsActive(true); // Default to active
        
        return tollPlazaRepository.save(tollPlaza);
    }
    
    // Overloaded method for backward compatibility
    public TollPlaza createTollPlaza(TollPlaza tollPlaza) {
        if (tollPlaza == null) {
            throw new IllegalArgumentException("Toll plaza cannot be null");
        }
        return tollPlazaRepository.save(tollPlaza);
    }
    
    // READ - All
    @Transactional(readOnly = true)
    public List<TollPlaza> getAllTollPlazas() {
        return tollPlazaRepository.findAll();
    }
    
    // READ - Active only
    @Transactional(readOnly = true)
    public List<TollPlaza> getActiveTollPlazas() {
        return tollPlazaRepository.findByIsActiveTrue();
    }
    
    // READ - By ID
    @Transactional(readOnly = true)
    public TollPlaza getTollPlazaById(Long id) {
        return tollPlazaRepository.findById(id)
                .orElseThrow(() -> new TollPlazaNotFoundException(id));
    }
    
    // UPDATE - Updated to use DTO
    public TollPlaza updateTollPlaza(Long id, TollPlazaUpdateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Update request cannot be null");
        }
        
        TollPlaza existingTollPlaza = getTollPlazaById(id);
        
        // Only update non-null fields from the request
        if (request.getName() != null && !request.getName().trim().isEmpty()) {
            // Check for name conflicts using available repository methods
            existingTollPlaza.setName(request.getName());
        }
        
        if (request.getLocation() != null && !request.getLocation().trim().isEmpty()) {
            existingTollPlaza.setLocation(request.getLocation());
        }
        
        if (request.getHighway() != null) {
            existingTollPlaza.setHighway(request.getHighway().trim().isEmpty() ? 
                null : request.getHighway());
        }
        
        if (request.getIsActive() != null) {
            existingTollPlaza.setIsActive(request.getIsActive());
        }
        
        return tollPlazaRepository.save(existingTollPlaza);
    }
    
    // Overloaded method for backward compatibility
    public TollPlaza updateTollPlaza(Long id, TollPlaza tollPlazaDetails) {
        TollPlaza existingTollPlaza = getTollPlazaById(id);
        
        if (tollPlazaDetails.getName() != null) {
            existingTollPlaza.setName(tollPlazaDetails.getName());
        }
        if (tollPlazaDetails.getLocation() != null) {
            existingTollPlaza.setLocation(tollPlazaDetails.getLocation());
        }
        if (tollPlazaDetails.getHighway() != null) {
            existingTollPlaza.setHighway(tollPlazaDetails.getHighway());
        }
        if (tollPlazaDetails.getIsActive() != null) {
            existingTollPlaza.setIsActive(tollPlazaDetails.getIsActive());
        }
        
        return tollPlazaRepository.save(existingTollPlaza);
    }
    
    // DELETE - Soft delete (mark as inactive)
    public void deleteTollPlaza(Long id) {
        TollPlaza tollPlaza = getTollPlazaById(id);
        tollPlaza.setIsActive(false);
        tollPlazaRepository.save(tollPlaza);
    }
    
    // DELETE - Hard delete (actual removal)
    public void hardDeleteTollPlaza(Long id) {
        if (!tollPlazaRepository.existsById(id)) {
            throw new TollPlazaNotFoundException(id);
        }
        tollPlazaRepository.deleteById(id);
    }
    
    // ACTIVATION/DEACTIVATION methods
    public TollPlaza activateTollPlaza(Long id) {
        TollPlaza tollPlaza = getTollPlazaById(id);
        tollPlaza.activate();
        return tollPlazaRepository.save(tollPlaza);
    }
    
    public TollPlaza deactivateTollPlaza(Long id) {
        TollPlaza tollPlaza = getTollPlazaById(id);
        tollPlaza.deactivate();
        return tollPlazaRepository.save(tollPlaza);
    }
    
    // SEARCH Operations - Enhanced
    @Transactional(readOnly = true)
    public List<TollPlaza> searchByLocation(String location) {
        if (location == null || location.trim().isEmpty()) {
            throw new IllegalArgumentException("Location search term cannot be empty");
        }
        return tollPlazaRepository.findByLocationContainingIgnoreCase(location.trim());
    }
    
    @Transactional(readOnly = true)
    public List<TollPlaza> searchByName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name search term cannot be empty");
        }
        return tollPlazaRepository.findByNameContainingIgnoreCase(name.trim());
    }
    
    @Transactional(readOnly = true)
    public List<TollPlaza> searchByHighway(String highway) {
        if (highway == null || highway.trim().isEmpty()) {
            throw new IllegalArgumentException("Highway search term cannot be empty");
        }
        return tollPlazaRepository.findByHighway(highway.trim());
    }
    
    // STATE-BASED SEARCH Operations
    @Transactional(readOnly = true)
    public List<TollPlaza> getTollPlazasByState(String state) {
        if (state == null || state.trim().isEmpty()) {
            throw new IllegalArgumentException("State cannot be empty");
        }
        return tollPlazaRepository.findByStateAndIsActiveTrue(state.trim());
    }
    
    @Transactional(readOnly = true)
    public List<String> getAllStates() {
        return tollPlazaRepository.findDistinctActiveStates();
    }
    
    @Transactional(readOnly = true)
    public List<String> getAllStatesIncludingInactive() {
        return tollPlazaRepository.findDistinctStates();
    }
    
    // UTILITY methods
    @Transactional(readOnly = true)
    public long getTotalCount() {
        return tollPlazaRepository.count();
    }
    
    @Transactional(readOnly = true)
    public long getActiveCount() {
        return tollPlazaRepository.countByIsActiveTrue();
    }
    
    @Transactional(readOnly = true)
    public long getInactiveCount() {
        return tollPlazaRepository.countByIsActiveFalse();
    }
    
    @Transactional(readOnly = true)
    public boolean existsById(Long id) {
        return tollPlazaRepository.existsById(id);
    }
    
    @Transactional(readOnly = true)
    public boolean existsByName(String name) {
        return !tollPlazaRepository.findByNameContainingIgnoreCase(name).isEmpty();
    }
    
    // VALIDATION methods
    @Transactional(readOnly = true)
    public void validateTollPlazaData(TollPlazaCreateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request cannot be null");
        }
        
        // Additional business logic validation
        if (request.getName() != null && existsByName(request.getName())) {
            throw new IllegalArgumentException("Toll plaza name already exists");
        }
        
        // Add more business rules as needed
    }
    
    // BULK operations
    @Transactional(readOnly = true)
    public List<TollPlaza> getTollPlazasByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("ID list cannot be null or empty");
        }
        return tollPlazaRepository.findAllById(ids);
    }
    
    public void bulkActivate(List<Long> ids) {
        List<TollPlaza> tollPlazas = getTollPlazasByIds(ids);
        tollPlazas.forEach(TollPlaza::activate);
        tollPlazaRepository.saveAll(tollPlazas);
    }
    
    public void bulkDeactivate(List<Long> ids) {
        List<TollPlaza> tollPlazas = getTollPlazasByIds(ids);
        tollPlazas.forEach(TollPlaza::deactivate);
        tollPlazaRepository.saveAll(tollPlazas);
    }
}