package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.entity.Vehicle;
import com.example.toll_plaza_system.entity.VerificationStatus;
import com.example.toll_plaza_system.entity.VehicleType;
import com.example.toll_plaza_system.entity.FuelType;
import com.example.toll_plaza_system.repository.VehicleRepository;
import com.example.toll_plaza_system.dto.VehicleVerificationDto;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

/**
 * Service for verifying vehicles through government databases
 * Mock implementation for demonstration - would integrate with actual government APIs
 */
@Service
@Transactional
public class VehicleVerificationService {

    @Autowired
    private VehicleRepository vehicleRepository;

    // Mock patterns for Indian vehicle registration numbers
    private static final Pattern INDIAN_LICENSE_PLATE = Pattern.compile("^[A-Z]{2}[0-9]{2}[A-Z]{1,2}[0-9]{4}$");
    private static final Pattern FASTAG_NUMBER = Pattern.compile("^[A-Z0-9]{10,16}$");

    /**
     * Initiate vehicle verification process
     */
    public VehicleVerificationDto initiateVerification(Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
            .orElseThrow(() -> new RuntimeException("Vehicle not found"));

        // Update status to IN_PROGRESS
        vehicle.setVerificationStatus(VerificationStatus.IN_PROGRESS);
        vehicle.setGovtVerificationRef(generateVerificationReference());
        vehicleRepository.save(vehicle);

        // Start async verification process
        CompletableFuture.runAsync(() -> performVerification(vehicleId));

        return VehicleVerificationDto.builder()
            .vehicleId(vehicleId)
            .status(VerificationStatus.IN_PROGRESS)
            .message("Verification initiated successfully")
            .verificationRef(vehicle.getGovtVerificationRef())
            .estimatedCompletionTime(LocalDateTime.now().plusMinutes(5))
            .build();
    }

    /**
     * Perform mock verification with government databases
     */
    private void performVerification(Long vehicleId) {
        try {
            // Simulate processing time
            Thread.sleep(3000 + new Random().nextInt(5000));

            Vehicle vehicle = vehicleRepository.findById(vehicleId).orElse(null);
            if (vehicle == null) return;

            // Mock verification logic
            VehicleVerificationResult result = mockGovernmentDatabaseCheck(vehicle);

            // Update vehicle with verification results
            updateVehicleFromVerification(vehicle, result);
            vehicleRepository.save(vehicle);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            // Handle verification failure
            Vehicle vehicle = vehicleRepository.findById(vehicleId).orElse(null);
            if (vehicle != null) {
                vehicle.setVerificationStatus(VerificationStatus.FAILED);
                vehicleRepository.save(vehicle);
            }
        }
    }

    /**
     * Mock government database verification
     */
    private VehicleVerificationResult mockGovernmentDatabaseCheck(Vehicle vehicle) {
        VehicleVerificationResult result = new VehicleVerificationResult();
        
        // Validate license plate format
        if (!INDIAN_LICENSE_PLATE.matcher(vehicle.getLicensePlate().toUpperCase()).matches()) {
            result.setValid(false);
            result.setReason("Invalid license plate format");
            return result;
        }

        // Mock random success/failure (90% success rate)
        Random random = new Random();
        if (random.nextInt(100) < 90) {
            result.setValid(true);
            result.setOwnerName("Mock Owner Name");
            result.setRegistrationDate(LocalDateTime.now().minusYears(random.nextInt(10) + 1));
            result.setRegistrationState(extractStateFromLicensePlate(vehicle.getLicensePlate()));
            result.setRegistrationRto(extractRTOFromLicensePlate(vehicle.getLicensePlate()));
            result.setEngineNumber("ENG" + random.nextInt(999999));
            result.setChassisNumber("CHS" + random.nextInt(999999));
            result.setFuelType(getRandomFuelType());
            result.setInsuranceCompany("Mock Insurance Company");
            result.setInsuranceExpiryDate(LocalDateTime.now().plusYears(1));
            result.setPucExpiryDate(LocalDateTime.now().plusMonths(6));
        } else {
            result.setValid(false);
            result.setReason("Vehicle not found in government database");
        }

        return result;
    }

