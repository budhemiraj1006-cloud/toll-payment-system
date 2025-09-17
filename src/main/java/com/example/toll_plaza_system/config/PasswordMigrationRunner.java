package com.example.toll_plaza_system.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.toll_plaza_system.repository.UserRepository;
import com.example.toll_plaza_system.entity.User;

@Component
@Profile({"default","dev"})
public class PasswordMigrationRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(PasswordMigrationRunner.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        try {
            for (User u : userRepository.findAll()) {
                String pw = u.getPassword();
                if (pw == null || pw.isBlank()) continue;
                if (pw.startsWith("$2a$") || pw.startsWith("$2b$") || pw.startsWith("$2y$")) continue; // already bcrypt
                String hashed = passwordEncoder.encode(pw);
                u.setPassword(hashed);
                userRepository.save(u);
                log.info("Migrated password for user {} to bcrypt", u.getUsername());
            }
        } catch (Exception e) {
            log.warn("Password migration skipped: {}", e.getMessage());
        }
    }
}


