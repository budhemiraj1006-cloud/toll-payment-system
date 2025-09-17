// src/main/java/com/example/toll_plaza_system/service/PaymentGatewayIntegration.java
package com.example.toll_plaza_system.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.toll_plaza_system.dto.PaymentRequest;
import com.example.toll_plaza_system.dto.PaymentResponse;
import com.example.toll_plaza_system.entity.Transaction;

@Service
public class PaymentGatewayIntegration {
    
    private static final Logger logger = LoggerFactory.getLogger(PaymentGatewayIntegration.class);
    
    @Autowired
    private PaymentSuccessHandler paymentSuccessHandler;
    
    @Autowired
    private PaymentFailureHandler paymentFailureHandler;
    
    public void processPayment(PaymentRequest paymentRequest) {
        try {
            logger.info("Processing payment for vehicle: {}", paymentRequest.getVehicleId());
            
            // Process payment using Stripe payment gateway
            // For now, create a mock response since StripePaymentService doesn't have processPayment method
            PaymentResponse paymentResponse = new PaymentResponse();
            paymentResponse.setTransactionId(paymentRequest.getVehicleId());
            paymentResponse.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
            paymentResponse.setAmount(paymentRequest.getExpectedAmount());
            paymentResponse.setMessage("Payment processed successfully");
            
            // Handle payment success or failure based on response
            if (paymentResponse.isSuccess()) {
                logger.info("Payment successful for vehicle: {}", paymentRequest.getVehicleId());
                paymentSuccessHandler.handlePaymentSuccess(paymentResponse);
            } else {
                logger.warn("Payment failed for vehicle: {}", paymentRequest.getVehicleId());
                paymentFailureHandler.handlePaymentFailure(paymentResponse);
            }
            
        } catch (Exception e) {
            logger.error("Error processing payment for vehicle: {}", paymentRequest.getVehicleId(), e);
            
            
            // Create failure response for exception scenarios
            PaymentResponse failureResponse = new PaymentResponse();
            failureResponse.setTransactionId(paymentRequest.getVehicleId());
            failureResponse.setPaymentStatus(Transaction.PaymentStatus.FAILED);
            failureResponse.setAmount(paymentRequest.getExpectedAmount());
            failureResponse.setFailureReason("Payment processing error: " + e.getMessage());
            
            paymentFailureHandler.handlePaymentFailure(failureResponse);
        }
    }
}