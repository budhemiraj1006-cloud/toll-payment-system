package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.entity.*;
import com.example.toll_plaza_system.repository.*;
import com.example.toll_plaza_system.dto.PaymentRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Comprehensive payment validation service that performs all necessary checks
 * before payment processing to ensure payment integrity and prevent fraud
 */
@Service
@Transactional(readOnly = true)
public class PaymentValidationService {
    
    private static final Logger logger = LoggerFactory.getLogger(PaymentValidationService.class);
    
    // Business rules constants
    private static final BigDecimal MIN_PAYMENT_AMOUNT = new BigDecimal("1.00");
    private static final BigDecimal MAX_PAYMENT_AMOUNT = new BigDecimal("10000.00");
    private static final BigDecimal DAILY_PAYMENT_LIMIT = new BigDecimal("50000.00");
    private static final BigDecimal MONTHLY_PAYMENT_LIMIT = new BigDecimal("200000.00");
    private static final int MAX_FAILED_ATTEMPTS_PER_DAY = 5;
    private static final Pattern VEHICLE_NUMBER_PATTERN = Pattern.compile("^[A-Z]{2}[0-9]{2}[A-Z]{2}[0-9]{4}$");
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private VehicleRepository vehicleRepository;
    
    @Autowired
    private TollPlazaRepository tollPlazaRepository;
    
    @Autowired
    private TollRateRepository tollRateRepository;
    
    @Autowired
    private TransactionRepository transactionRepository;
    
    @Autowired
    private WalletService walletService;
    
    /**
     * Comprehensive payment validation
     */
    public PaymentValidationResult validatePayment(PaymentRequest request, User user) {
        logger.info("Starting comprehensive payment validation for user: {}", user.getUsername());
        
        PaymentValidationResult result = new PaymentValidationResult();
        
        try {
            // 1. Basic request validation
            validateBasicRequest(request, result);
            if (!result.isValid()) return result;
            
            // 2. User validation
            validateUser(user, result);
            if (!result.isValid()) return result;
            
            // 3. Vehicle validation
            Vehicle vehicle = validateVehicle(request.getVehicleId(), user, result);
            if (!result.isValid()) return result;
            
            // 4. Toll plaza validation
            TollPlaza tollPlaza = validateTollPlaza(request.getTollPlazaId(), result);
            if (!result.isValid()) return result;
            
            // 5. Amount calculation and validation
            BigDecimal calculatedAmount = calculateAndValidateAmount(tollPlaza, vehicle, request, result);
            if (!result.isValid()) return result;
            
            // 6. Payment method validation
            validatePaymentMethod(request.getPaymentMethod(), calculatedAmount, result);
            if (!result.isValid()) return result;
            
            // 7. Balance and limits validation
            validateBalanceAndLimits(user, calculatedAmount, request.getPaymentMethod(), result);
            if (!result.isValid()) return result;
            
            // 8. Transaction limits and fraud detection
            validateTransactionLimits(user, calculatedAmount, result);
            if (!result.isValid()) return result;
            
            // 9. Business rules validation
            validateBusinessRules(user, vehicle, tollPlaza, request, result);
            if (!result.isValid()) return result;
            
            // Set validated entities in result
            result.setUser(user);
            result.setVehicle(vehicle);
            result.setTollPlaza(tollPlaza);
            result.setValidatedAmount(calculatedAmount);
            
            logger.info("Payment validation completed successfully for user: {} amount: {}", 
                       user.getUsername(), calculatedAmount);
            
        } catch (Exception e) {
            logger.error("Payment validation failed with exception", e);
            result.addError("SYSTEM_ERROR", "Payment validation failed due to system error");
        }
        
        return result;
    }
    
