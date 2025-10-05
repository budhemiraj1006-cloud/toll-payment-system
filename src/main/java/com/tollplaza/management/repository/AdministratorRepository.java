package com.tollplaza.management.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.tollplaza.management.entity.Administrator;

@Repository
public interface AdministratorRepository extends JpaRepository<Administrator, Long> {
    
    Optional<Administrator> findByEmail(String email);
    
    boolean existsByEmail(String email);
    
    List<Administrator> findByIsActiveTrueOrderByNameAsc();
    
}
