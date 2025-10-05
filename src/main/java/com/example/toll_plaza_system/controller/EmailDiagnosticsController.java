package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.service.EmailService;
import com.example.toll_plaza_system.service.PasswordResetService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/admin/diagnostics")
public class EmailDiagnosticsController {
    
    private static final Logger log = LoggerFactory.getLogger(EmailDiagnosticsController.class);
    
    @Autowired(required = false)
    private JavaMailSender mailSender;
    
    @Autowired
    private EmailService emailService;
    
    @Autowired
    private PasswordResetService passwordResetService;
    
    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;
    
    @Value("${spring.mail.host:not-configured}")
    private String mailHost;
    
    @Value("${spring.mail.port:not-configured}")
    private String mailPort;
    
    @Value("${spring.mail.username:not-configured}")
    private String mailUsername;
    
    @Value("${app.mail.from:not-configured}")
    private String fromEmail;

    /**
     * Check email configuration status
     */
    @GetMapping("/email-config")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> checkEmailConfig() {
        Map<String, Object> config = new HashMap<>();
        
        config.put("mailEnabled", mailEnabled);
        config.put("javaMailSenderConfigured", mailSender != null);
        config.put("mailHost", mailHost);
        config.put("mailPort", mailPort);
        config.put("mailUsername", mailUsername);
        config.put("fromEmail", fromEmail);
        
        log.info("Email Configuration Status: {}", config);
        
        return ResponseEntity.ok(config);
    }
    
    /**
     * Send test email
     */
    @PostMapping("/send-test-email")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> sendTestEmail(@RequestParam String to) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            String subject = "Test Email from Toll Plaza System";
            String body = "This is a test email to verify email configuration is working correctly.\n\n" +
                         "If you receive this email, the email service is functioning properly.\n\n" +
                         "Timestamp: " + java.time.LocalDateTime.now() + "\n\n" +
                         "Best regards,\nToll Plaza System";
            
            emailService.sendEmail(to, subject, body);
            
            result.put("success", true);
            result.put("message", "Test email sent successfully to " + to);
            log.info("Test email sent successfully to: {}", to);
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "Failed to send test email: " + e.getMessage());
            result.put("error", e.getClass().getSimpleName());
            log.error("Failed to send test email to: {}", to, e);
        }
        
        return ResponseEntity.ok(result);
    }
    
    /**
     * Test password reset email functionality
     */
    @PostMapping("/test-password-reset")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> testPasswordResetEmail(@RequestParam String email) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            String ipAddress = "127.0.0.1";
            String userAgent = "EmailDiagnosticsController-Test";
            
            PasswordResetService.ForgotPasswordResult resetResult = 
                passwordResetService.processForgotPasswordRequest(email, ipAddress, userAgent);
            
            result.put("success", resetResult.isSuccess());
            result.put("message", resetResult.getMessage());
            result.put("status", resetResult.getStatus().name());
            
            log.info("Password reset test for email {}: {}", email, resetResult.getMessage());
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "Failed to process password reset: " + e.getMessage());
            result.put("error", e.getClass().getSimpleName());
            log.error("Failed to process password reset test for email: {}", email, e);
        }
        
        return ResponseEntity.ok(result);
    }
}