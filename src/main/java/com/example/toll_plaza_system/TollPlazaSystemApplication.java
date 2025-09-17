package com.example.toll_plaza_system;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
@EntityScan({"com.example.toll_plaza_system.entity", "com.tollplaza.management.entity"})
@EnableJpaRepositories(basePackages = {"com.example.toll_plaza_system.repository", "com.tollplaza.management.repository"})
@ComponentScan(basePackages = {"com.example.toll_plaza_system", "com.tollplaza.management"})
@EnableScheduling
public class TollPlazaSystemApplication {

	public static void main(String[] args) {
		System.out.println("Starting Toll Plaza System Application...");
		try {
			ConfigurableApplicationContext context = SpringApplication.run(TollPlazaSystemApplication.class, args);
			System.out.println("Application started successfully! Server is running.");
			System.out.println("Context active: " + context.isActive());
			System.out.println("Context running: " + context.isRunning());
		} catch (Exception e) {
			System.err.println("Application failed to start: " + e.getMessage());
			e.printStackTrace();
		}
	}

}
