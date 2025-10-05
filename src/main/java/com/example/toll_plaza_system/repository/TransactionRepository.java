package com.example.toll_plaza_system.repository;

import com.example.toll_plaza_system.dto.TransactionSummary;
import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.entity.TollPlaza;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.entity.Vehicle;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    // ---------------------------------
    // CRUD-derived and finder methods
    // ---------------------------------

    List<Transaction> findByUser(User user);

    Page<Transaction> findByUser(User user, Pageable pageable);

    List<Transaction> findByTollPlaza(TollPlaza tollPlaza);

    Page<Transaction> findByTollPlaza(TollPlaza tollPlaza, Pageable pageable);

    List<Transaction> findByVehicle(Vehicle vehicle);

    Page<Transaction> findByVehicle(Vehicle vehicle, Pageable pageable);

    List<Transaction> findByPaymentStatus(Transaction.PaymentStatus status);

    List<Transaction> findByTransactionType(Transaction.TransactionType type);

    Long countByUser(User user);

    Optional<Transaction> findByTransactionReference(String transactionReference);

    Optional<Transaction> findByPaymentGatewayTransactionId(String paymentGatewayTransactionId);
    
    Optional<Transaction> findByGatewayOrderId(String gatewayOrderId);

    List<Transaction> findByAmountBetween(BigDecimal minAmount, BigDecimal maxAmount);

    @Query("SELECT t FROM Transaction t WHERE t.amount BETWEEN :minAmount AND :maxAmount")
    List<Transaction> findByAmountRange(@Param("minAmount") BigDecimal minAmount,
                                        @Param("maxAmount") BigDecimal maxAmount);

    // Date-range queries
    List<Transaction> findByUserAndTransactionTimeBetween(User user, LocalDateTime start, LocalDateTime end);

    Page<Transaction> findByUserAndTransactionTimeBetween(User user, LocalDateTime start, LocalDateTime end, Pageable pageable);

    List<Transaction> findByTollPlazaAndTransactionTimeBetween(TollPlaza tollPlaza, LocalDateTime start, LocalDateTime end);

    // Recent transactions by user (ordered by transaction time descending)
    Page<Transaction> findByUserOrderByTransactionTimeDesc(User user, Pageable pageable);
    
    // Recent transactions by user without pagination, limited count with ordering
    List<Transaction> findTopByUserOrderByTransactionTimeDesc(User user, Pageable pageable);

    // Global date range (all users/plazas)
    List<Transaction> findByTransactionTimeBetween(LocalDateTime start, LocalDateTime end);

    // By user and payment status
    List<Transaction> findByUserAndPaymentStatus(User user, Transaction.PaymentStatus status);

    // Backward-compatible aliases expected by TransactionService
    @Query("SELECT t FROM Transaction t WHERE t.user = :user AND t.transactionTime BETWEEN :start AND :end")
    List<Transaction> findByUserAndDateRange(@Param("user") User user,
                                             @Param("start") LocalDateTime start,
                                             @Param("end") LocalDateTime end);

    @Query("SELECT t FROM Transaction t WHERE t.tollPlaza = :tollPlaza AND t.transactionTime BETWEEN :start AND :end")
    List<Transaction> findByTollPlazaAndDateRange(@Param("tollPlaza") TollPlaza tollPlaza,
                                                  @Param("start") LocalDateTime start,
                                                  @Param("end") LocalDateTime end);

    @Query("SELECT t FROM Transaction t WHERE t.user = :user " +
           "AND (t.transactionMetadata IS NULL " +
           "OR t.transactionMetadata NOT LIKE '%WALLET_TOPUP%' " +
           "OR t.transactionMetadata = '') " +
           "ORDER BY t.transactionTime DESC")
    Page<Transaction> findRecentTransactionsByUser(@Param("user") User user, Pageable pageable);

    // Sum amount by user
    @Query("SELECT SUM(t.amount) FROM Transaction t WHERE t.user = :user")
    Optional<BigDecimal> sumAmountByUser(@Param("user") User user);

    // Eager fetch relationships for details view
    @Query("SELECT t FROM Transaction t " +
            "LEFT JOIN FETCH t.tollPlaza " +
            "LEFT JOIN FETCH t.vehicle " +
            "WHERE t.user = :user")
    List<Transaction> findTransactionsWithDetailsByUser(@Param("user") User user);

    // Total toll collected by date (H2-compatible date extraction)
    @Query("SELECT new com.example.toll_plaza_system.dto.TransactionSummary(" +
            "function('date', t.transactionTime), SUM(cast(t.amount as double))) " +
            "FROM Transaction t " +
            "WHERE function('date', t.transactionTime) BETWEEN :startDate AND :endDate " +
            "GROUP BY function('date', t.transactionTime) " +
            "ORDER BY function('date', t.transactionTime)")
    List<TransactionSummary> getTotalTollCollectedByDate(@Param("startDate") LocalDate startDate,
                                                         @Param("endDate") LocalDate endDate);

    // Total toll collected by toll plaza
    @Query("SELECT new com.example.toll_plaza_system.dto.TransactionSummary(tp.name, SUM(cast(t.amount as double))) " +
            "FROM Transaction t " +
            "JOIN t.tollPlaza tp " +
            "GROUP BY tp.name " +
            "ORDER BY SUM(cast(t.amount as double)) DESC")
    List<TransactionSummary> getTotalTollCollectedByTollPlaza();

    // Total toll collected by vehicle type
    @Query("SELECT new com.example.toll_plaza_system.dto.TransactionSummary(CAST(v.vehicleType AS string), SUM(cast(t.amount as double))) " +
            "FROM Transaction t " +
            "JOIN t.vehicle v " +
            "GROUP BY v.vehicleType " +
            "ORDER BY SUM(cast(t.amount as double)) DESC")
    List<TransactionSummary> getTotalTollCollectedByVehicleType();

    // Transaction count by date
    @Query("SELECT new com.example.toll_plaza_system.dto.TransactionSummary(" +
            "function('date', t.transactionTime), COUNT(t)) " +
            "FROM Transaction t " +
            "WHERE function('date', t.transactionTime) BETWEEN :startDate AND :endDate " +
            "GROUP BY function('date', t.transactionTime) " +
            "ORDER BY function('date', t.transactionTime)")
    List<TransactionSummary> getTransactionCountByDate(@Param("startDate") LocalDate startDate,
                                                       @Param("endDate") LocalDate endDate);

    // Transaction count by toll plaza
    @Query("SELECT new com.example.toll_plaza_system.dto.TransactionSummary(tp.name, COUNT(t)) " +
            "FROM Transaction t " +
            "JOIN t.tollPlaza tp " +
            "GROUP BY tp.name " +
            "ORDER BY COUNT(t) DESC")
    List<TransactionSummary> getTransactionCountByTollPlaza();
    
    // Filter for original user transactions (exclude test/system transactions and wallet top-ups)
    @Query("SELECT t FROM Transaction t " +
            "WHERE t.user IS NOT NULL " +
            "AND t.tollPlaza IS NOT NULL " +
            "AND t.vehicle IS NOT NULL " +
            "AND t.transactionType = 'TOLL_PAYMENT' " +
            "AND t.paymentStatus IN ('COMPLETED', 'PENDING', 'FAILED') " +
            "AND t.user.username NOT IN ('johndoe', 'janesmith', 'mikejohnson', 'budhemiraj1006') " +
            "AND (t.transactionMetadata IS NULL " +
            "OR t.transactionMetadata NOT LIKE '%WALLET_TOPUP%' " +
            "OR t.transactionMetadata = '') " +
            "ORDER BY t.transactionTime DESC")
    List<Transaction> findOriginalUserTransactions();
    
    // Filter for original user transactions with pagination (exclude test/system transactions and wallet top-ups)
    @Query("SELECT t FROM Transaction t " +
            "WHERE t.user IS NOT NULL " +
            "AND t.tollPlaza IS NOT NULL " +
            "AND t.vehicle IS NOT NULL " +
            "AND t.transactionType = 'TOLL_PAYMENT' " +
            "AND t.paymentStatus IN ('COMPLETED', 'PENDING', 'FAILED') " +
            "AND t.user.username NOT IN ('johndoe', 'janesmith', 'mikejohnson', 'budhemiraj1006') " +
            "AND (t.transactionMetadata IS NULL " +
            "OR t.transactionMetadata NOT LIKE '%WALLET_TOPUP%' " +
            "OR t.transactionMetadata = '') " +
            "ORDER BY t.transactionTime DESC")
    Page<Transaction> findOriginalUserTransactions(Pageable pageable);
    
    // Count original user transactions (exclude wallet top-ups)
    @Query("SELECT COUNT(t) FROM Transaction t " +
            "WHERE t.user IS NOT NULL " +
            "AND t.tollPlaza IS NOT NULL " +
            "AND t.vehicle IS NOT NULL " +
            "AND t.transactionType = 'TOLL_PAYMENT' " +
            "AND t.paymentStatus IN ('COMPLETED', 'PENDING', 'FAILED') " +
            "AND t.user.username NOT IN ('johndoe', 'janesmith', 'mikejohnson', 'budhemiraj1006') " +
            "AND (t.transactionMetadata IS NULL " +
            "OR t.transactionMetadata NOT LIKE '%WALLET_TOPUP%' " +
            "OR t.transactionMetadata = '')")
    Long countOriginalUserTransactions();
    
    // Get recent user transactions for admin dashboard (including all valid statuses, exclude wallet top-ups)
    @Query("SELECT t FROM Transaction t " +
            "WHERE t.user IS NOT NULL " +
            "AND t.tollPlaza IS NOT NULL " +
            "AND t.vehicle IS NOT NULL " +
            "AND t.transactionType = 'TOLL_PAYMENT' " +
            "AND t.paymentStatus IN ('COMPLETED', 'PENDING', 'FAILED') " +
            "AND t.user.username NOT IN ('johndoe', 'janesmith', 'mikejohnson', 'budhemiraj1006') " +
            "AND (t.transactionMetadata IS NULL " +
            "OR t.transactionMetadata NOT LIKE '%WALLET_TOPUP%' " +
            "OR t.transactionMetadata = '') " +
            "ORDER BY t.transactionTime DESC")
    Page<Transaction> findRecentUserTransactions(Pageable pageable);
    
    // Additional methods needed for admin dashboard
    List<Transaction> findByTransactionTimeBetweenAndPaymentStatus(
            LocalDateTime start, LocalDateTime end, Transaction.PaymentStatus status);
    
    long countByTransactionTimeBetweenAndPaymentStatus(
            LocalDateTime start, LocalDateTime end, Transaction.PaymentStatus status);
    
    List<Transaction> findByTransactionTimeAfterOrderByTransactionTimeDesc(LocalDateTime after);
    
    // Method for finding transactions by toll plaza ID and payment status
    List<Transaction> findByTollPlazaIdAndPaymentStatus(Long tollPlazaId, Transaction.PaymentStatus paymentStatus);
}
