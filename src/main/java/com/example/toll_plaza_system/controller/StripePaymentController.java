package com.example.toll_plaza_system.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.toll_plaza_system.config.StripeConfig;
import com.example.toll_plaza_system.service.StripePaymentService;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;

@RestController
@RequestMapping("/api/stripe")
@CrossOrigin(origins = "*")
public class StripePaymentController {

    @Autowired
    private StripePaymentService stripePaymentService;
    
    @Autowired
    private StripeConfig stripeConfig;
    
    @PostMapping("/config")
    public ResponseEntity<?> getStripeConfig() {
        return ResponseEntity.ok(Map.of(
            "publishableKey", stripeConfig.getPublicKey(),
            "currency", stripeConfig.getCurrency()
        ));
    }

    @PostMapping("/payment-intents")
    public ResponseEntity<?> createPaymentIntent(@RequestBody Map<String, Object> body) throws StripeException {
        long amount = ((Number) body.getOrDefault("amount", 0)).longValue();
        String currency = (String) body.getOrDefault("currency", "usd");
        String description = (String) body.getOrDefault("description", "Toll payment");
        PaymentIntent pi = stripePaymentService.createPaymentIntent(amount, currency, description, null);
        return ResponseEntity.ok(Map.of("clientSecret", pi.getClientSecret(), "id", pi.getId()));
    }

    @PostMapping("/payment-intents/confirm")
    public ResponseEntity<?> confirmPayment(@RequestBody Map<String, String> body) throws StripeException {
        String paymentIntentId = body.get("paymentIntentId");
        String paymentMethodId = body.get("paymentMethodId");
        PaymentIntent pi = stripePaymentService.confirmPayment(paymentIntentId, paymentMethodId);
        return ResponseEntity.ok(Map.of("status", pi.getStatus(), "id", pi.getId()));
    }
}


