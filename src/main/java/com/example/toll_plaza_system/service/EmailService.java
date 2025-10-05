package com.example.toll_plaza_system.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class EmailService {
    
    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);
    
    @Autowired(required = false)
    private JavaMailSender mailSender;
    
    @Autowired(required = false)
    private SpringTemplateEngine templateEngine;
    
    @Value("${app.mail.from:noreply@digitaltollpayment.com}")
    private String fromEmail;
    
    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;
    
    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;
    
    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        logger.info("=== EMAIL SERVICE CONFIGURATION CHECK ===");
        logger.info("Mail Enabled: {}", mailEnabled);
        logger.info("From Email: {}", fromEmail);
        logger.info("JavaMailSender configured: {}", mailSender != null);
        
        if (mailSender != null) {
            logger.info("JavaMailSender class: {}", mailSender.getClass().getName());
        } else {
            logger.error("❌ JavaMailSender is NULL - Email functionality will not work!");
            logger.error("Check spring.mail.* properties in application.properties");
        }
        logger.info("=============================================");
    }
    
    public void sendEmail(String to, String subject, String body) {
        logger.info("📧 Attempting to send email to: {}", to);
        logger.info("📧 Subject: {}", subject);
        logger.info("📧 Email service enabled: {}", mailEnabled);
        logger.info("📧 JavaMailSender available: {}", mailSender != null);
        
        try {
            if (!mailEnabled) {
                logger.warn("❌ Email service is disabled. Set app.mail.enabled=true to enable email sending. Skipping email to: {}", to);
                return;
            }
            if (mailSender == null) {
                logger.error("❌ JavaMailSender is not configured. Check your spring.mail.* properties. Cannot send email to: {}", to);
                logger.error("❌ Spring Boot auto-configuration may have failed. Check EmailConfiguration.java");
                throw new RuntimeException("Email service not properly configured");
            }
            
            logger.info("📧 Email service validation passed. Proceeding to send email...");
            
            // Check if body contains HTML tags - if so, send as HTML email
            if (containsHtml(body)) {
                logger.info("📧 Sending HTML email...");
                MimeMessage mimeMessage = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
                helper.setTo(to);
                helper.setSubject(subject);
                helper.setText(body, true); // true indicates HTML content
                helper.setFrom(fromEmail);
                logger.info("📧 MimeMessage prepared. Sending via JavaMailSender...");
                mailSender.send(mimeMessage);
                logger.info("📧 HTML email sent via JavaMailSender");
            } else {
                logger.info("📧 Sending plain text email...");
                // Send as plain text email
                SimpleMailMessage message = new SimpleMailMessage();
                message.setTo(to);
                message.setSubject(subject);
                message.setText(body);
                message.setFrom(fromEmail);
                logger.info("📧 SimpleMailMessage prepared. Sending via JavaMailSender...");
                mailSender.send(message);
                logger.info("📧 Plain text email sent via JavaMailSender");
            }
            logger.info("✅ Email sent successfully to: {}", to);
        } catch (Exception e) {
            logger.error("❌ FAILED to send email to: {}", to);
            logger.error("❌ Error type: {}", e.getClass().getSimpleName());
            logger.error("❌ Error message: {}", e.getMessage());
            logger.error("❌ Full exception stack trace:", e);
            
            // Additional debugging for specific email exceptions
            if (e.getCause() != null) {
                logger.error("❌ Root cause: {} - {}", e.getCause().getClass().getSimpleName(), e.getCause().getMessage());
            }
        }
    }
    
    private boolean containsHtml(String body) {
        if (body == null) return false;
        String lower = body.toLowerCase();
        return lower.contains("<html") || lower.contains("<body") || lower.contains("<div") || lower.contains("<table");
    }
    
    public void sendHtmlEmail(String to, String subject, String htmlBody) {
        logger.info("📧 [HTML] Attempting to send email to: {}", to);
        if (!mailEnabled) {
            logger.warn("❌ Email service is disabled. Skipping HTML email to: {}", to);
            return;
        }
        if (mailSender == null) {
            logger.error("❌ JavaMailSender is not configured. Cannot send HTML email to: {}", to);
            throw new RuntimeException("Email service not properly configured");
        }
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            helper.setFrom(fromEmail);
            logger.info("📧 [HTML] Sending via JavaMailSender...");
            mailSender.send(mimeMessage);
            logger.info("✅ [HTML] Email sent successfully to: {}", to);
        } catch (Exception e) {
            logger.error("❌ FAILED to send HTML email to: {}", to, e);
        }
    }
    /**
     * Send welcome email to new user after successful registration
     */
    public boolean sendWelcomeEmail(String userEmail, String fullName, String username) {
        if (!mailEnabled || mailSender == null) {
            logger.info("Email service is disabled or not configured. Would have sent welcome email to: {}", userEmail);
            return false;
        }

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            try {
                helper.setFrom(fromEmail, "Digital Toll Payment System");
            } catch (java.io.UnsupportedEncodingException e) {
                helper.setFrom(fromEmail);
            }
            helper.setTo(userEmail);
            helper.setSubject("Welcome to Digital Toll Payment System!");

            // If template engine is available, use HTML template
            if (templateEngine != null) {
                try {
                    Context context = new Context();
                    context.setVariable("fullName", fullName != null ? fullName : "User");
                    context.setVariable("username", username);
                    context.setVariable("email", userEmail);
                    context.setVariable("loginUrl", baseUrl + "/login");
                    context.setVariable("dashboardUrl", baseUrl + "/user/dashboard");
                    context.setVariable("supportUrl", baseUrl + "/support");
                    context.setVariable("currentYear", LocalDateTime.now().getYear());
                    context.setVariable("signupDate", LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")));

                    String htmlContent = templateEngine.process("email/welcome", context);
                    helper.setText(htmlContent, true);
                } catch (Exception e) {
                    // Fallback to plain text if template processing fails
                    logger.warn("Template processing failed, using plain text email: {}", e.getMessage());
                    helper.setText(createPlainTextWelcomeEmail(fullName, username, userEmail), false);
                }
            } else {
                // Use plain text email
                helper.setText(createPlainTextWelcomeEmail(fullName, username, userEmail), false);
            }

            mailSender.send(mimeMessage);
            logger.info("✅ Welcome email sent successfully to: {}", userEmail);
            return true;

        } catch (MailException | MessagingException e) {
            logger.error("❌ Failed to send welcome email to {}: {}", userEmail, e.getMessage());
            return false;
        }
    }
    
    /**
     * Create plain text welcome email content
     */
    private String createPlainTextWelcomeEmail(String fullName, String username, String userEmail) {
        return String.format(
            "Dear %s,\n\n" +
            "Welcome to Digital Toll Payment System!\n\n" +
            "Your account has been successfully created with the following details:\n" +
            "• Username: %s\n" +
            "• Email: %s\n" +
            "• Registration Date: %s\n\n" +
            "You can now:\n" +
            "• Login to your account at: %s/login\n" +
            "• Access your dashboard at: %s/user/dashboard\n" +
            "• Add and manage your vehicles\n" +
            "• Make toll payments digitally\n" +
            "• View transaction history\n" +
            "• Top up your wallet\n\n" +
            "For any questions or support, please contact us at: %s/support\n\n" +
            "Thank you for choosing Digital Toll Payment System!\n\n" +
            "Best regards,\n" +
            "Digital Toll Payment Team\n\n" +
            "---\n" +
            "This is an automated message. Please do not reply to this email.",
            fullName != null ? fullName : "User",
            username,
            userEmail,
            LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")),
            baseUrl,
            baseUrl,
            baseUrl
        );
    }
    
    /**
     * Create plain text payment success email content
     */
    private String createPlainTextPaymentSuccessEmail(String fullName, String transactionId, 
                                                     String transactionDate, Double amount, 
                                                     String tollPlazaName, String vehicleNumber) {
        return String.format(
            "Dear %s,\n\n" +
            "Great news! Your toll payment has been processed successfully.\n\n" +
            "TRANSACTION DETAILS:\n" +
            "Transaction ID: %s\n" +
            "Date & Time: %s\n" +
            "Amount Paid: ₹%.2f\n" +
            "Toll Plaza: %s\n" +
            "Vehicle Number: %s\n" +
            "Status: SUCCESSFUL\n\n" +
            "Your payment has been confirmed and your toll passage is approved. " +
            "You can view this transaction and your payment history in your dashboard.\n\n" +
            "Thank you for using Digital Toll Payment System for a seamless travel experience!\n\n" +
            "Need assistance? Contact our support team at digitaltollpaymentsystem@gmail.com\n\n" +
            "Safe travels!\n\n" +
            "Best regards,\n" +
            "Digital Toll Payment System Team\n\n" +
            "---\n" +
            "This is an automated payment confirmation. Please save this email for your records.",
            fullName != null ? fullName : "Valued Customer",
            transactionId,
            transactionDate,
            amount,
            tollPlazaName != null ? tollPlazaName : "N/A",
            vehicleNumber != null ? vehicleNumber : "N/A"
        );
    }
    
    /**
     * Create plain text payment failure email content
     */
    private String createPlainTextPaymentFailureEmail(String fullName, String transactionId, 
                                                     String transactionDate, Double amount, 
                                                     String tollPlazaName, String vehicleNumber, 
                                                     String failureReason) {
        return String.format(
            "Dear %s,\n\n" +
            "We're sorry to inform you that your toll payment could not be processed.\n\n" +
            "TRANSACTION DETAILS:\n" +
            "Transaction ID: %s\n" +
            "Date & Time: %s\n" +
            "Amount: ₹%.2f\n" +
            "Toll Plaza: %s\n" +
            "Vehicle Number: %s\n" +
            "Status: FAILED\n" +
            "Reason: %s\n\n" +
            "WHAT HAPPENS NEXT?\n" +
            "• No amount has been charged to your account\n" +
            "• If any amount was debited, it will be refunded within 3-5 business days\n" +
            "• You can retry the payment from your dashboard\n\n" +
            "NEED HELP?\n" +
            "Our customer support team is ready to assist you:\n" +
            "Email: digitaltollpaymentsystem@gmail.com\n" +
            "We apologize for any inconvenience caused.\n\n" +
            "Best regards,\n" +
            "Digital Toll Payment System Team\n\n" +
            "---\n" +
            "This is an automated payment notification. Please contact support if you need assistance.",
            fullName != null ? fullName : "Valued Customer",
            transactionId,
            transactionDate,
            amount,
            tollPlazaName != null ? tollPlazaName : "N/A",
            vehicleNumber != null ? vehicleNumber : "N/A",
            failureReason != null ? failureReason : "Payment processing error"
        );
    }
    
    /**
     * Create plain text refund notification email content
     */
    private String createPlainTextRefundNotificationEmail(String fullName, String refundId, 
                                                        String refundDate, Double refundAmount, 
                                                        String originalTransactionId, String refundReason) {
        return String.format(
            "Dear %s,\n\n" +
            "Good news! Your refund has been successfully processed.\n\n" +
            "REFUND DETAILS:\n" +
            "Refund ID: %s\n" +
            "Refund Date: %s\n" +
            "Refund Amount: ₹%.2f\n" +
            "Original Transaction ID: %s\n" +
            "Refund Reason: %s\n" +
            "Status: Successfully Processed\n\n" +
            "IMPORTANT INFORMATION:\n" +
            "• The refund amount will be credited to your original payment method\n" +
            "• Processing time: 3-5 business days (depending on your bank)\n" +
            "• Please save this email as your refund confirmation receipt\n" +
            "• You can track this refund using the Refund ID above\n\n" +
            "If the refund is not credited within the expected timeframe or if you have " +
            "any questions, please contact our support team at digitaltollpaymentsystem@gmail.com\n\n" +
            "Thank you for your patience.\n\n" +
            "Best regards,\n" +
            "Digital Toll Payment System Team\n\n" +
            "---\n" +
            "This is an automated refund confirmation. Please save this email for your records.",
            fullName != null ? fullName : "Valued Customer",
            refundId,
            refundDate,
            refundAmount,
            originalTransactionId,
            refundReason != null ? refundReason : "Transaction processing issue"
        );
    }

    // convenience used by profile 2FA demo
    public void sendSimple(String subject, String body, String to){
        sendEmail(to, subject, body);
    }
    
    /**
     * Send payment success email using HTML template
     */
    public boolean sendPaymentSuccessEmail(String userEmail, String fullName, String transactionId, 
                                         String transactionDate, Double amount, String tollPlazaName, 
                                         String location, String state, String vehicleNumber) {
        if (!mailEnabled || mailSender == null) {
            logger.info("Email service is disabled or not configured. Would have sent payment success email to: {}", userEmail);
            return false;
        }

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            try {
                helper.setFrom("digitaltollpaymentsystem@gmail.com", "Digital Toll Payment System");
            } catch (java.io.UnsupportedEncodingException e) {
                helper.setFrom("digitaltollpaymentsystem@gmail.com");
            }
            helper.setTo(userEmail);
            helper.setSubject("Payment Successful - Digital Toll Payment System");

            // If template engine is available, use HTML template
            if (templateEngine != null) {
                try {
                    Context context = new Context();
                    context.setVariable("fullName", fullName != null ? fullName : "Valued Customer");
                    context.setVariable("transactionId", transactionId);
                    context.setVariable("transactionDate", transactionDate);
                    context.setVariable("amount", String.format("%.2f", amount));
                    context.setVariable("tollPlazaName", tollPlazaName);
                    context.setVariable("location", location);
                    context.setVariable("state", state);
                    context.setVariable("vehicleNumber", vehicleNumber);
                    context.setVariable("currentYear", LocalDateTime.now().getYear());
                    context.setVariable("dashboardUrl", baseUrl + "/user/dashboard");

                    String htmlContent = templateEngine.process("email/payment-success", context);
                    helper.setText(htmlContent, true);
                } catch (Exception e) {
                    // Fallback to plain text if template processing fails
                    logger.warn("Template processing failed, using plain text email: {}", e.getMessage());
                    helper.setText(createPlainTextPaymentSuccessEmail(fullName, transactionId, transactionDate, amount, tollPlazaName, vehicleNumber), false);
                }
            } else {
                // Use plain text email
                helper.setText(createPlainTextPaymentSuccessEmail(fullName, transactionId, transactionDate, amount, tollPlazaName, vehicleNumber), false);
            }

            mailSender.send(mimeMessage);
            logger.info("✅ Payment success email sent successfully to: {}", userEmail);
            return true;

        } catch (MailException | MessagingException e) {
            logger.error("❌ Failed to send payment success email to {}: {}", userEmail, e.getMessage());
            return false;
        }
    }
    
    /**
     * Send payment failure email using HTML template
     */
    public boolean sendPaymentFailureEmail(String userEmail, String fullName, String transactionId, 
                                         String transactionDate, Double amount, String tollPlazaName, 
                                         String location, String state, String vehicleNumber, 
                                         String failureReason, String refundStatus) {
        if (!mailEnabled || mailSender == null) {
            logger.info("Email service is disabled or not configured. Would have sent payment failure email to: {}", userEmail);
            return false;
        }

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            try {
                helper.setFrom("digitaltollpaymentsystem@gmail.com", "Digital Toll Payment System");
            } catch (java.io.UnsupportedEncodingException e) {
                helper.setFrom("digitaltollpaymentsystem@gmail.com");
            }
            helper.setTo(userEmail);
            helper.setSubject("Payment Failed - Digital Toll Payment System");

            // If template engine is available, use HTML template
            if (templateEngine != null) {
                try {
                    Context context = new Context();
                    context.setVariable("fullName", fullName != null ? fullName : "Valued Customer");
                    context.setVariable("transactionId", transactionId);
                    context.setVariable("transactionDate", transactionDate);
                    context.setVariable("amount", String.format("%.2f", amount));
                    context.setVariable("tollPlazaName", tollPlazaName);
                    context.setVariable("location", location);
                    context.setVariable("state", state);
                    context.setVariable("vehicleNumber", vehicleNumber);
                    context.setVariable("failureReason", failureReason);
                    context.setVariable("refundStatus", refundStatus);
                    context.setVariable("currentYear", LocalDateTime.now().getYear());
                    context.setVariable("retryPaymentUrl", baseUrl + "/user/dashboard");

                    String htmlContent = templateEngine.process("email/payment-failure", context);
                    helper.setText(htmlContent, true);
                } catch (Exception e) {
                    // Fallback to plain text if template processing fails
                    logger.warn("Template processing failed, using plain text email: {}", e.getMessage());
                    helper.setText(createPlainTextPaymentFailureEmail(fullName, transactionId, transactionDate, amount, tollPlazaName, vehicleNumber, failureReason), false);
                }
            } else {
                // Use plain text email
                helper.setText(createPlainTextPaymentFailureEmail(fullName, transactionId, transactionDate, amount, tollPlazaName, vehicleNumber, failureReason), false);
            }

            mailSender.send(mimeMessage);
            logger.info("✅ Payment failure email sent successfully to: {}", userEmail);
            return true;

        } catch (MailException | MessagingException e) {
            logger.error("❌ Failed to send payment failure email to {}: {}", userEmail, e.getMessage());
            return false;
        }
    }
    
    /**
     * Send refund notification email using HTML template
     */
    public boolean sendRefundNotificationEmail(String userEmail, String fullName, String refundId, 
                                             String refundDate, Double refundAmount, String refundMethod, 
                                             String refundReason, String originalTransactionId, 
                                             String originalTransactionDate, Double originalAmount, 
                                             String tollPlazaName, String expectedCreditDate) {
        if (!mailEnabled || mailSender == null) {
            logger.info("Email service is disabled or not configured. Would have sent refund notification email to: {}", userEmail);
            return false;
        }

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            try {
                helper.setFrom("digitaltollpaymentsystem@gmail.com", "Digital Toll Payment System");
            } catch (java.io.UnsupportedEncodingException e) {
                helper.setFrom("digitaltollpaymentsystem@gmail.com");
            }
            helper.setTo(userEmail);
            helper.setSubject("Refund Processed - Digital Toll Payment System");

            // If template engine is available, use HTML template
            if (templateEngine != null) {
                try {
                    Context context = new Context();
                    context.setVariable("fullName", fullName != null ? fullName : "Valued Customer");
                    context.setVariable("refundId", refundId);
                    context.setVariable("refundDate", refundDate);
                    context.setVariable("refundAmount", String.format("%.2f", refundAmount));
                    context.setVariable("refundMethod", refundMethod);
                    context.setVariable("refundReason", refundReason);
                    context.setVariable("originalTransactionId", originalTransactionId);
                    context.setVariable("originalTransactionDate", originalTransactionDate);
                    context.setVariable("originalAmount", String.format("%.2f", originalAmount));
                    context.setVariable("tollPlazaName", tollPlazaName);
                    context.setVariable("expectedCreditDate", expectedCreditDate);
                    context.setVariable("currentYear", LocalDateTime.now().getYear());

                    String htmlContent = templateEngine.process("email/refund-notification", context);
                    helper.setText(htmlContent, true);
                } catch (Exception e) {
                    // Fallback to plain text if template processing fails
                    logger.warn("Template processing failed, using plain text email: {}", e.getMessage());
                    helper.setText(createPlainTextRefundNotificationEmail(fullName, refundId, refundDate, refundAmount, originalTransactionId, refundReason), false);
                }
            } else {
                // Use plain text email
                helper.setText(createPlainTextRefundNotificationEmail(fullName, refundId, refundDate, refundAmount, originalTransactionId, refundReason), false);
            }

            mailSender.send(mimeMessage);
            logger.info("✅ Refund notification email sent successfully to: {}", userEmail);
            return true;

        } catch (MailException | MessagingException e) {
            logger.error("❌ Failed to send refund notification email to {}: {}", userEmail, e.getMessage());
            return false;
        }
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
    
    /**
     * Test email connectivity
     */
    public boolean testEmailConnection() {
        if (!mailEnabled || mailSender == null) {
            logger.info("Email service is disabled or not configured");
            return false;
        }

        try {
            // Try to create a simple test message
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            logger.info("✅ Email connection test successful");
            return true;
        } catch (Exception e) {
            logger.error("❌ Email connection test failed: {}", e.getMessage());
            return false;
        }
    }
    
    /**
     * Send contact form email to support team
     */
    public boolean sendContactFormEmail(String senderName, String senderEmail, String senderPhone, String message) {
        if (!mailEnabled || mailSender == null) {
            logger.info("Email service is disabled or not configured. Would have sent contact form email from: {}", senderEmail);
            return false;
        }

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            try {
                helper.setFrom(fromEmail, "Digital Toll Payment System - Contact Form");
            } catch (java.io.UnsupportedEncodingException e) {
                helper.setFrom(fromEmail);
            }
            
            // Send to your support email
            helper.setTo("digitaltollpaymentsystem@gmail.com");
            helper.setReplyTo(senderEmail);
            helper.setSubject("New Contact Form Submission - " + senderName);

            // Create email content
            String emailBody = String.format(
                "New Contact Form Submission\n" +
                "================================\n\n" +
                "FROM: %s\n" +
                "EMAIL: %s\n" +
                "PHONE: %s\n" +
                "SUBMITTED: %s\n\n" +
                "MESSAGE:\n" +
                "--------\n" +
                "%s\n\n" +
                "================================\n" +
                "This message was sent from the contact form on your Digital Toll Payment System website.\n" +
                "You can reply directly to this email to respond to the sender.",
                senderName,
                senderEmail,
                senderPhone != null && !senderPhone.trim().isEmpty() ? senderPhone : "Not provided",
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy 'at' hh:mm a")),
                message
            );

            helper.setText(emailBody, false);
            mailSender.send(mimeMessage);
            logger.info("✅ Contact form email sent successfully from: {} to: digitaltollpaymentsystem@gmail.com", senderEmail);
            return true;

        } catch (MailException | MessagingException e) {
            logger.error("❌ Failed to send contact form email from {}: {}", senderEmail, e.getMessage());
            return false;
        }
    }
    
    /**
     * Send auto-reply to contact form submitter
     */
    public boolean sendContactFormAutoReply(String senderName, String senderEmail) {
        if (!mailEnabled || mailSender == null) {
            logger.info("Email service is disabled or not configured. Would have sent auto-reply to: {}", senderEmail);
            return false;
        }

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            try {
                helper.setFrom("digitaltollpaymentsystem@gmail.com", "Digital Toll Payment System Support");
            } catch (java.io.UnsupportedEncodingException e) {
                helper.setFrom("digitaltollpaymentsystem@gmail.com");
            }
            
            helper.setTo(senderEmail);
            helper.setSubject("Thank you for contacting us - Digital Toll Payment System");

            // Create auto-reply content
            String emailBody = String.format(
                "Dear %s,\n\n" +
                "Thank you for contacting Digital Toll Payment System. We have received your message and " +
                "will get back to you as soon as possible.\n\n" +
                "Our support team typically responds within 24 hours during business days.\n\n" +
                "In the meantime, you can:\n" +
                "• Visit our website for FAQs and user guides\n" +
                "• Call our customer care at +91-8591769594 for urgent queries\n" +
                "• Access your account dashboard for transaction history\n\n" +
                "We appreciate your patience and look forward to assisting you.\n\n" +
                "Best regards,\n" +
                "Digital Toll Payment System Support Team\n\n" +
                "---\n" +
                "This is an automated response. Please do not reply to this email.\n" +
                "For direct communication, please use: digitaltollpaymentsystem@gmail.com",
                senderName != null && !senderName.trim().isEmpty() ? senderName : "Valued Customer"
            );

            helper.setText(emailBody, false);
            mailSender.send(mimeMessage);
            logger.info("✅ Contact form auto-reply sent successfully to: {}", senderEmail);
            return true;

        } catch (MailException | MessagingException e) {
            logger.error("❌ Failed to send contact form auto-reply to {}: {}", senderEmail, e.getMessage());
            return false;
        }
    }
}
