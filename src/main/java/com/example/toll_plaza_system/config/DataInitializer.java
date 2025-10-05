// src/main/java/com/example/toll_plaza_system/config/DataInitializer.java
package com.example.toll_plaza_system.config;

import java.math.BigDecimal;
import java.util.Arrays;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.example.toll_plaza_system.entity.TollPlaza;
import com.example.toll_plaza_system.entity.TollRate;
import com.example.toll_plaza_system.repository.TollPlazaRepository;

@Component
public class DataInitializer implements CommandLineRunner {
    
    @Autowired
    private TollPlazaRepository tollPlazaRepository;
    
    @Override
    public void run(String... args) throws Exception {
        if (tollPlazaRepository.count() == 0) {
            // initializeSampleData(); // <-- Commented out to disable sample toll plaza data
            System.out.println("Sample toll plaza data initialization is disabled.");
        }
    }
    
    private void initializeSampleData() {
        // Create toll plazas - Major Highways and Expressways across India
        TollPlaza plaza1 = new TollPlaza("Mumbai-Pune Expressway Plaza", "Khopoli, Maharashtra", "Mumbai-Pune Expressway", 
            "Main toll plaza on Mumbai-Pune expressway with 24/7 operations", "02212345678", "mumbai-pune@tollplaza.com", null);
        TollPlaza plaza2 = new TollPlaza("Delhi-Gurgaon Plaza", "Gurgaon, Haryana", "NH-48", 
            "Entry point to Gurgaon from Delhi with advanced payment systems", "01112345678", "delhi-gurgaon@tollplaza.com", null);
        TollPlaza plaza3 = new TollPlaza("Chennai-Bangalore Plaza", "Krishnagiri, Tamil Nadu", "NH-44", 
            "Midway toll plaza on Chennai-Bangalore route", "04412345678", "chennai-bangalore@tollplaza.com", null);
        TollPlaza plaza4 = new TollPlaza("Kolkata-Durgapur Plaza", "Durgapur, West Bengal", "NH-19", 
            "Major toll plaza on Kolkata-Durgapur highway", "03312345678", "kolkata-durgapur@tollplaza.com", null);
        TollPlaza plaza5 = new TollPlaza("Hyderabad-Vijayawada Plaza", "Suryapet, Telangana", "NH-65", 
            "Toll plaza connecting Hyderabad to Vijayawada", "04012345678", "hyderabad-vijayawada@tollplaza.com", null);
        TollPlaza plaza6 = new TollPlaza("Ahmedabad-Vadodara Plaza", "Nadiad, Gujarat", "NH-48", 
            "Expressway toll plaza between Ahmedabad and Vadodara", "07912345678", "ahmedabad-vadodara@tollplaza.com", null);
        TollPlaza plaza7 = new TollPlaza("Bangalore-Mysore Plaza", "Ramanagara, Karnataka", "NH-275", 
            "Toll plaza on Bangalore-Mysore highway", "08012345678", "bangalore-mysore@tollplaza.com", null);
        TollPlaza plaza8 = new TollPlaza("Jaipur-Ajmer Plaza", "Kishangarh, Rajasthan", "NH-8", 
            "Toll plaza on Jaipur-Ajmer route", "01411234567", "jaipur-ajmer@tollplaza.com", null);
        TollPlaza plaza9 = new TollPlaza("Pune-Nashik Plaza", "Sangamner, Maharashtra", "NH-50", 
            "Toll plaza connecting Pune to Nashik", "02012345678", "pune-nashik@tollplaza.com", null);
        TollPlaza plaza10 = new TollPlaza("Kochi-Thrissur Plaza", "Angamaly, Kerala", "NH-544", 
            "Toll plaza on Kochi-Thrissur highway", "04841234567", "kochi-thrissur@tollplaza.com", null);
        TollPlaza plaza11 = new TollPlaza("Indore-Bhopal Plaza", "Dewas, Madhya Pradesh", "NH-52", 
            "Toll plaza connecting Indore to Bhopal", "07311234567", "indore-bhopal@tollplaza.com", null);
        TollPlaza plaza12 = new TollPlaza("Chandigarh-Shimla Plaza", "Kalka, Haryana", "NH-5", 
            "Toll plaza on Chandigarh-Shimla highway", "01721234567", "chandigarh-shimla@tollplaza.com", null);
        TollPlaza plaza13 = new TollPlaza("Bhubaneswar-Cuttack Plaza", "Cuttack, Odisha", "NH-16", 
            "Toll plaza connecting Bhubaneswar to Cuttack", "06741234567", "bhubaneswar-cuttack@tollplaza.com", null);
        TollPlaza plaza14 = new TollPlaza("Patna-Gaya Plaza", "Bodh Gaya, Bihar", "NH-83", 
            "Toll plaza on Patna-Gaya route", "06121234567", "patna-gaya@tollplaza.com", null);
        TollPlaza plaza15 = new TollPlaza("Guwahati-Shillong Plaza", "Nongpoh, Meghalaya", "NH-40", 
            "Toll plaza connecting Guwahati to Shillong", "03611234567", "guwahati-shillong@tollplaza.com", null);
        
        // Save plazas first
        plaza1 = tollPlazaRepository.save(plaza1);
        plaza2 = tollPlazaRepository.save(plaza2);
        plaza3 = tollPlazaRepository.save(plaza3);
        plaza4 = tollPlazaRepository.save(plaza4);
        plaza5 = tollPlazaRepository.save(plaza5);
        plaza6 = tollPlazaRepository.save(plaza6);
        plaza7 = tollPlazaRepository.save(plaza7);
        plaza8 = tollPlazaRepository.save(plaza8);
        plaza9 = tollPlazaRepository.save(plaza9);
        plaza10 = tollPlazaRepository.save(plaza10);
        plaza11 = tollPlazaRepository.save(plaza11);
        plaza12 = tollPlazaRepository.save(plaza12);
        plaza13 = tollPlazaRepository.save(plaza13);
        plaza14 = tollPlazaRepository.save(plaza14);
        plaza15 = tollPlazaRepository.save(plaza15);
        
        // Create comprehensive toll rates with specific focus on affordable rates (below ₹50 for some vehicle types)
        // Mumbai-Pune Expressway - Premium expressway rates
        createDetailedTollRates(plaza1, "45.00", "25.00", "75.00", "120.00", "195.00");
        // Delhi-Gurgaon - Urban toll rates with affordable motorcycle rates
        createDetailedTollRates(plaza2, "40.00", "20.00", "65.00", "105.00", "170.00");
        // Chennai-Bangalore - Southern highway rates
        createDetailedTollRates(plaza3, "50.00", "30.00", "80.00", "130.00", "210.00");
        // Kolkata-Durgapur - Eastern region affordable rates
        createDetailedTollRates(plaza4, "35.00", "18.00", "55.00", "90.00", "145.00");
        // Hyderabad-Vijayawada - Telangana state highway
        createDetailedTollRates(plaza5, "42.00", "22.00", "68.00", "110.00", "175.00");
        // Ahmedabad-Vadodara - Gujarat expressway
        createDetailedTollRates(plaza6, "48.00", "28.00", "78.00", "125.00", "200.00");
        // Bangalore-Mysore - Karnataka state highway
        createDetailedTollRates(plaza7, "38.00", "19.00", "62.00", "100.00", "160.00");
        // Jaipur-Ajmer - Rajasthan regional route
        createDetailedTollRates(plaza8, "32.00", "16.00", "50.00", "82.00", "132.00");
        // Pune-Nashik - Maharashtra state highway
        createDetailedTollRates(plaza9, "44.00", "24.00", "72.00", "115.00", "185.00");
        // Kochi-Thrissur - Kerala coastal highway
        createDetailedTollRates(plaza10, "46.00", "26.00", "75.00", "120.00", "190.00");
        // Indore-Bhopal - Madhya Pradesh budget-friendly rates
        createDetailedTollRates(plaza11, "30.00", "15.00", "48.00", "75.00", "120.00");
        // Chandigarh-Shimla - Hill station route premium
        createDetailedTollRates(plaza12, "55.00", "32.00", "85.00", "140.00", "225.00");
        // Bhubaneswar-Cuttack - Odisha regional affordable rates
        createDetailedTollRates(plaza13, "28.00", "14.00", "45.00", "70.00", "115.00");
        // Patna-Gaya - Bihar budget rates
        createDetailedTollRates(plaza14, "25.00", "12.00", "40.00", "65.00", "105.00");
        // Guwahati-Shillong - Northeast region rates
        createDetailedTollRates(plaza15, "50.00", "30.00", "80.00", "130.00", "210.00");
        
        tollPlazaRepository.saveAll(Arrays.asList(plaza1, plaza2, plaza3, plaza4, plaza5, plaza6, plaza7, plaza8, plaza9, plaza10, plaza11, plaza12, plaza13, plaza14, plaza15));
        
        System.out.println("Sample toll plaza data initialized with 15 toll plazas across India!");
    }
    
