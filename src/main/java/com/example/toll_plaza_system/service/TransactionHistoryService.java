package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.repository.TransactionRepository;
import com.example.toll_plaza_system.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
public class TransactionHistoryService {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * Get all transactions for a specific user
     */
    public List<Transaction> getTransactionHistoryByUserId(Long userId) {
        Optional<User> user = userRepository.findById(userId);
        return user.map(transactionRepository::findByUser).orElse(Collections.emptyList());
    }

    /**
     * Get transactions within a specific date range (all users)
     */
    public List<Transaction> getTransactionHistoryByDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        return transactionRepository.findByTransactionTimeBetween(startDate, endDate);
    }

    /**
     * Get user transactions by status
     */
    public List<Transaction> getUserTransactionsByStatus(Long userId, Transaction.PaymentStatus status) {
        Optional<User> user = userRepository.findById(userId);
        return user.map(u -> transactionRepository.findByUserAndPaymentStatus(u, status))
                .orElse(Collections.emptyList());
    }

    /**
     * Get transaction by ID
     */
    public Optional<Transaction> getTransactionById(Long transactionId) {
        return transactionRepository.findById(transactionId);
    }

    /**
     * Get all transactions
     */
    public List<Transaction> getAllTransactions() {
        return transactionRepository.findAll();
    }

    /**
     * Get recent transactions for a user (last 10)
     */
    public List<Transaction> getRecentUserTransactions(Long userId) {
        Optional<User> user = userRepository.findById(userId);
        return user.map(u -> transactionRepository.findRecentTransactionsByUser(u, PageRequest.of(0, 10)).getContent())
                .orElse(Collections.emptyList());
    }

    /**
     * Count total transactions for a user
     */
    public Long countUserTransactions(Long userId) {
        Optional<User> user = userRepository.findById(userId);
        return user.map(transactionRepository::countByUser).orElse(0L);
    }

    /**
     * Get successful transactions for a user
     */
    public List<Transaction> getSuccessfulUserTransactions(Long userId) {
        return getUserTransactionsByStatus(userId, Transaction.PaymentStatus.COMPLETED);
    }

    /**
     * Get failed transactions for a user
     */
    public List<Transaction> getFailedUserTransactions(Long userId) {
        return getUserTransactionsByStatus(userId, Transaction.PaymentStatus.FAILED);
    }
}