    /**
     * Validate basic request parameters
     */
    private void validateBasicRequest(PaymentRequest request, PaymentValidationResult result) {
        if (request == null) {
            result.addError("INVALID_REQUEST", "Payment request cannot be null");
            return;
        }
        
        if (request.getTollPlazaId() == null) {
            result.addError("MISSING_TOLL_PLAZA", "Toll plaza ID is required");
        }
        
        if (request.getVehicleId() == null) {
            result.addError("MISSING_VEHICLE", "Vehicle ID is required");
        }
        
        if (request.getPaymentMethod() == null || request.getPaymentMethod().trim().isEmpty()) {
            result.addError("MISSING_PAYMENT_METHOD", "Payment method is required");
        }
        
        // Validate vehicle number format if provided
        if (request.getVehicleNumber() != null && !request.getVehicleNumber().trim().isEmpty()) {
            if (!VEHICLE_NUMBER_PATTERN.matcher(request.getVehicleNumber().trim()).matches()) {
                result.addError("INVALID_VEHICLE_NUMBER", "Vehicle number format is invalid");
            }
        }
    }
    
    /**
     * Validate user account status and eligibility
     */
    private void validateUser(User user, PaymentValidationResult result) {
        if (user == null) {
            result.addError("USER_NOT_FOUND", "User not found");
            return;
        }
        
        if (!user.isEnabled()) {
            result.addError("USER_DISABLED", "User account is disabled");
            return;
        }
        
        // Check if user has too many failed payment attempts today
        long failedAttempts = getFailedPaymentAttemptsToday(user);
        if (failedAttempts >= MAX_FAILED_ATTEMPTS_PER_DAY) {
            result.addError("TOO_MANY_FAILURES", "Too many failed payment attempts today. Please try tomorrow.");
            return;
        }
        
        // Check for blocked status (could be implemented based on business needs)
        if (isUserBlocked(user)) {
            result.addError("USER_BLOCKED", "User account is temporarily blocked");
        }
    }
    
    /**
     * Validate vehicle and ownership
     */
    private Vehicle validateVehicle(Long vehicleId, User user, PaymentValidationResult result) {
        Optional<Vehicle> vehicleOpt = vehicleRepository.findById(vehicleId);
        if (vehicleOpt.isEmpty()) {
            result.addError("VEHICLE_NOT_FOUND", "Vehicle not found");
            return null;
        }
        
        Vehicle vehicle = vehicleOpt.get();
        
        // Check ownership
        if (!vehicle.getUser().getId().equals(user.getId())) {
            result.addError("VEHICLE_OWNERSHIP", "Vehicle does not belong to the user");
            return null;
        }
        
        // Check vehicle verification status
        if (vehicle.getVerificationStatus() != VerificationStatus.VERIFIED) {
            result.addError("VEHICLE_NOT_VERIFIED", "Vehicle is not verified");
            return null;
        }
        
        // Check if vehicle documents are not expired
        if (isVehicleDocumentExpired(vehicle)) {
            result.addError("VEHICLE_DOCUMENTS_EXPIRED", "Vehicle documents are expired");
            return null;
        }
        
        return vehicle;
    }
    
    /**
     * Validate toll plaza status and availability
     */
    private TollPlaza validateTollPlaza(Long tollPlazaId, PaymentValidationResult result) {
        Optional<TollPlaza> tollPlazaOpt = tollPlazaRepository.findById(tollPlazaId);
        if (tollPlazaOpt.isEmpty()) {
            result.addError("TOLL_PLAZA_NOT_FOUND", "Toll plaza not found");
            return null;
        }
        
        TollPlaza tollPlaza = tollPlazaOpt.get();
        
        if (!tollPlaza.getIsActive()) {
            result.addError("TOLL_PLAZA_INACTIVE", "Toll plaza is currently inactive");
            return null;
        }
        
        return tollPlaza;
    }
    
