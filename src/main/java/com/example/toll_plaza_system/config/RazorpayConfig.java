package com.example.toll_plaza_system.config;

import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for Razorpay Payment Gateway
 * Supports UPI, Cards, Net Banking, and Wallet payments
 */
@Configuration
public class RazorpayConfig {

    @Value("${razorpay.key.id:rzp_test_1234567890}")
    private String keyId;

    @Value("${razorpay.key.secret:your_razorpay_secret}")
    private String keySecret;

    @Value("${razorpay.currency:INR}")
    private String currency;

    @Value("${razorpay.company.name:Toll Plaza System}")
    private String companyName;

    @Bean
    public RazorpayClient razorpayClient() throws RazorpayException {
        return new RazorpayClient(keyId, keySecret);
    }

    public String getKeyId() {
        return keyId;
    }

    public String getKeySecret() {
        return keySecret;
    }

    public String getCurrency() {
        return currency;
    }

    public String getCompanyName() {
        return companyName;
    }

    /**
     * Get webhook secret for payment verification
     */
    @Value("${razorpay.webhook.secret:your_webhook_secret}")
    private String webhookSecret;

    public String getWebhookSecret() {
        return webhookSecret;
    }

    /**
     * Payment success URL
     */
    @Value("${razorpay.success.url:/payment/success}")
    private String successUrl;

    /**
     * Payment failure URL
     */
    @Value("${razorpay.failure.url:/payment/failure}")
    private String failureUrl;

    public String getSuccessUrl() {
        return successUrl;
    }

    public String getFailureUrl() {
        return failureUrl;
    }
}
