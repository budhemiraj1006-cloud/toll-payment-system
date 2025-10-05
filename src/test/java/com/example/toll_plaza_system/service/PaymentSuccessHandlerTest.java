// src/test/java/com/example/toll_plaza_system/service/PaymentSuccessHandlerTest.java
package com.example.toll_plaza_system.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.MockitoAnnotations;

import com.example.toll_plaza_system.dto.PaymentResponse;
import com.example.toll_plaza_system.entity.TollPlaza;
import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.entity.Vehicle;

public class PaymentSuccessHandlerTest {
    
    @Mock
    private TransactionService transactionService;
    
    @Mock
    private EmailService emailService;
    
    @InjectMocks
    private PaymentSuccessHandler paymentSuccessHandler;
    
    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }
    
    @Test
    void testHandlePaymentSuccess() {
        // Arrange
        PaymentResponse paymentResponse = new PaymentResponse();
        paymentResponse.setTransactionId(1L);
        paymentResponse.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
        paymentResponse.setAmount(BigDecimal.valueOf(100.0));
        
        // Create mock entities
        User user = new User();
        user.setEmail("test@example.com");
        user.setFullName("Test User");
        
        Vehicle vehicle = new Vehicle();
        vehicle.setLicensePlate("ABC123");
        
        TollPlaza tollPlaza = new TollPlaza();
        tollPlaza.setName("Test Plaza");
        tollPlaza.setLocation("Test Location");
        tollPlaza.setState("Test State");
        
        Transaction transaction = new Transaction();
        transaction.setId(1L);
        transaction.setUser(user);
        transaction.setVehicle(vehicle);
        transaction.setTollPlaza(tollPlaza);
        transaction.setAmount(BigDecimal.valueOf(100.0));
        transaction.setTransactionReference("TXN-TEST-123");
        transaction.setTransactionTime(LocalDateTime.now());
        
        when(transactionService.findTransactionById(anyLong())).thenReturn(Optional.of(transaction));
        when(transactionService.saveTransaction(any(Transaction.class))).thenReturn(transaction);
        
        // Act
        paymentSuccessHandler.handlePaymentSuccess(paymentResponse);
        
        // Assert
        verify(transactionService).saveTransaction(argThat(t -> 
            t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED
        ));
        // Note: We can't easily verify the exact email call due to dynamic date formatting
        // but we can verify that some email method was called
        verify(emailService).sendPaymentSuccessEmail(
            eq("test@example.com"), 
            eq("Test User"), 
            eq("TXN-TEST-123"), 
            anyString(), // formatted date
            eq(100.0), 
            eq("Test Plaza"),
            eq("Test Location"),
            eq("Test State"),
            eq("ABC123")
        );
    }
}