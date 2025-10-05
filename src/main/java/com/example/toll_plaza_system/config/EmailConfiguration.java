package com.example.toll_plaza_system.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Properties;

@Configuration
public class EmailConfiguration {

    @Value("${spring.mail.host:smtp.gmail.com}")
    private String host;

    @Value("${spring.mail.port:587}")
    private int port;

    @Value("${spring.mail.username}")
    private String username;

    @Value("${spring.mail.password}")
    private String password;

    @Value("${spring.mail.properties.mail.smtp.auth:true}")
    private String smtpAuth;

    @Value("${spring.mail.properties.mail.smtp.starttls.enable:true}")
    private String enableStartTls;

    @Value("${spring.mail.properties.mail.smtp.ssl.trust:smtp.gmail.com}")
    private String sslTrust;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    @Bean
    @ConditionalOnProperty(value = "app.mail.enabled", havingValue = "true", matchIfMissing = false)
    public JavaMailSender javaMailSender() {
        System.out.println("🔧 Creating JavaMailSender bean manually...");
        System.out.println("📧 Email Configuration:");
        System.out.println("  Host: " + host);
        System.out.println("  Port: " + port);
        System.out.println("  Username: " + username);
        System.out.println("  Password configured: " + (password != null && !password.trim().isEmpty()));
        System.out.println("  SMTP Auth: " + smtpAuth);
        System.out.println("  StartTLS: " + enableStartTls);
        System.out.println("  SSL Trust: " + sslTrust);

        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        
        // Basic configuration
        mailSender.setHost(host);
        mailSender.setPort(port);
        mailSender.setUsername(username);
        mailSender.setPassword(password);
        
        // Mail properties
        Properties props = mailSender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", smtpAuth);
        props.put("mail.smtp.starttls.enable", enableStartTls);
        props.put("mail.smtp.ssl.trust", sslTrust);
        props.put("mail.debug", "false"); // Set to true for detailed SMTP debugging
        
        // Additional Gmail-specific properties
        props.put("mail.smtp.starttls.required", "true");
        props.put("mail.smtp.ssl.protocols", "TLSv1.2");
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.connectiontimeout", "10000");
        
        System.out.println("✅ JavaMailSender bean created successfully!");
        System.out.println("🔧 Mail Properties configured: " + props.keySet());
        
        return mailSender;
    }
}