    /**
     * Update vehicle with verification results
     */
    private void updateVehicleFromVerification(Vehicle vehicle, VehicleVerificationResult result) {
        if (result.isValid()) {
            vehicle.setVerificationStatus(VerificationStatus.VERIFIED);
            vehicle.setOwnerName(result.getOwnerName());
            vehicle.setRegistrationDate(result.getRegistrationDate());
            vehicle.setRegistrationState(result.getRegistrationState());
            vehicle.setRegistrationRto(result.getRegistrationRto());
            vehicle.setEngineNumber(result.getEngineNumber());
            vehicle.setChassisNumber(result.getChassisNumber());
            vehicle.setFuelType(result.getFuelType());
            vehicle.setInsuranceCompany(result.getInsuranceCompany());
            vehicle.setInsuranceExpiryDate(result.getInsuranceExpiryDate());
            vehicle.setPucExpiryDate(result.getPucExpiryDate());
        } else {
            vehicle.setVerificationStatus(VerificationStatus.FAILED);
        }
        vehicle.setUpdatedAt(LocalDateTime.now());
    }

    /**
     * Check verification status
     */
    public VehicleVerificationDto checkVerificationStatus(Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
            .orElseThrow(() -> new RuntimeException("Vehicle not found"));

        return VehicleVerificationDto.builder()
            .vehicleId(vehicleId)
            .status(vehicle.getVerificationStatus())
            .verificationRef(vehicle.getGovtVerificationRef())
            .message(getStatusMessage(vehicle.getVerificationStatus()))
            .lastUpdated(vehicle.getUpdatedAt())
            .build();
    }

    /**
     * Verify FASTag number
     */
    public VehicleVerificationDto verifyFASTag(Long vehicleId, String tagNumber) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
            .orElseThrow(() -> new RuntimeException("Vehicle not found"));

        // Validate FASTag format
        if (!FASTAG_NUMBER.matcher(tagNumber.toUpperCase()).matches()) {
            return VehicleVerificationDto.builder()
                .vehicleId(vehicleId)
                .status(VerificationStatus.FAILED)
                .message("Invalid FASTag number format")
                .build();
        }

