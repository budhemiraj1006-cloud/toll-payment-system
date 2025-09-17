package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.entity.Transaction.PaymentStatus;
import com.example.toll_plaza_system.entity.Transaction.TransactionType;
import com.example.toll_plaza_system.entity.TollPlaza;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.entity.Vehicle;
import com.example.toll_plaza_system.repository.TransactionRepository;
import com.example.toll_plaza_system.repository.TollPlazaRepository;
import com.example.toll_plaza_system.repository.VehicleRepository;
import com.example.toll_plaza_system.repository.UserRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class TransactionService {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private TollPlazaRepository tollPlazaRepository;

    @Autowired
    private UserRepository userRepository;

    // ---------------------------
    // CRUD
    // ---------------------------
    public Transaction saveTransaction(Transaction transaction) {
        if (transaction.getTransactionTime() == null) {
            transaction.setTransactionTime(LocalDateTime.now());
        }
        if (transaction.getPaymentStatus() == null) {
            transaction.setPaymentStatus(PaymentStatus.PENDING);
        }
        return transactionRepository.save(transaction);
    }

    public Optional<Transaction> findTransactionById(Long id) {
        return transactionRepository.findById(id);
    }

    public List<Transaction> findAllTransactions() {
        return transactionRepository.findAll();
    }

    public void deleteTransaction(Long id) {
        transactionRepository.deleteById(id);
    }

    // ---------------------------
    // Custom Operations
    // ---------------------------

    public Transaction createTransaction(BigDecimal amount, TransactionType type,
                                         Long userId, Long tollPlazaId, Long vehicleId) {
        Optional<User> user = userRepository.findById(userId);
        Optional<TollPlaza> tollPlaza = tollPlazaRepository.findById(tollPlazaId);
        Optional<Vehicle> vehicle = vehicleRepository.findById(vehicleId);

        if (user.isPresent() && tollPlaza.isPresent() && vehicle.isPresent()) {
            Transaction transaction = new Transaction(amount, type,
                    user.get(), tollPlaza.get(), vehicle.get());
            return transactionRepository.save(transaction);
        }
        throw new RuntimeException("User, TollPlaza, or Vehicle not found");
    }

    // ---------------------------
    // History / Queries
    // ---------------------------

    public List<Transaction> getTransactionHistoryByUser(User user) {
        return transactionRepository.findByUser(user);
    }

    public Page<Transaction> getTransactionHistoryByUser(User user, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("transactionTime").descending());
        return transactionRepository.findByUser(user, pageable);
    }

    public List<Transaction> getTransactionHistoryByTollPlaza(TollPlaza tollPlaza) {
        return transactionRepository.findByTollPlaza(tollPlaza);
    }

    public Page<Transaction> getTransactionHistoryByTollPlaza(TollPlaza tollPlaza, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("transactionTime").descending());
        return transactionRepository.findByTollPlaza(tollPlaza, pageable);
    }

    public List<Transaction> getTransactionHistoryByVehicle(Vehicle vehicle) {
        return transactionRepository.findByVehicle(vehicle);
    }

    public Page<Transaction> getTransactionHistoryByVehicle(Vehicle vehicle, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("transactionTime").descending());
        return transactionRepository.findByVehicle(vehicle, pageable);
    }

    public List<Transaction> getTransactionHistoryByUserAndDateRange(User user,
                                                                     LocalDateTime startDate,
                                                                     LocalDateTime endDate) {
        return transactionRepository.findByUserAndDateRange(user, startDate, endDate);
    }

    public Page<Transaction> getTransactionHistoryByUserAndDateRange(User user,
                                                                     LocalDateTime startDate,
                                                                     LocalDateTime endDate,
                                                                     int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return transactionRepository.findByUserAndTransactionTimeBetween(user, startDate, endDate, pageable);
    }

    public List<Transaction> getTransactionHistoryByTollPlazaAndDateRange(TollPlaza tollPlaza,
                                                                          LocalDateTime startDate,
                                                                          LocalDateTime endDate) {
        return transactionRepository.findByTollPlazaAndDateRange(tollPlaza, startDate, endDate);
    }

    public List<Transaction> getRecentTransactionsByUser(User user, int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        return transactionRepository.findRecentTransactionsByUser(user, pageable).getContent();
    }

    public List<Transaction> getTransactionsByPaymentStatus(PaymentStatus status) {
        return transactionRepository.findByPaymentStatus(status);
    }

    public List<Transaction> getTransactionsByTransactionType(TransactionType type) {
        return transactionRepository.findByTransactionType(type);
    }

    public List<Transaction> getTransactionsWithDetailsByUser(User user) {
        return transactionRepository.findTransactionsWithDetailsByUser(user);
    }

    public Long getTransactionCountByUser(User user) {
        return transactionRepository.countByUser(user);
    }

    public BigDecimal getTotalAmountByUser(User user) {
        return transactionRepository.sumAmountByUser(user).orElse(BigDecimal.ZERO);
    }

    public Optional<Transaction> getTransactionByReference(String transactionReference) {
        return transactionRepository.findByTransactionReference(transactionReference);
    }

    public List<Transaction> getTransactionsByAmountRange(BigDecimal minAmount, BigDecimal maxAmount) {
        return transactionRepository.findByAmountRange(minAmount, maxAmount);
    }

    public Transaction updatePaymentStatus(Long transactionId, PaymentStatus status) {
        Optional<Transaction> optionalTransaction = transactionRepository.findById(transactionId);
        if (optionalTransaction.isPresent()) {
            Transaction transaction = optionalTransaction.get();
            transaction.setPaymentStatus(status);
            return transactionRepository.save(transaction);
        }
        throw new RuntimeException("Transaction not found with id: " + transactionId);
    }
    
    // ---------------------------
    // Original User Transactions (for Admin Dashboard)
    // ---------------------------
    
    /**
     * Get all original user transactions (excludes test/system transactions)
     * @return List of genuine user transactions
     */
    public List<Transaction> findOriginalUserTransactions() {
        Pageable allPages = Pageable.unpaged();
        return transactionRepository.findRecentUserTransactions(allPages).getContent();
    }
    
    /**
     * Get original user transactions with pagination
     * @param page Page number (0-based)
     * @param size Page size
     * @return Page of genuine user transactions
     */
    public Page<Transaction> findOriginalUserTransactions(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return transactionRepository.findRecentUserTransactions(pageable);
    }
    
    /**
     * Get recent user transactions for admin dashboard (including PENDING)
     * @param page Page number (0-based)
     * @param size Page size
     * @return Page of recent user transactions including PENDING ones
     */
    public Page<Transaction> findRecentUserTransactions(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return transactionRepository.findRecentUserTransactions(pageable);
    }
    
    /**
     * Count total original user transactions
     * @return Count of genuine user transactions
     */
    public Long countOriginalUserTransactions() {
        return transactionRepository.countOriginalUserTransactions();
    }
    
    /**
     * Find transaction by payment gateway transaction ID
     * @param paymentGatewayTransactionId The payment gateway transaction ID
     * @return Optional Transaction
     */
    public Optional<Transaction> findByPaymentGatewayTransactionId(String paymentGatewayTransactionId) {
        return transactionRepository.findByPaymentGatewayTransactionId(paymentGatewayTransactionId);
    }
}