    /**
     * Calculate and validate payment amount
     */
    private BigDecimal calculateAndValidateAmount(TollPlaza tollPlaza, Vehicle vehicle, 
                                                PaymentRequest request, PaymentValidationResult result) {
        
        // Calculate toll amount based on vehicle type
        BigDecimal calculatedAmount = calculateTollAmount(tollPlaza, vehicle);
        
        // Validate against min/max limits
        if (calculatedAmount.compareTo(MIN_PAYMENT_AMOUNT) < 0) {
            result.addError("AMOUNT_TOO_LOW", "Payment amount is below minimum allowed");
            return null;
        }
        
        if (calculatedAmount.compareTo(MAX_PAYMENT_AMOUNT) > 0) {
            result.addError("AMOUNT_TOO_HIGH", "Payment amount exceeds maximum allowed");
            return null;
        }
        
        // If expected amount is provided, validate it matches calculated amount
        if (request.getExpectedAmount() != null) {
            if (calculatedAmount.compareTo(request.getExpectedAmount()) != 0) {
                result.addError("AMOUNT_MISMATCH", 
                    String.format("Expected amount %.2f does not match calculated amount %.2f", 
                        request.getExpectedAmount(), calculatedAmount));
                return null;
            }
        }
        
        return calculatedAmount;
    }
    
    /**
     * Validate payment method
     */
    private void validatePaymentMethod(String paymentMethod, BigDecimal amount, PaymentValidationResult result) {
        if (!isPaymentMethodSupported(paymentMethod)) {
            result.addError("UNSUPPORTED_PAYMENT_METHOD", "Payment method is not supported");
            return;
        }
        
        // Validate payment method specific rules
        switch (paymentMethod.toUpperCase()) {
            case "CASH":
                // Cash payments might have different limits
                if (amount.compareTo(new BigDecimal("5000.00")) > 0) {
                    result.addError("CASH_LIMIT_EXCEEDED", "Cash payment limit exceeded");
                }
                break;
            case "WALLET":
                // Wallet specific validations will be done in balance check
                break;
            case "UPI":
            case "CARD":
            case "NETBANKING":
                // Electronic payment validations
                if (amount.compareTo(new BigDecimal("0.01")) < 0) {
                    result.addError("ELECTRONIC_PAYMENT_MIN", "Electronic payment minimum amount not met");
                }
                break;
        }
    }
    
    /**
     * Validate balance and payment limits
     */
    private void validateBalanceAndLimits(User user, BigDecimal amount, String paymentMethod, 
                                        PaymentValidationResult result) {
        
        if ("WALLET".equalsIgnoreCase(paymentMethod)) {
            // Check wallet balance
            BigDecimal walletBalance = walletService.getWalletBalance(user.getId());
            if (walletBalance.compareTo(amount) < 0) {
                result.addError("INSUFFICIENT_BALANCE", 
                    String.format("Insufficient wallet balance. Required: %.2f, Available: %.2f", 
                        amount, walletBalance));
                return;
            }
        }
        
        // Check daily payment limit
        BigDecimal dailySpent = getDailyPaymentAmount(user);
        if (dailySpent.add(amount).compareTo(DAILY_PAYMENT_LIMIT) > 0) {
            result.addError("DAILY_LIMIT_EXCEEDED", 
                String.format("Daily payment limit exceeded. Limit: %.2f, Already spent: %.2f", 
                    DAILY_PAYMENT_LIMIT, dailySpent));
            return;
        }
        
        // Check monthly payment limit
        BigDecimal monthlySpent = getMonthlyPaymentAmount(user);
        if (monthlySpent.add(amount).compareTo(MONTHLY_PAYMENT_LIMIT) > 0) {
            result.addError("MONTHLY_LIMIT_EXCEEDED", 
                String.format("Monthly payment limit exceeded. Limit: %.2f, Already spent: %.2f", 
                    MONTHLY_PAYMENT_LIMIT, monthlySpent));
        }
    }
    
    /**
     * Validate transaction limits and perform fraud detection
     */
    private void validateTransactionLimits(User user, BigDecimal amount, PaymentValidationResult result) {
        
        // Check for suspicious activity patterns
        if (isSuspiciousActivity(user, amount)) {
            result.addError("SUSPICIOUS_ACTIVITY", "Transaction flagged for suspicious activity");
            return;
        }
        
        // Check rapid transaction attempts
        if (hasRapidTransactionAttempts(user)) {
            result.addError("RAPID_TRANSACTIONS", "Too many transaction attempts in short time");
            return;
        }
        
        // Check for duplicate transactions
        if (hasDuplicateTransaction(user, amount)) {
            result.addError("DUPLICATE_TRANSACTION", "Similar transaction already in progress");
        }
    }
    