    private void createDetailedTollRates(TollPlaza plaza, String carRate, String motorcycleRate, String busRate, String truckRate, String multiAxleRate) {
        // Create comprehensive toll rates for different vehicle types with affordable pricing
        TollRate carRateObj = new TollRate(plaza, "CAR", new BigDecimal(carRate));
        carRateObj.setDescription("Standard rate for cars, sedans, SUVs and small vehicles");
        
        TollRate motorcycleRateObj = new TollRate(plaza, "MOTORCYCLE", new BigDecimal(motorcycleRate));
        motorcycleRateObj.setDescription("Budget-friendly rate for motorcycles and scooters");
        
        TollRate busRateObj = new TollRate(plaza, "BUS", new BigDecimal(busRate));
        busRateObj.setDescription("Rate for buses, mini-buses and passenger vehicles");
        
        TollRate truckRateObj = new TollRate(plaza, "TRUCK", new BigDecimal(truckRate));
        truckRateObj.setDescription("Rate for trucks, lorries and commercial vehicles");
        
        TollRate multiAxleRateObj = new TollRate(plaza, "AUTO_RICKSHAW", new BigDecimal(multiAxleRate));
        multiAxleRateObj.setDescription("Rate for auto-rickshaws and three-wheelers");
        
        // Additional affordable vehicle categories
        TollRate vanRateObj = new TollRate(plaza, "VAN", new BigDecimal(String.valueOf(Double.parseDouble(carRate) * 1.2)));
        vanRateObj.setDescription("Rate for vans and utility vehicles");
        
        plaza.setTollRates(Arrays.asList(carRateObj, motorcycleRateObj, busRateObj, truckRateObj, multiAxleRateObj, vanRateObj));
    }
    
    // Legacy method for backward compatibility
    private void createTollRates(TollPlaza plaza, BigDecimal carRate, BigDecimal busRate, BigDecimal truckRate, BigDecimal multiAxleRate) {
        TollRate carRateObj = new TollRate(plaza, "CAR", carRate);
        TollRate busRateObj = new TollRate(plaza, "BUS", busRate);
        TollRate truckRateObj = new TollRate(plaza, "TRUCK", truckRate);
        TollRate multiAxleRateObj = new TollRate(plaza, "AUTO_RICKSHAW", multiAxleRate);
        
        plaza.setTollRates(Arrays.asList(carRateObj, busRateObj, truckRateObj, multiAxleRateObj));
    }
}