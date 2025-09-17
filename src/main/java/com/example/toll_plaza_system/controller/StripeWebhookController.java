package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.config.StripeConfig;
import com.example.toll_plaza_system.entity.QRPaymentSession;
import com.example.toll_plaza_system.service.StripeQRPaymentService;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.EventDataObjectDeserializer;
import com.stripe.model.StripeObject;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/webhooks")
public class StripeWebhookController {

    private static final Logger logger = LoggerFactory.getLogger(StripeWebhookController.class);

    @Autowired
    private StripeConfig stripeConfig;

    @Autowired
    private StripeQRPaymentService stripeQRPaymentService;

    /**
     * Handle Stripe webhook events
     */
    @PostMapping("/stripe")
    public ResponseEntity<String> handleStripeWebhook(HttpServletRequest request,
                                                     @RequestHeader("Stripe-Signature") String sigHeader) {
        
        String payload;
        Event event;

        try {
            // Read the raw request body
            payload = request.getReader().lines().collect(Collectors.joining(System.lineSeparator()));
        } catch (IOException e) {
            logger.error("Failed to read webhook payload", e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid payload");
        }

        try {
            // Verify the webhook signature
            event = Webhook.constructEvent(payload, sigHeader, stripeConfig.getWebhookSecret());
        } catch (SignatureVerificationException e) {
            logger.error("Invalid webhook signature", e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid signature");
        } catch (Exception e) {
            logger.error("Failed to construct webhook event", e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid event");
        }

        // Handle the event
        try {
            switch (event.getType()) {
                case "checkout.session.completed":
                    handleCheckoutSessionCompleted(event);
                    break;
                case "checkout.session.expired":
                    handleCheckoutSessionExpired(event);
                    break;
                case "payment_intent.succeeded":
                    handlePaymentIntentSucceeded(event);
                    break;
                case "payment_intent.payment_failed":
                    handlePaymentIntentFailed(event);
                    break;
                case "payment_intent.canceled":
                    handlePaymentIntentCanceled(event);
                    break;
                default:
                    logger.info("Unhandled event type: {}", event.getType());
            }

            logger.info("Successfully processed webhook event: {}", event.getType());
            return ResponseEntity.ok("Success");

        } catch (Exception e) {
            logger.error("Error processing webhook event {}: {}", event.getType(), e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Webhook processing failed");
        }
    }

    /**
     * Handle successful checkout session completion
     */
    private void handleCheckoutSessionCompleted(Event event) {
        try {
            EventDataObjectDeserializer dataObjectDeserializer = event.getDataObjectDeserializer();
            StripeObject stripeObject = null;

            if (dataObjectDeserializer.getObject().isPresent()) {
                stripeObject = dataObjectDeserializer.getObject().get();
            } else {
                logger.warn("No data object found in checkout.session.completed event");
                return;
            }

            if (stripeObject instanceof Session) {
                Session session = (Session) stripeObject;
                
                // Process the successful payment
                QRPaymentSession qrSession = stripeQRPaymentService.processSuccessfulPayment(session.getId());
                
                if (qrSession != null) {
                    logger.info("Processed successful QR payment via webhook: session_id={}, amount={}", 
                               qrSession.getSessionId(), qrSession.getAmount());
                } else {
                    logger.warn("QR payment session not found for Stripe session: {}", session.getId());
                }
                
            } else {
                logger.warn("Expected Session object but got: {}", stripeObject.getClass().getSimpleName());
            }

        } catch (Exception e) {
            logger.error("Error handling checkout.session.completed: {}", e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Handle expired checkout session
     */
    private void handleCheckoutSessionExpired(Event event) {
        try {
            EventDataObjectDeserializer dataObjectDeserializer = event.getDataObjectDeserializer();
            StripeObject stripeObject = null;

            if (dataObjectDeserializer.getObject().isPresent()) {
                stripeObject = dataObjectDeserializer.getObject().get();
            } else {
                logger.warn("No data object found in checkout.session.expired event");
                return;
            }

            if (stripeObject instanceof Session) {
                Session session = (Session) stripeObject;
                
                // Find the QR payment session by Stripe session ID
                QRPaymentSession qrSession = stripeQRPaymentService.getPaymentSessionByStripeId(session.getId());
                
                if (qrSession != null) {
                    // Update session status to expired
                    stripeQRPaymentService.updatePaymentStatus(
                        qrSession.getSessionId(), 
                        com.example.toll_plaza_system.entity.PaymentStatus.EXPIRED,
                        "Checkout session expired"
                    );
                    
                    logger.info("Marked QR payment session as expired: session_id={}", qrSession.getSessionId());
                } else {
                    logger.warn("QR payment session not found for expired Stripe session: {}", session.getId());
                }
                
            } else {
                logger.warn("Expected Session object but got: {}", stripeObject.getClass().getSimpleName());
            }

        } catch (Exception e) {
            logger.error("Error handling checkout.session.expired: {}", e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Handle successful payment intent
     */
    private void handlePaymentIntentSucceeded(Event event) {
        try {
            // This is typically handled by checkout.session.completed for our use case
            logger.info("Payment intent succeeded: {}", event.getId());

        } catch (Exception e) {
            logger.error("Error handling payment_intent.succeeded: {}", e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Handle failed payment intent
     */
    private void handlePaymentIntentFailed(Event event) {
        try {
            logger.info("Payment intent failed: {}", event.getId());
            // Additional logic can be added here if needed

        } catch (Exception e) {
            logger.error("Error handling payment_intent.payment_failed: {}", e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Handle canceled payment intent
     */
    private void handlePaymentIntentCanceled(Event event) {
        try {
            logger.info("Payment intent canceled: {}", event.getId());
            // Additional logic can be added here if needed

        } catch (Exception e) {
            logger.error("Error handling payment_intent.canceled: {}", e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Health check endpoint for webhook
     */
    @GetMapping("/stripe/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("Stripe webhook endpoint is healthy");
    }
}