    /**
     * Validate business rules
     */
    private void validateBusinessRules(User user, Vehicle vehicle, TollPlaza tollPlaza, 
                                     PaymentRequest request, PaymentValidationResult result) {
        
        // Check if vehicle is allowed at this toll plaza (if business rule exists)
        if (!isVehicleAllowedAtTollPlaza(vehicle, tollPlaza)) {
            result.addError("VEHICLE_NOT_ALLOWED", "Vehicle type not allowed at this toll plaza");
            return;
        }
        
        // Check operating hours
        if (!isTollPlazaOperational(tollPlaza)) {
            result.addError("TOLL_PLAZA_CLOSED", "Toll plaza is currently closed");
            return;
        }
        
        // Apply discount validation if discount code provided
        if (request.hasDiscountCode()) {
            validateDiscountCode(request.getDiscountCode(), user, result);
        }
        
        // Priority processing validation
        if (request.isPriorityProcessing() && !canUsePriorityProcessing(user)) {
            result.addError("PRIORITY_NOT_ALLOWED", "Priority processing not available for this user");
        }
    }
    
    // Helper methods
    
    private BigDecimal calculateTollAmount(TollPlaza tollPlaza, Vehicle vehicle) {
        // Try to get specific rate for vehicle type
        Optional<TollRate> specificRate = tollRateRepository.findByTollPlazaAndVehicleTypeAndIsActive(
            tollPlaza, vehicle.getVehicleType().name(), true);
        
        if (specificRate.isPresent()) {
            return specificRate.get().getRate();
        }
        
        // Fall back to plaza default rate
        return tollPlaza.getRate() != null ? tollPlaza.getRate() : new BigDecimal("50.00");
    }
    
    private boolean isPaymentMethodSupported(String paymentMethod) {
        return List.of("CASH", "CARD", "UPI", "WALLET", "FASTAG", "NETBANKING")
                   .contains(paymentMethod.toUpperCase());
    }
    
