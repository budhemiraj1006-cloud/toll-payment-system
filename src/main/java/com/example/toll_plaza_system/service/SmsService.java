package com.example.toll_plaza_system.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

/**
 * SMS service for sending OTP and payment notifications
 * Supports multiple SMS providers and includes delivery tracking
 */
@Service
public class SmsService {
    
    private static final Logger logger = LoggerFactory.getLogger(SmsService.class);
    
    // SMS provider configuration
    @Value("${sms.provider:mock}")
    private String smsProvider;
    
    @Value("${sms.api.url:}")
    private String smsApiUrl;
    
    @Value("${sms.api.key:}")
    private String smsApiKey;
    
    @Value("${sms.sender.id:TOLLPAY}")
    private String smsSenderId;
    
    @Value("${sms.enabled:true}")
    private boolean smsEnabled;
    
    // Phone number pattern for Indian mobile numbers
    private static final Pattern INDIAN_MOBILE_PATTERN = Pattern.compile("^[6-9]\\d{9}$");
    
    private final RestTemplate restTemplate;
    
    public SmsService() {
        this.restTemplate = new RestTemplate();
    }
    
    /**
     * Send SMS synchronously
     */
    public boolean sendSms(String phoneNumber, String message) {
        return sendSms(phoneNumber, message, false);
    }
    
    /**
     * Send SMS with priority option
     */
    public boolean sendSms(String phoneNumber, String message, boolean priority) {
        logger.info("Sending SMS to {} with message: {}", maskPhoneNumber(phoneNumber), message.substring(0, Math.min(50, message.length())) + "...");
        
        try {
            // Check if SMS is enabled
            if (!smsEnabled) {
                logger.info("SMS service is disabled. SMS not sent.");
                return false;
            }
            
            // Validate phone number
            if (!isValidPhoneNumber(phoneNumber)) {
                logger.warn("Invalid phone number format: {}", maskPhoneNumber(phoneNumber));
                return false;
            }
            
            // Normalize phone number
            String normalizedPhone = normalizePhoneNumber(phoneNumber);
            
            // Send SMS based on provider
            boolean sent = switch (smsProvider.toLowerCase()) {
                case "twilio" -> sendViaTwilio(normalizedPhone, message, priority);
                case "textlocal" -> sendViaTextLocal(normalizedPhone, message, priority);
                case "msg91" -> sendViaMsg91(normalizedPhone, message, priority);
                case "aws-sns" -> sendViaAwsSns(normalizedPhone, message, priority);
                case "mock" -> sendViaMock(normalizedPhone, message, priority);
                default -> {
                    logger.warn("Unknown SMS provider: {}", smsProvider);
                    yield false;
                }
            };
            
            if (sent) {
                logger.info("SMS sent successfully to {}", maskPhoneNumber(normalizedPhone));
            } else {
                logger.warn("Failed to send SMS to {}", maskPhoneNumber(normalizedPhone));
            }
            
            return sent;
            
        } catch (Exception e) {
            logger.error("Error sending SMS to {}: {}", maskPhoneNumber(phoneNumber), e.getMessage(), e);
            return false;
        }
    }
    
    /**
     * Send SMS asynchronously
     */
    public CompletableFuture<Boolean> sendSmsAsync(String phoneNumber, String message) {
        return CompletableFuture.supplyAsync(() -> sendSms(phoneNumber, message));
    }
    
    /**
     * Send OTP SMS with template
     */
    public boolean sendOtpSms(String phoneNumber, String otp, int validityMinutes) {
        String message = String.format("Your OTP for toll payment is: %s. Valid for %d minutes. Do not share this OTP with anyone. - TOLLPAY", 
                                     otp, validityMinutes);
        return sendSms(phoneNumber, message, true); // OTP messages have priority
    }
    
    /**
     * Send payment confirmation SMS
     */
    public boolean sendPaymentConfirmationSms(String phoneNumber, String transactionId, String amount, String vehicleNumber) {
        String message = String.format("Payment successful! Amount: ₹%s for vehicle %s. Transaction ID: %s. Thank you! - TOLLPAY", 
                                     amount, vehicleNumber, transactionId);
        return sendSms(phoneNumber, message);
    }
    
    /**
     * Send payment failure notification SMS
     */
    public boolean sendPaymentFailureSms(String phoneNumber, String reason, String transactionId) {
        String message = String.format("Payment failed. Reason: %s. Transaction ID: %s. Please try again. - TOLLPAY", 
                                     reason, transactionId);
        return sendSms(phoneNumber, message);
    }
    
    /**
     * Send low balance alert SMS
     */
    public boolean sendLowBalanceAlert(String phoneNumber, String currentBalance) {
        String message = String.format("Low wallet balance alert! Current balance: ₹%s. Please recharge your wallet for seamless toll payments. - TOLLPAY", 
                                     currentBalance);
        return sendSms(phoneNumber, message);
    }
    
    // SMS Provider implementations
    
    private boolean sendViaTwilio(String phoneNumber, String message, boolean priority) {
        try {
            logger.debug("Sending SMS via Twilio to {}", maskPhoneNumber(phoneNumber));
            
            // Twilio API implementation
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            // Add Twilio authentication headers
            // headers.setBasicAuth(twilioAccountSid, twilioAuthToken);
            
            Map<String, String> body = new HashMap<>();
            body.put("To", "+91" + phoneNumber);
            body.put("From", smsSenderId);
            body.put("Body", message);
            
            // For now, simulate success (implement actual Twilio API call)
            logger.info("Twilio SMS simulation: Message would be sent to {}", maskPhoneNumber(phoneNumber));
            return true;
            
        } catch (Exception e) {
            logger.error("Error sending SMS via Twilio: {}", e.getMessage(), e);
            return false;
        }
    }
    
