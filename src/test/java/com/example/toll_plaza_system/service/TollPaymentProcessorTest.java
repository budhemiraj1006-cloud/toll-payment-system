package com.example.toll_plaza_system.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.MethodOrderer.OrderAnnotation;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.example.toll_plaza_system.dto.PaymentResponse;
import com.example.toll_plaza_system.entity.PaymentStatus;

@SpringBootTest
@TestMethodOrder(OrderAnnotation.class)
class TollPaymentProcessorTest {

    @Autowired
    private TollPaymentProcessor tollPaymentProcessor;

    @Test
    @Order(1)
    void testSuccessfulCashPayment() {
        PaymentResponse response = tollPaymentProcessor.processPayment(1L, 1L, "CASH");
        assertEquals(PaymentStatus.SUCCESS.name(), response.getPaymentStatus());
        assertNotNull(response.getTransactionId());
    }

    @Test
    @Order(2)
    void testFastagPayment() {
        PaymentResponse response = tollPaymentProcessor.processPayment(1L, 1L, "FASTAG");
        assertEquals(PaymentStatus.SUCCESS.name(), response.getPaymentStatus());
    }
}