    private long getFailedPaymentAttemptsToday(User user) {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay = LocalDate.now().plusDays(1).atStartOfDay();
        List<Transaction> failedTransactions = transactionRepository.findByUserAndTransactionTimeBetween(
            user, startOfDay, endOfDay);
        return failedTransactions.stream()
            .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.FAILED)
            .count();
    }
    
    private boolean isUserBlocked(User user) {
        // This could be implemented based on business logic
        // For now, return false
        return false;
    }
    
    private boolean isVehicleDocumentExpired(Vehicle vehicle) {
        LocalDateTime now = LocalDateTime.now();
        
        // Check PUC expiry
        if (vehicle.getPucExpiryDate() != null && vehicle.getPucExpiryDate().isBefore(now)) {
            return true;
        }
        
        // Check insurance expiry
        if (vehicle.getInsuranceExpiryDate() != null && vehicle.getInsuranceExpiryDate().isBefore(now)) {
            return true;
        }
        
        return false;
    }
    
    private BigDecimal getDailyPaymentAmount(User user) {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay = LocalDate.now().plusDays(1).atStartOfDay();
        List<Transaction> todayTransactions = transactionRepository.findByUserAndTransactionTimeBetween(
            user, startOfDay, endOfDay);
        
        return todayTransactions.stream()
                               .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED)
                               .map(Transaction::getAmount)
                               .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    
    private BigDecimal getMonthlyPaymentAmount(User user) {
        LocalDateTime startOfMonth = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        LocalDateTime endOfMonth = LocalDate.now().plusMonths(1).withDayOfMonth(1).atStartOfDay();
        List<Transaction> monthTransactions = transactionRepository.findByUserAndTransactionTimeBetween(
            user, startOfMonth, endOfMonth);
        
        return monthTransactions.stream()
                               .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED)
                               .map(Transaction::getAmount)
                               .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    
    private boolean isSuspiciousActivity(User user, BigDecimal amount) {
        // Implement fraud detection logic
        // For now, flag very large amounts as suspicious
        return amount.compareTo(new BigDecimal("5000.00")) > 0 && 
               getDailyPaymentAmount(user).compareTo(BigDecimal.ZERO) == 0;
    }
    
    private boolean hasRapidTransactionAttempts(User user) {
        LocalDateTime fiveMinutesAgo = LocalDateTime.now().minusMinutes(5);
        LocalDateTime now = LocalDateTime.now();
        List<Transaction> recentTransactions = transactionRepository.findByUserAndTransactionTimeBetween(
            user, fiveMinutesAgo, now);
        return recentTransactions.size() > 3;
    }
    
    private boolean hasDuplicateTransaction(User user, BigDecimal amount) {
        LocalDateTime oneMinuteAgo = LocalDateTime.now().minusMinutes(1);
        LocalDateTime now = LocalDateTime.now();
        List<Transaction> recentTransactions = transactionRepository.findByUserAndTransactionTimeBetween(
            user, oneMinuteAgo, now);
        return recentTransactions.stream()
            .anyMatch(t -> t.getAmount().equals(amount) && t.getPaymentStatus() == Transaction.PaymentStatus.PENDING);
    }
    
    private boolean isVehicleAllowedAtTollPlaza(Vehicle vehicle, TollPlaza tollPlaza) {
        // Implement vehicle type restrictions if any
        // For now, allow all verified vehicles
        return true;
    }
    
    private boolean isTollPlazaOperational(TollPlaza tollPlaza) {
        // Check if toll plaza is operational (24/7 for now)
        // This could be enhanced with operating hours
        return tollPlaza.getIsActive();
    }
    
    private void validateDiscountCode(String discountCode, User user, PaymentValidationResult result) {
        // Implement discount code validation
        // For now, just check if it's not empty
        if (discountCode.trim().isEmpty()) {
            result.addError("INVALID_DISCOUNT_CODE", "Invalid discount code");
        }
    }
    
    private boolean canUsePriorityProcessing(User user) {
        // Check if user can use priority processing
        // For now, allow all users
        return true;
    }
    
    /**
     * Payment validation result class
     */
    public static class PaymentValidationResult {
        private boolean valid = true;
        private StringBuilder errors = new StringBuilder();
        private StringBuilder warnings = new StringBuilder();
        private User user;
        private Vehicle vehicle;
        private TollPlaza tollPlaza;
        private BigDecimal validatedAmount;
        
        public void addError(String code, String message) {
            this.valid = false;
            if (errors.length() > 0) {
                errors.append("; ");
            }
            errors.append(code).append(": ").append(message);
        }
        
        public void addWarning(String code, String message) {
            if (warnings.length() > 0) {
                warnings.append("; ");
            }
            warnings.append(code).append(": ").append(message);
        }
        
        // Getters and setters
        public boolean isValid() { return valid; }
        public String getErrors() { return errors.toString(); }
        public String getWarnings() { return warnings.toString(); }
        public boolean hasWarnings() { return warnings.length() > 0; }
        
        public User getUser() { return user; }
        public void setUser(User user) { this.user = user; }
        
        public Vehicle getVehicle() { return vehicle; }
        public void setVehicle(Vehicle vehicle) { this.vehicle = vehicle; }
        
        public TollPlaza getTollPlaza() { return tollPlaza; }
        public void setTollPlaza(TollPlaza tollPlaza) { this.tollPlaza = tollPlaza; }
        
        public BigDecimal getValidatedAmount() { return validatedAmount; }
        public void setValidatedAmount(BigDecimal validatedAmount) { this.validatedAmount = validatedAmount; }
    }
}