        // Mock FASTag verification (95% success rate)
        Random random = new Random();
        if (random.nextInt(100) < 95) {
            vehicle.setTagNumber(tagNumber.toUpperCase());
            vehicleRepository.save(vehicle);

            return VehicleVerificationDto.builder()
                .vehicleId(vehicleId)
                .status(VerificationStatus.VERIFIED)
                .message("FASTag verified and linked successfully")
                .build();
        } else {
            return VehicleVerificationDto.builder()
                .vehicleId(vehicleId)
                .status(VerificationStatus.FAILED)
                .message("FASTag not found or already linked to another vehicle")
                .build();
        }
    }

    /**
     * Bulk verify vehicles for a user
     */
    public void bulkVerifyUserVehicles(Long userId) {
        vehicleRepository.findByUserId(userId).forEach(vehicle -> {
            if (vehicle.getVerificationStatus() == VerificationStatus.PENDING) {
                CompletableFuture.runAsync(() -> performVerification(vehicle.getId()));
            }
        });
    }

    /**
     * Check if vehicle documents are about to expire
     */
    public boolean checkDocumentExpiry(Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId).orElse(null);
        if (vehicle == null) return false;

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime thirtyDaysFromNow = now.plusDays(30);

        return (vehicle.getInsuranceExpiryDate() != null && 
                vehicle.getInsuranceExpiryDate().isBefore(thirtyDaysFromNow)) ||
               (vehicle.getPucExpiryDate() != null && 
                vehicle.getPucExpiryDate().isBefore(thirtyDaysFromNow));
    }

    /**
     * Generate verification reference number
     */
    private String generateVerificationReference() {
        return "VRF_" + System.currentTimeMillis() + "_" + 
               String.format("%04d", new Random().nextInt(9999));
    }

    /**
     * Extract state code from license plate
     */
    private String extractStateFromLicensePlate(String licensePlate) {
        return switch (licensePlate.substring(0, 2).toUpperCase()) {
            case "MH" -> "Maharashtra";
            case "DL" -> "Delhi";
            case "KA" -> "Karnataka";
            case "TN" -> "Tamil Nadu";
            case "AP" -> "Andhra Pradesh";
            case "TS" -> "Telangana";
            case "GJ" -> "Gujarat";
            case "RJ" -> "Rajasthan";
            case "UP" -> "Uttar Pradesh";
            case "WB" -> "West Bengal";
            default -> "Unknown State";
        };
    }

    /**
     * Extract RTO code from license plate
     */
    private String extractRTOFromLicensePlate(String licensePlate) {
        return licensePlate.substring(0, 4).toUpperCase();
    }

    /**
     * Get random fuel type for mock data
     */
    private FuelType getRandomFuelType() {
        FuelType[] types = FuelType.values();
        return types[new Random().nextInt(types.length)];
    }

    /**
     * Get status message
     */
    private String getStatusMessage(VerificationStatus status) {
        return switch (status) {
            case PENDING -> "Verification is pending initiation";
            case IN_PROGRESS -> "Verification is in progress";
            case VERIFIED -> "Vehicle is successfully verified";
            case FAILED -> "Verification failed - please check vehicle details";
            case EXPIRED -> "Verification has expired - please re-verify";
            case REJECTED -> "Vehicle registration rejected by authorities";
            case BLOCKED -> "Vehicle is blocked/blacklisted";
        };
    }

    /**
     * Inner class for verification results
     */
    private static class VehicleVerificationResult {
        private boolean valid;
        private String reason;
        private String ownerName;
        private LocalDateTime registrationDate;
        private String registrationState;
        private String registrationRto;
        private String engineNumber;
        private String chassisNumber;
        private FuelType fuelType;
        private String insuranceCompany;
        private LocalDateTime insuranceExpiryDate;
        private LocalDateTime pucExpiryDate;

        // Getters and setters
        public boolean isValid() { return valid; }
        public void setValid(boolean valid) { this.valid = valid; }
        
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        
        public String getOwnerName() { return ownerName; }
        public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
        
        public LocalDateTime getRegistrationDate() { return registrationDate; }
        public void setRegistrationDate(LocalDateTime registrationDate) { this.registrationDate = registrationDate; }
        
        public String getRegistrationState() { return registrationState; }
        public void setRegistrationState(String registrationState) { this.registrationState = registrationState; }
        
        public String getRegistrationRto() { return registrationRto; }
        public void setRegistrationRto(String registrationRto) { this.registrationRto = registrationRto; }
        
        public String getEngineNumber() { return engineNumber; }
        public void setEngineNumber(String engineNumber) { this.engineNumber = engineNumber; }
        
        public String getChassisNumber() { return chassisNumber; }
        public void setChassisNumber(String chassisNumber) { this.chassisNumber = chassisNumber; }
        
        public FuelType getFuelType() { return fuelType; }
        public void setFuelType(FuelType fuelType) { this.fuelType = fuelType; }
        
        public String getInsuranceCompany() { return insuranceCompany; }
        public void setInsuranceCompany(String insuranceCompany) { this.insuranceCompany = insuranceCompany; }
        
        public LocalDateTime getInsuranceExpiryDate() { return insuranceExpiryDate; }
        public void setInsuranceExpiryDate(LocalDateTime insuranceExpiryDate) { this.insuranceExpiryDate = insuranceExpiryDate; }
        
        public LocalDateTime getPucExpiryDate() { return pucExpiryDate; }
        public void setPucExpiryDate(LocalDateTime pucExpiryDate) { this.pucExpiryDate = pucExpiryDate; }
    }
}
