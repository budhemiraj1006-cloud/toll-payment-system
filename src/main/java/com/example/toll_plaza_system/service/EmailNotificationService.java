package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.entity.SupportTicket;
import com.example.toll_plaza_system.entity.TicketResponse;
import java.util.logging.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.time.format.DateTimeFormatter;

@Service
public class EmailNotificationService {

    private static final Logger logger = Logger.getLogger(EmailNotificationService.class.getName());

    @Autowired(required = false)
    private JavaMailSender mailSender;
    @Autowired(required = false)
    private TemplateEngine templateEngine;

    @Value("${app.mail.from:noreply@tollplaza.com}")
    private String fromEmail;

    @Value("${app.mail.support:support@tollplaza.com}")
    private String supportEmail;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    @Value("${app.mail.enabled:true}")
    private boolean emailEnabled;

    public void sendTicketCreatedNotification(SupportTicket ticket) {
        if (!emailEnabled || mailSender == null || templateEngine == null) {
            logger.info("Email notifications disabled or mail dependencies unavailable - skipping ticket creation notification for: " + ticket.getTicketNumber());
            return;
        }

        try {
            // Send notification to user
            sendTicketCreatedNotificationToUser(ticket);
            
            // Send notification to admin
            sendTicketCreatedNotificationToAdmin(ticket);
            
        } catch (Exception e) {
            logger.severe("Failed to send ticket creation notifications for ticket: " + ticket.getTicketNumber() + " - " + e.getMessage());
        }
    }

    public void sendAdminResponseNotification(SupportTicket ticket, TicketResponse response) {
        if (!emailEnabled || mailSender == null || templateEngine == null) {
            logger.info("Email notifications disabled or mail dependencies unavailable - skipping admin response notification for: " + ticket.getTicketNumber());
            return;
        }

        try {
            Context context = new Context();
            context.setVariable("ticket", ticket);
            context.setVariable("response", response);
            context.setVariable("ticketUrl", baseUrl + "/user/support/ticket/" + ticket.getTicketId());

            String htmlContent = templateEngine.process("email/admin-response-notification", context);

            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(ticket.getUser().getEmail());
            helper.setSubject("Response Added to Your Support Ticket #" + ticket.getTicketNumber());
            helper.setText(htmlContent, true);

            mailSender.send(mimeMessage);
            logger.info("Admin response notification sent for ticket: " + ticket.getTicketNumber());

        } catch (Exception e) {
            logger.severe("Failed to send admin response notification for ticket: " + ticket.getTicketNumber() + " - " + e.getMessage());
        }
    }

    public void sendUserResponseNotification(SupportTicket ticket, TicketResponse response) {
        if (!emailEnabled || mailSender == null || templateEngine == null) {
            logger.info("Email notifications disabled or mail dependencies unavailable - skipping user response notification for: " + ticket.getTicketNumber());
            return;
        }

        try {
            Context context = new Context();
            context.setVariable("ticket", ticket);
            context.setVariable("response", response);
            context.setVariable("adminUrl", baseUrl + "/admin/support/ticket/" + ticket.getTicketId());

            String htmlContent = templateEngine.process("email/user-response-notification", context);

            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(supportEmail);
            helper.setSubject("User Response Added to Support Ticket #" + ticket.getTicketNumber());
            helper.setText(htmlContent, true);

            mailSender.send(mimeMessage);
            logger.info("User response notification sent for ticket: " + ticket.getTicketNumber());

        } catch (Exception e) {
            logger.severe("Failed to send user response notification for ticket: " + ticket.getTicketNumber() + " - " + e.getMessage());
        }
    }

    public void sendStatusUpdateNotification(SupportTicket ticket, 
                                           SupportTicket.TicketStatus oldStatus, 
                                           SupportTicket.TicketStatus newStatus) {
        if (!emailEnabled || mailSender == null || templateEngine == null) {
            logger.info("Email notifications disabled or mail dependencies unavailable - skipping status update notification for: " + ticket.getTicketNumber());
            return;
        }

        try {
            Context context = new Context();
            context.setVariable("ticket", ticket);
            context.setVariable("oldStatus", oldStatus.name());
            context.setVariable("newStatus", newStatus.name());
            context.setVariable("ticketUrl", baseUrl + "/user/support/ticket/" + ticket.getTicketId());

            String htmlContent = templateEngine.process("email/status-update-notification", context);

            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(ticket.getUser().getEmail());
            helper.setSubject("Status Update for Support Ticket #" + ticket.getTicketNumber());
            helper.setText(htmlContent, true);

            mailSender.send(mimeMessage);
            logger.info("Status update notification sent for ticket: " + ticket.getTicketNumber());

        } catch (Exception e) {
            logger.severe("Failed to send status update notification for ticket: " + ticket.getTicketNumber() + " - " + e.getMessage());
        }
    }

    private void sendTicketCreatedNotificationToUser(SupportTicket ticket) throws MessagingException {
        Context context = new Context();
        context.setVariable("ticket", ticket);
        context.setVariable("ticketUrl", baseUrl + "/user/support/ticket/" + ticket.getTicketId());
        context.setVariable("supportUrl", baseUrl + "/user/support");

        String htmlContent = templateEngine.process("email/ticket-created-user", context);

        MimeMessage mimeMessage = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

        helper.setFrom(fromEmail);
        helper.setTo(ticket.getUser().getEmail());
        helper.setSubject("Support Ticket Created - #" + ticket.getTicketNumber());
        helper.setText(htmlContent, true);

        mailSender.send(mimeMessage);
        logger.info("Ticket creation notification sent to user for ticket: " + ticket.getTicketNumber());
    }

    private void sendTicketCreatedNotificationToAdmin(SupportTicket ticket) throws MessagingException {
        Context context = new Context();
        context.setVariable("ticket", ticket);
        context.setVariable("adminUrl", baseUrl + "/admin/support/ticket/" + ticket.getTicketId());
        context.setVariable("userEmail", ticket.getUser().getEmail());
        context.setVariable("userName", ticket.getUser().getFullName());

        String htmlContent = templateEngine.process("email/ticket-created-admin", context);

        MimeMessage mimeMessage = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

        helper.setFrom(fromEmail);
        helper.setTo(supportEmail);
        helper.setSubject("New Support Ticket - #" + ticket.getTicketNumber());
        helper.setText(htmlContent, true);

        mailSender.send(mimeMessage);
        logger.info("Ticket creation notification sent to admin for ticket: " + ticket.getTicketNumber());
    }

    // Simple fallback method for basic notifications when templates are not available
    public void sendSimpleNotification(String to, String subject, String message) {
        if (!emailEnabled || mailSender == null) {
            logger.info("Email notifications disabled or mail sender unavailable - skipping simple notification to: " + to);
            return;
        }

        try {
            SimpleMailMessage mailMessage = new SimpleMailMessage();
            mailMessage.setFrom(fromEmail);
            mailMessage.setTo(to);
            mailMessage.setSubject(subject);
            mailMessage.setText(message);

            mailSender.send(mailMessage);
            logger.info("Simple notification sent to: " + to);

        } catch (Exception e) {
            logger.severe("Failed to send simple notification to: " + to + " - " + e.getMessage());
        }
    }
}