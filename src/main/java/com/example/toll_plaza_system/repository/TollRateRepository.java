package com.example.toll_plaza_system.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.toll_plaza_system.entity.TollRate;
import com.example.toll_plaza_system.entity.TollPlaza;

@Repository
public interface TollRateRepository extends JpaRepository<TollRate, Long> {
    
    List<TollRate> findByTollPlazaId(Long plazaId);
    
    Optional<TollRate> findByTollPlazaIdAndVehicleType(Long plazaId, String vehicleType);
    
    Optional<TollRate> findByTollPlazaAndVehicleTypeAndIsActive(TollPlaza tollPlaza, String vehicleType, Boolean isActive);
    
    List<TollRate> findByTollPlazaAndIsActive(TollPlaza tollPlaza, Boolean isActive);
}
