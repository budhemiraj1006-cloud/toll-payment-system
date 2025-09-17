package com.example.toll_plaza_system.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

import com.stripe.Stripe;

import jakarta.annotation.PostConstruct;

/**
 * Configuration for Stripe Payment Gateway
 * Supports international credit/debit card payments
 */
@Configuration
@ConditionalOnProperty(name = "stripe.enabled", havingValue = "true", matchIfMissing = false)
public class StripeConfig {

    @Value("${stripe.secret.key:sk_test_your_stripe_secret_key}")
    private String secretKey;

    @Value("${stripe.publishable.key:pk_test_your_stripe_public_key}")
    private String publicKey;

    @Value("${stripe.webhook.secret:your_stripe_webhook_secret}")
    private String webhookSecret;

    @Value("${stripe.currency:inr}")
    private String currency;

    @Value("${stripe.success.url:/payment/stripe/success}")
    private String successUrl;

    @Value("${stripe.cancel.url:/payment/stripe/cancel}")
    private String cancelUrl;

    @PostConstruct
    public void init() {
        String key = System.getProperty("stripe.api.key");
        if (key == null || key.isBlank()) {
            key = System.getenv("STRIPE_API_KEY");
        }
        if (key == null || key.isBlank()) {
            key = secretKey;
        }
        if (key != null && !key.isBlank()) {
            Stripe.apiKey = key;
        }
    }

    public String getSecretKey() {
        return secretKey;
    }

    public String getPublicKey() {
        return publicKey;
    }

    public String getWebhookSecret() {
        return webhookSecret;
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

    /**
     * Convert amount to Stripe's smallest currency unit (paise for INR)
     */
    public long convertToStripeAmount(double amount) {
        return Math.round(amount * 100);
    }

    /**
     * Convert from Stripe's smallest currency unit to actual amount
     */
    public double convertFromStripeAmount(long stripeAmount) {
        return stripeAmount / 100.0;
    }
}