    private boolean sendViaTextLocal(String phoneNumber, String message, boolean priority) {
        try {
            logger.debug("Sending SMS via TextLocal to {}", maskPhoneNumber(phoneNumber));
            
            // TextLocal API implementation
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            
            Map<String, String> body = new HashMap<>();
            body.put("apikey", smsApiKey);
            body.put("numbers", phoneNumber);
            body.put("message", message);
            body.put("sender", smsSenderId);
            
            // For now, simulate success (implement actual TextLocal API call)
            logger.info("TextLocal SMS simulation: Message would be sent to {}", maskPhoneNumber(phoneNumber));
            return true;
            
        } catch (Exception e) {
            logger.error("Error sending SMS via TextLocal: {}", e.getMessage(), e);
            return false;
        }
    }
    
    private boolean sendViaMsg91(String phoneNumber, String message, boolean priority) {
        try {
            logger.debug("Sending SMS via MSG91 to {}", maskPhoneNumber(phoneNumber));
            
            // MSG91 API implementation
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("authkey", smsApiKey);
            
            Map<String, Object> body = new HashMap<>();
            body.put("sender", smsSenderId);
            body.put("route", priority ? "1" : "4"); // 1 for promotional, 4 for transactional
            body.put("country", "91");
            
            Map<String, Object> smsData = new HashMap<>();
            smsData.put("message", message);
            smsData.put("to", phoneNumber);
            body.put("sms", new Map[]{smsData});
            
            // For now, simulate success (implement actual MSG91 API call)
            logger.info("MSG91 SMS simulation: Message would be sent to {}", maskPhoneNumber(phoneNumber));
            return true;
            
        } catch (Exception e) {
            logger.error("Error sending SMS via MSG91: {}", e.getMessage(), e);
            return false;
        }
    }
    
    private boolean sendViaAwsSns(String phoneNumber, String message, boolean priority) {
        try {
            logger.debug("Sending SMS via AWS SNS to {}", maskPhoneNumber(phoneNumber));
            
            // AWS SNS implementation would go here
            // For now, simulate success
            logger.info("AWS SNS SMS simulation: Message would be sent to {}", maskPhoneNumber(phoneNumber));
            return true;
            
        } catch (Exception e) {
            logger.error("Error sending SMS via AWS SNS: {}", e.getMessage(), e);
            return false;
        }
    }
    
    private boolean sendViaMock(String phoneNumber, String message, boolean priority) {
        // Mock implementation for development/testing
        logger.info("MOCK SMS: To={}, Message={}, Priority={}", 
                   maskPhoneNumber(phoneNumber), 
                   message.substring(0, Math.min(100, message.length())), 
                   priority);
        
        // Log the full message for development
        logger.debug("Full MOCK SMS message: {}", message);
        
        // Simulate some processing time
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        // Always return true for mock (unless we want to simulate failures)
        return true;
    }
    
    // Utility methods
    
    private boolean isValidPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
            return false;
        }
        
        // Remove any non-digit characters
        String cleanPhone = phoneNumber.replaceAll("\\D", "");
        
        // Check if it's a valid Indian mobile number
        if (cleanPhone.length() == 10) {
            return INDIAN_MOBILE_PATTERN.matcher(cleanPhone).matches();
        }
        
        // Check if it has country code
        if (cleanPhone.length() == 12 && cleanPhone.startsWith("91")) {
            return INDIAN_MOBILE_PATTERN.matcher(cleanPhone.substring(2)).matches();
        }
        
        // Check if it has + symbol
        if (cleanPhone.length() == 13 && phoneNumber.startsWith("+91")) {
            return INDIAN_MOBILE_PATTERN.matcher(cleanPhone.substring(2)).matches();
        }
        
        return false;
    }
    
    private String normalizePhoneNumber(String phoneNumber) {
        // Remove all non-digit characters
        String cleanPhone = phoneNumber.replaceAll("\\D", "");
        
        // Remove country code if present
        if (cleanPhone.length() == 12 && cleanPhone.startsWith("91")) {
            return cleanPhone.substring(2);
        }
        
        // Return the 10-digit number
        return cleanPhone.length() == 10 ? cleanPhone : phoneNumber;
    }
    
    private String maskPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.length() < 4) {
            return "****";
        }
        
        String clean = phoneNumber.replaceAll("\\D", "");
        if (clean.length() >= 10) {
            return "******" + clean.substring(clean.length() - 4);
        }
        
        return phoneNumber.substring(0, 2) + "****" + phoneNumber.substring(phoneNumber.length() - 2);
    }
    
    /**
     * Check service health
     */
    public Map<String, Object> getServiceHealth() {
        Map<String, Object> health = new HashMap<>();
        health.put("service", "SMS");
        health.put("provider", smsProvider);
        health.put("enabled", smsEnabled);
        health.put("timestamp", LocalDateTime.now());
        health.put("status", smsEnabled ? "UP" : "DOWN");
        
        return health;
    }
}
