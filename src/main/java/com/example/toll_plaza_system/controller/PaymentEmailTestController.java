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
 * Test controller for testing payment email notifications
 * This is for development/testing purposes only
 */
@RestController
public class PaymentEmailTestController {
    
    @Autowired
    private EmailService emailService;
    
    /**
     * Test endpoint to send a payment success email
     * Usage: http://localhost:8080/test-payment-success-email?email=your-email@gmail.com
     */
    @GetMapping("/test-payment-success-email")
    public ResponseEntity<Map<String, Object>> testPaymentSuccessEmail(@RequestParam String email) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Send test payment success email
            boolean success = emailService.sendPaymentSuccessEmail(
                email,                                      // userEmail
                "Test User",                               // fullName
                "TXN123456789",                           // transactionId
                "September 22, 2025 10:30 AM",           // transactionDate
                145.00,                                   // amount
                "Mumbai-Pune Expressway Toll Plaza",     // tollPlazaName
                "Lonavala, Maharashtra",                 // location
                "Maharashtra",                            // state
                "MH12AB1234"                             // vehicleNumber
            );
            
            response.put("success", success);
            if (success) {
                response.put("message", "✅ Test payment success email sent successfully to " + email);
                response.put("instructions", "Check your Gmail inbox (and spam folder) for the payment success email!");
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
     * Test endpoint to send a payment failure email
     * Usage: http://localhost:8080/test-payment-failure-email?email=your-email@gmail.com
     */
    @GetMapping("/test-payment-failure-email")
    public ResponseEntity<Map<String, Object>> testPaymentFailureEmail(@RequestParam String email) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Send test payment failure email
            boolean success = emailService.sendPaymentFailureEmail(
                email,                                      // userEmail
                "Test User",                               // fullName
                "TXN123456789",                           // transactionId
                "September 22, 2025 10:30 AM",           // transactionDate
                145.00,                                   // amount
                "Mumbai-Pune Expressway Toll Plaza",     // tollPlazaName
                "Lonavala, Maharashtra",                 // location
                "Maharashtra",                            // state
                "MH12AB1234",                            // vehicleNumber
                "Insufficient wallet balance",           // failureReason
                "No refund required - no amount debited" // refundStatus
            );
            
            response.put("success", success);
            if (success) {
                response.put("message", "✅ Test payment failure email sent successfully to " + email);
                response.put("instructions", "Check your Gmail inbox (and spam folder) for the payment failure email!");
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
     * Test endpoint to send a refund notification email
     * Usage: http://localhost:8080/test-refund-email?email=your-email@gmail.com
     */
    @GetMapping("/test-refund-email")
    public ResponseEntity<Map<String, Object>> testRefundEmail(@RequestParam String email) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Send test refund notification email
            boolean success = emailService.sendRefundNotificationEmail(
                email,                                      // userEmail
                "Test User",                               // fullName
                "REF987654321",                           // refundId
                "September 22, 2025 11:15 AM",           // refundDate
                145.00,                                   // refundAmount
                "Original Payment Method",                // refundMethod
                "Transaction failure refund",            // refundReason
                "TXN123456789",                          // originalTransactionId
                "September 22, 2025 10:30 AM",          // originalTransactionDate
                145.00,                                   // originalAmount
                "Mumbai-Pune Expressway Toll Plaza",     // tollPlazaName
                "September 27, 2025"                     // expectedCreditDate
            );
            
            response.put("success", success);
            if (success) {
                response.put("message", "✅ Test refund notification email sent successfully to " + email);
                response.put("instructions", "Check your Gmail inbox (and spam folder) for the refund notification email!");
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
     * Test all payment email types at once
     * Usage: http://localhost:8080/test-all-payment-emails?email=your-email@gmail.com
     */
    @GetMapping("/test-all-payment-emails")
    public ResponseEntity<Map<String, Object>> testAllPaymentEmails(@RequestParam String email) {
        Map<String, Object> response = new HashMap<>();
        Map<String, Object> results = new HashMap<>();
        
        try {
            // Test payment success email
            boolean successEmail = emailService.sendPaymentSuccessEmail(
                email, "Test User", "TXN123456789", "September 22, 2025 10:30 AM", 145.00,
                "Mumbai-Pune Expressway Toll Plaza", "Lonavala, Maharashtra", "Maharashtra", "MH12AB1234"
            );
            results.put("paymentSuccess", successEmail);
            
            // Wait a moment to avoid rapid email sending
            Thread.sleep(1000);
            
            // Test payment failure email
            boolean failureEmail = emailService.sendPaymentFailureEmail(
                email, "Test User", "TXN987654321", "September 22, 2025 10:45 AM", 175.00,
                "Delhi-Gurgaon Toll Plaza", "Gurgaon, Haryana", "Haryana", "DL01CD5678",
                "Payment gateway timeout", "Refund will be processed within 3-5 business days"
            );
            results.put("paymentFailure", failureEmail);
            
            // Wait a moment to avoid rapid email sending
            Thread.sleep(1000);
            
            // Test refund notification email
            boolean refundEmail = emailService.sendRefundNotificationEmail(
                email, "Test User", "REF555666777", "September 22, 2025 11:30 AM", 175.00,
                "Original Payment Method", "Failed transaction refund", "TXN987654321",
                "September 22, 2025 10:45 AM", 175.00, "Delhi-Gurgaon Toll Plaza", "September 27, 2025"
            );
            results.put("refundNotification", refundEmail);
            
            boolean allSuccess = successEmail && failureEmail && refundEmail;
            
            response.put("success", allSuccess);
            response.put("results", results);
            if (allSuccess) {
                response.put("message", "✅ All three test payment emails sent successfully to " + email);
                response.put("instructions", "Check your Gmail inbox (and spam folder) for all three payment email types!");
            } else {
                response.put("message", "⚠️ Some emails failed to send. Check individual results and application logs.");
            }
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "❌ Error sending emails: " + e.getMessage());
            response.put("error", e.getClass().getSimpleName());
            response.put("results", results);
        }
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * Get payment email testing guide
     * Usage: http://localhost:8080/payment-email-test-guide
     */
    @GetMapping("/payment-email-test-guide")
    public ResponseEntity<Map<String, Object>> getPaymentEmailTestGuide() {
        Map<String, Object> response = new HashMap<>();
        
        response.put("title", "Payment Email Notification Test Guide");
        response.put("description", "Use these endpoints to test your payment email notifications");
        
        response.put("endpoints", new String[]{
            "1. Test Payment Success: /test-payment-success-email?email=your-email@gmail.com",
            "2. Test Payment Failure: /test-payment-failure-email?email=your-email@gmail.com", 
            "3. Test Refund Notification: /test-refund-email?email=your-email@gmail.com",
            "4. Test All Email Types: /test-all-payment-emails?email=your-email@gmail.com"
        });
        
        response.put("emailFeatures", new String[]{
            "✅ Payment Success Notifications - Sent when toll payment is successful",
            "✅ Payment Failure Notifications - Sent when toll payment fails",  
            "✅ Refund Notifications - Sent when refund is processed",
            "✅ Professional HTML email templates with toll plaza details",
            "✅ Mobile-responsive design",
            "✅ Complete transaction information including location and vehicle details",
            "✅ Direct customer support contact information"
        });
        
        response.put("testEmail", "Replace 'your-email@gmail.com' with your actual email address");
        response.put("emailSource", "All emails are sent from: digitaltollpaymentsystem@gmail.com");
        response.put("note", "Make sure to check spam folder if emails don't appear in inbox");
        
        return ResponseEntity.ok(response);
    }
}