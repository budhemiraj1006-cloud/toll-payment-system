// src/main/java/com/example/toll_plaza_system/service/EmailService.java
package com.example.toll_plaza_system.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {
    
    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);
    
    @Autowired(required = false)
    private JavaMailSender mailSender;
    
    public void sendEmail(String to, String subject, String body) {
        try {
            if (mailSender == null) {
                logger.warn("JavaMailSender is not configured. Skipping email to: {}", to);
                return;
            }
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            message.setFrom("noreply@tollplaza.com");
            
            mailSender.send(message);
            logger.info("Email sent successfully to: {}", to);
        } catch (Exception e) {
            logger.error("Failed to send email to: {}", to, e);
        }
    }

    // convenience used by profile 2FA demo
    public void sendSimple(String subject, String body, String to){
        sendEmail(to, subject, body);
    }
    
    public void sendPaymentSuccessEmail(String userEmail, String vehicleNumber, Double amount, String transactionId) {
        String subject = "Payment Successful - Toll Plaza";
        String body = String.format(
            "Dear User,\n\n" +
            "Your toll payment has been processed successfully.\n\n" +
            "Transaction Details:\n" +
            "Vehicle Number: %s\n" +
            "Amount: $%.2f\n" +
            "Transaction ID: %s\n" +
            "Date: %s\n\n" +
            "Thank you for using our toll plaza services.\n\n" +
            "Best regards,\n" +
            "Toll Plaza Management Team",
            vehicleNumber, amount, transactionId, java.time.LocalDateTime.now()
        );
        
        sendEmail(userEmail, subject, body);
    }
    
    public void sendPaymentFailureEmail(String userEmail, String vehicleNumber, Double amount, String transactionId, String failureReason) {
        String subject = "Payment Failed - Toll Plaza";
        String body = String.format(
            "Dear User,\n\n" +
            "Unfortunately, your toll payment could not be processed.\n\n" +
            "Transaction Details:\n" +
            "Vehicle Number: %s\n" +
            "Amount: $%.2f\n" +
            "Transaction ID: %s\n" +
            "Failure Reason: %s\n" +
            "Date: %s\n\n" +
            "Please try again or contact our support team.\n\n" +
            "Best regards,\n" +
            "Toll Plaza Management Team",
            vehicleNumber, amount, transactionId, failureReason, java.time.LocalDateTime.now()
        );
        
        sendEmail(userEmail, subject, body);
    }
    
    public boolean sendOtpEmail(String userEmail, String subject, String message, String otp) {
        try {
            String body = String.format(
                "Dear User,\n\n" +
                "%s\n\n" +
                "Your OTP is: %s\n\n" +
                "Please do not share this OTP with anyone.\n\n" +
                "Best regards,\n" +
                "Toll Plaza Management Team",
                message, otp
            );
            
            sendEmail(userEmail, subject, body);
            return true;
        } catch (Exception e) {
            logger.error("Failed to send OTP email to: {}", userEmail, e);
            return false;
        }
    }
}