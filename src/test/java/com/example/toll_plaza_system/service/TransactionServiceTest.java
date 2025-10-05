package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.entity.TollPlaza;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.entity.Vehicle;
import com.example.toll_plaza_system.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private TransactionService transactionService;

    private Transaction sampleTransaction;
    private List<Transaction> sampleTransactions;
    private User sampleUser;
    private TollPlaza samplePlaza;
    private Vehicle sampleVehicle;

    @BeforeEach
    void setUp() {
        sampleUser = new User();
        sampleUser.setId(1L);
        samplePlaza = new TollPlaza();
        samplePlaza.setId(1L);
        sampleVehicle = new Vehicle();
        sampleVehicle.setId(1L);

        sampleTransaction = new Transaction();
        sampleTransaction.setId(1L);
        sampleTransaction.setUser(sampleUser);
        sampleTransaction.setTollPlaza(samplePlaza);
        sampleTransaction.setVehicle(sampleVehicle);
        sampleTransaction.setAmount(BigDecimal.valueOf(50.0));
        sampleTransaction.setPaymentStatus(Transaction.PaymentStatus.COMPLETED);
        sampleTransaction.setTransactionTime(LocalDateTime.now());

        Transaction transaction2 = new Transaction();
        transaction2.setId(2L);
        transaction2.setUser(sampleUser);
        TollPlaza anotherPlaza = new TollPlaza();
        anotherPlaza.setId(2L);
        transaction2.setTollPlaza(anotherPlaza);
        transaction2.setVehicle(sampleVehicle);
        transaction2.setAmount(BigDecimal.valueOf(75.0));
        transaction2.setPaymentStatus(Transaction.PaymentStatus.PENDING);
        transaction2.setTransactionTime(LocalDateTime.now().minusDays(1));

        sampleTransactions = Arrays.asList(sampleTransaction, transaction2);
    }

    @Test
    void testSaveTransaction() {
        when(transactionRepository.save(any(Transaction.class))).thenReturn(sampleTransaction);

        Transaction savedTransaction = transactionService.saveTransaction(sampleTransaction);

        assertNotNull(savedTransaction);
        assertEquals(sampleTransaction.getId(), savedTransaction.getId());
        verify(transactionRepository, times(1)).save(sampleTransaction);
    }

    @Test
    void testFindTransactionById() {
        when(transactionRepository.findById(1L)).thenReturn(Optional.of(sampleTransaction));

        Optional<Transaction> foundTransaction = transactionService.findTransactionById(1L);

        assertTrue(foundTransaction.isPresent());
        assertEquals(sampleTransaction.getId(), foundTransaction.get().getId());
        verify(transactionRepository, times(1)).findById(1L);
    }

    @Test
    void testGetTransactionHistoryByUser() {
        when(transactionRepository.findByUser(sampleUser)).thenReturn(sampleTransactions);

        List<Transaction> transactions = transactionService.getTransactionHistoryByUser(sampleUser);

        assertNotNull(transactions);
        assertEquals(2, transactions.size());
        verify(transactionRepository, times(1)).findByUser(sampleUser);
    }

    @Test
    void testGetTransactionHistoryByUserPaginated() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Transaction> page = new PageImpl<>(sampleTransactions, pageable, sampleTransactions.size());
        when(transactionRepository.findByUser(eq(sampleUser), any(Pageable.class))).thenReturn(page);

        Page<Transaction> result = transactionService.getTransactionHistoryByUser(sampleUser, 0, 10);

        assertNotNull(result);
        assertEquals(2, result.getContent().size());
        verify(transactionRepository, times(1)).findByUser(eq(sampleUser), any(Pageable.class));
    }

    @Test
    void testGetTransactionHistoryByTollPlaza() {
        when(transactionRepository.findByTollPlaza(samplePlaza)).thenReturn(Arrays.asList(sampleTransaction));

        List<Transaction> transactions = transactionService.getTransactionHistoryByTollPlaza(samplePlaza);

        assertNotNull(transactions);
        assertEquals(1, transactions.size());
        verify(transactionRepository, times(1)).findByTollPlaza(samplePlaza);
    }

    @Test
    void testGetTransactionHistoryByVehicle() {
        when(transactionRepository.findByVehicle(sampleVehicle)).thenReturn(sampleTransactions);

        List<Transaction> transactions = transactionService.getTransactionHistoryByVehicle(sampleVehicle);

        assertNotNull(transactions);
        assertEquals(2, transactions.size());
        verify(transactionRepository, times(1)).findByVehicle(sampleVehicle);
    }

    @Test
    void testGetRecentTransactionsByUser() {
        Pageable pageable = PageRequest.of(0, 5);
        Page<Transaction> page = new PageImpl<>(sampleTransactions, pageable, sampleTransactions.size());
        when(transactionRepository.findRecentTransactionsByUser(eq(sampleUser), any(Pageable.class))).thenReturn(page);

        List<Transaction> result = transactionService.getRecentTransactionsByUser(sampleUser, 5);

        assertNotNull(result);
        assertEquals(2, result.size());
        verify(transactionRepository, times(1)).findRecentTransactionsByUser(eq(sampleUser), any(Pageable.class));
    }

    @Test
    void testGetTransactionsByStatus() {
        when(transactionRepository.findByPaymentStatus(Transaction.PaymentStatus.COMPLETED))
                .thenReturn(Collections.singletonList(sampleTransaction));

        List<Transaction> result = transactionService.getTransactionsByPaymentStatus(Transaction.PaymentStatus.COMPLETED);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(Transaction.PaymentStatus.COMPLETED, result.get(0).getPaymentStatus());
        verify(transactionRepository, times(1)).findByPaymentStatus(Transaction.PaymentStatus.COMPLETED);
    }

    @Test
    void testGetTransactionCountByUser() {
        when(transactionRepository.countByUser(sampleUser)).thenReturn(2L);

        Long count = transactionService.getTransactionCountByUser(sampleUser);

        assertEquals(2L, count);
        verify(transactionRepository, times(1)).countByUser(sampleUser);
    }

    @Test
    void testGetTotalAmountByUser() {
        when(transactionRepository.sumAmountByUser(sampleUser)).thenReturn(Optional.of(BigDecimal.valueOf(125.0)));

        BigDecimal totalAmount = transactionService.getTotalAmountByUser(sampleUser);

        assertEquals(BigDecimal.valueOf(125.0), totalAmount);
        verify(transactionRepository, times(1)).sumAmountByUser(sampleUser);
    }

    @Test
    void testUpdateTransactionStatusSuccess() {
        when(transactionRepository.findById(1L)).thenReturn(Optional.of(sampleTransaction));
        when(transactionRepository.save(any(Transaction.class))).thenReturn(sampleTransaction);

        Transaction updated = transactionService.updatePaymentStatus(1L, Transaction.PaymentStatus.FAILED);

        assertNotNull(updated);
        assertEquals(Transaction.PaymentStatus.FAILED, updated.getPaymentStatus());
        verify(transactionRepository, times(1)).save(sampleTransaction);
    }

    @Test
    void testUpdateTransactionStatusNotFound() {
        when(transactionRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () ->
                transactionService.updatePaymentStatus(99L, Transaction.PaymentStatus.COMPLETED));

        assertEquals("Transaction not found with id: 99", exception.getMessage());
        verify(transactionRepository, times(0)).save(any());
    }
}
