package com.example.toll_plaza_system.repository;

import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.entity.WalletTransaction;
import com.example.toll_plaza_system.entity.WalletTransaction.WalletTransactionStatus;
import com.example.toll_plaza_system.entity.WalletTransaction.WalletTransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {

    // Find by transaction ID
    Optional<WalletTransaction> findByTransactionId(String transactionId);

    // Find by user
    List<WalletTransaction> findByUserOrderByCreatedAtDesc(User user);
    Page<WalletTransaction> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);

    // Find by user and status
    List<WalletTransaction> findByUserAndStatus(User user, WalletTransactionStatus status);
    Page<WalletTransaction> findByUserAndStatus(User user, WalletTransactionStatus status, Pageable pageable);

    // Find by user and transaction type
    List<WalletTransaction> findByUserAndTransactionType(User user, WalletTransactionType transactionType);
    Page<WalletTransaction> findByUserAndTransactionType(User user, WalletTransactionType transactionType, Pageable pageable);

    // Find by user and date range
    @Query("SELECT wt FROM WalletTransaction wt WHERE wt.user = :user AND wt.createdAt BETWEEN :startDate AND :endDate ORDER BY wt.createdAt DESC")
    List<WalletTransaction> findByUserAndDateRange(@Param("user") User user, 
                                                   @Param("startDate") LocalDateTime startDate, 
                                                   @Param("endDate") LocalDateTime endDate);

    @Query("SELECT wt FROM WalletTransaction wt WHERE wt.user = :user AND wt.createdAt BETWEEN :startDate AND :endDate ORDER BY wt.createdAt DESC")
    Page<WalletTransaction> findByUserAndDateRange(@Param("user") User user, 
                                                   @Param("startDate") LocalDateTime startDate, 
                                                   @Param("endDate") LocalDateTime endDate, 
                                                   Pageable pageable);

    // Find by gateway transaction ID
    Optional<WalletTransaction> findByGatewayTransactionId(String gatewayTransactionId);

    // Find by gateway order ID
    Optional<WalletTransaction> findByGatewayOrderId(String gatewayOrderId);

    // Find by reference transaction ID
    List<WalletTransaction> findByReferenceTransactionId(String referenceTransactionId);

    // Find recent transactions by user
    @Query("SELECT wt FROM WalletTransaction wt WHERE wt.user = :user ORDER BY wt.createdAt DESC")
    Page<WalletTransaction> findRecentByUser(@Param("user") User user, Pageable pageable);

    // Get wallet balance calculations
    @Query("SELECT SUM(CASE WHEN wt.transactionType IN ('TOP_UP', 'REFUND', 'TRANSFER_IN') THEN wt.amount ELSE -wt.amount END) " +
           "FROM WalletTransaction wt WHERE wt.user = :user AND wt.status = 'COMPLETED'")
    BigDecimal calculateWalletBalance(@Param("user") User user);

    @Query("SELECT SUM(wt.amount) FROM WalletTransaction wt WHERE wt.user = :user AND wt.transactionType IN ('TOP_UP', 'REFUND', 'TRANSFER_IN') AND wt.status = 'COMPLETED'")
    BigDecimal getTotalCredits(@Param("user") User user);

    @Query("SELECT SUM(wt.amount) FROM WalletTransaction wt WHERE wt.user = :user AND wt.transactionType IN ('DEDUCTION', 'TRANSFER_OUT') AND wt.status = 'COMPLETED'")
    BigDecimal getTotalDebits(@Param("user") User user);

    // Count transactions by user and status
    long countByUserAndStatus(User user, WalletTransactionStatus status);

    // Count transactions by user and type
    long countByUserAndTransactionType(User user, WalletTransactionType transactionType);

    // Find pending top-up transactions
    @Query("SELECT wt FROM WalletTransaction wt WHERE wt.transactionType = 'TOP_UP' AND wt.status = 'PENDING' ORDER BY wt.createdAt DESC")
    List<WalletTransaction> findPendingTopUps();

    // Find failed transactions for retry
    @Query("SELECT wt FROM WalletTransaction wt WHERE wt.status = 'FAILED' AND wt.createdAt > :since ORDER BY wt.createdAt DESC")
    List<WalletTransaction> findFailedTransactionsSince(@Param("since") LocalDateTime since);

    // Find transactions by toll plaza (for reporting)
    @Query("SELECT wt FROM WalletTransaction wt WHERE wt.tollPlazaId = :tollPlazaId AND wt.transactionType = 'DEDUCTION' AND wt.status = 'COMPLETED' ORDER BY wt.createdAt DESC")
    List<WalletTransaction> findTollPaymentsByPlaza(@Param("tollPlazaId") Long tollPlazaId);

    @Query("SELECT wt FROM WalletTransaction wt WHERE wt.tollPlazaId = :tollPlazaId AND wt.transactionType = 'DEDUCTION' AND wt.status = 'COMPLETED' ORDER BY wt.createdAt DESC")
    Page<WalletTransaction> findTollPaymentsByPlaza(@Param("tollPlazaId") Long tollPlazaId, Pageable pageable);

    // Find transactions by vehicle
    @Query("SELECT wt FROM WalletTransaction wt WHERE wt.vehicleId = :vehicleId ORDER BY wt.createdAt DESC")
    List<WalletTransaction> findByVehicle(@Param("vehicleId") Long vehicleId);

    // Admin queries - find all transactions by type and status
    List<WalletTransaction> findByTransactionTypeAndStatusOrderByCreatedAtDesc(WalletTransactionType transactionType, WalletTransactionStatus status);

    // Admin queries - find transactions requiring attention
    @Query("SELECT wt FROM WalletTransaction wt WHERE wt.status = 'PENDING' AND wt.createdAt < :threshold ORDER BY wt.createdAt ASC")
    List<WalletTransaction> findStuckPendingTransactions(@Param("threshold") LocalDateTime threshold);

    // Monthly statistics
    @Query("SELECT wt.transactionType, SUM(wt.amount), COUNT(wt) FROM WalletTransaction wt " +
           "WHERE wt.user = :user AND wt.status = 'COMPLETED' AND wt.createdAt BETWEEN :startDate AND :endDate " +
           "GROUP BY wt.transactionType")
    List<Object[]> getMonthlyStatsByUser(@Param("user") User user, 
                                         @Param("startDate") LocalDateTime startDate, 
                                         @Param("endDate") LocalDateTime endDate);

    // System-wide statistics
    @Query("SELECT wt.transactionType, COUNT(wt), SUM(wt.amount) FROM WalletTransaction wt " +
           "WHERE wt.status = 'COMPLETED' AND wt.createdAt BETWEEN :startDate AND :endDate " +
           "GROUP BY wt.transactionType")
    List<Object[]> getSystemWideStats(@Param("startDate") LocalDateTime startDate, 
                                      @Param("endDate") LocalDateTime endDate);

    // Find duplicate transactions (prevention)
    @Query("SELECT COUNT(wt) FROM WalletTransaction wt WHERE wt.user = :user AND wt.amount = :amount " +
           "AND wt.transactionType = :type AND wt.createdAt > :since")
    long countSimilarRecentTransactions(@Param("user") User user, 
                                        @Param("amount") BigDecimal amount, 
                                        @Param("type") WalletTransactionType type, 
                                        @Param("since") LocalDateTime since);

    // Cleanup old failed transactions
    @Query("DELETE FROM WalletTransaction wt WHERE wt.status = 'FAILED' AND wt.createdAt < :threshold")
    void deleteOldFailedTransactions(@Param("threshold") LocalDateTime threshold);

    // Find transactions needing reconciliation
    @Query("SELECT wt FROM WalletTransaction wt WHERE wt.paymentGateway IN ('RAZORPAY', 'STRIPE') " +
           "AND wt.status = 'PENDING' AND wt.createdAt < :threshold ORDER BY wt.createdAt ASC")
    List<WalletTransaction> findTransactionsNeedingReconciliation(@Param("threshold") LocalDateTime threshold);
}