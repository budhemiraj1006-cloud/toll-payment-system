package com.example.toll_plaza_system.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for PayPal Payment Gateway
 * Supports PayPal account and credit/debit card payments
 */
@Configuration
public class PayPalConfig {

    @Value("${paypal.client.id:your_paypal_client_id}")
    private String clientId;

    @Value("${paypal.client.secret:your_paypal_client_secret}")
    private String clientSecret;

    @Value("${paypal.mode:sandbox}")
    private String mode;

    @Value("${paypal.currency:USD}")
    private String currency;

    @Value("${paypal.success.url:/payment/paypal/success}")
    private String successUrl;

    @Value("${paypal.cancel.url:/payment/paypal/cancel}")
    private String cancelUrl;

    @Value("${paypal.base.url:https://api.sandbox.paypal.com}")
    private String baseUrl;

    public String getClientId() {
        return clientId;
    }

    public String getClientSecret() {
        return clientSecret;
    }

    public String getMode() {
        return mode;
    }

    public String getCurrency() {
        return currency;
    }

    public String getSuccessUrl() {
        return successUrl;
    }

    public String getCancelUrl() {
        return cancelUrl;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    /**
     * Check if PayPal is in sandbox mode
     */
    public boolean isSandboxMode() {
        return "sandbox".equalsIgnoreCase(mode);
    }

    /**
     * Get PayPal API endpoint based on mode
     */
    public String getApiEndpoint() {
        return isSandboxMode() 
            ? "https://api.sandbox.paypal.com" 
            : "https://api.paypal.com";
    }

    /**
     * Convert amount to PayPal format (2 decimal places)
     */
    public String formatAmount(double amount) {
        return String.format("%.2f", amount);
    }
}
