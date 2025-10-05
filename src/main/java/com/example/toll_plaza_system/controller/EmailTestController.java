package com.example.toll_plaza_system.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.toll_plaza_system.service.EmailService;

import java.util.HashMap;
import java.util.Map;

/**
 * Test controller for testing email functionality
 * This is for development/testing purposes only
 */
@RestController
public class EmailTestController {
    
    @Autowired
    private EmailService emailService;
    
    /**
     * Test endpoint to send a welcome email
     * Usage: http://localhost:8080/test-email?email=your-email@gmail.com
     */
    @GetMapping("/test-email")
    public ResponseEntity<Map<String, Object>> testEmail(@RequestParam String email) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Send test welcome email
            boolean success = emailService.sendWelcomeEmail(
                email, 
                "Test User", 
                "testuser"
            );
            
            response.put("success", success);
            if (success) {
                response.put("message", "✅ Test welcome email sent successfully to " + email);
                response.put("instructions", "Check your Gmail inbox (and spam folder) for the welcome email!");
            } else {
                response.put("message", "❌ Email sending failed. Check application logs for details.");
                response.put("troubleshooting", "Make sure Gmail App Password is configured correctly in application.properties");
            }
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "❌ Error sending email: " + e.getMessage());
            response.put("error", e.getClass().getSimpleName());
        }
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * Test endpoint to check email configuration
     * Usage: http://localhost:8080/test-email-config
     */
    @GetMapping("/test-email-config")
    public ResponseEntity<Map<String, Object>> testEmailConfig() {
        Map<String, Object> response = new HashMap<>();
        
        try {
            boolean connectionTest = emailService.testEmailConnection();
            
            response.put("success", connectionTest);
            response.put("message", connectionTest ? 
                "✅ Email configuration is working!" : 
                "❌ Email configuration has issues"
            );
            response.put("instructions", connectionTest ? 
                "You can now test with: /test-email?email=your-email@gmail.com" :
                "Please check your Gmail App Password configuration"
            );
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "❌ Email configuration error: " + e.getMessage());
            response.put("error", e.getClass().getSimpleName());
        }
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * Get email setup instructions
     * Usage: http://localhost:8080/email-setup-guide
     */
    @GetMapping("/email-setup-guide")
    public ResponseEntity<Map<String, Object>> getEmailSetupGuide() {
        Map<String, Object> response = new HashMap<>();
        
        response.put("title", "Gmail Email Setup Guide");
        response.put("steps", new String[]{
            "1. Go to https://myaccount.google.com/ and enable 2-Factor Authentication",
            "2. Go to https://myaccount.google.com/apppasswords and generate an App Password",
            "3. Edit src/main/resources/application.properties",
            "4. Replace 'your-app-password-here' with your real Gmail App Password (remove spaces)",
            "5. Restart the application",
            "6. Test with: /test-email?email=your-email@gmail.com"
        });
        response.put("currentConfig", "spring.mail.username=budhemiraj26@gmail.com");
        response.put("needsUpdate", "spring.mail.password=your-app-password-here");
        
        return ResponseEntity.ok(response);
    }
}