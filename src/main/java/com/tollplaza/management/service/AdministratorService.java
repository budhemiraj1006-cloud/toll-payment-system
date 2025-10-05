package com.tollplaza.management.service;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.tollplaza.management.entity.Administrator;
import com.tollplaza.management.repository.AdministratorRepository;

@Service
public class AdministratorService {

    @Autowired
    private AdministratorRepository administratorRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public Optional<Administrator> findByEmail(String email) {
        return administratorRepository.findByEmail(email);
    }

    public boolean validatePassword(Administrator admin, String password) {
        return passwordEncoder.matches(password, admin.getPassword());
    }

    public Administrator save(Administrator administrator) {
        return administratorRepository.save(administrator);
    }

    public boolean existsByEmail(String email) {
        return administratorRepository.existsByEmail(email);
    }

    public Optional<Administrator> authenticate(String email, String password) {
        Optional<Administrator> adminOpt = findByEmail(email);
        if (adminOpt.isPresent() && adminOpt.get().getIsActive() && 
            validatePassword(adminOpt.get(), password)) {
            return adminOpt;
        }
        return Optional.empty();
    }
}
