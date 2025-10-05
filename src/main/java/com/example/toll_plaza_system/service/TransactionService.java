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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class TransactionService {
    
    private static final Logger logger = LoggerFactory.getLogger(TransactionService.class);

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private TollPlazaRepository tollPlazaRepository;

    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private EmailService emailService;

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
            PaymentStatus previousStatus = transaction.getPaymentStatus();
            transaction.setPaymentStatus(status);
            Transaction savedTransaction = transactionRepository.save(transaction);
            
            // Send email notifications based on status change
            sendEmailOnStatusChange(savedTransaction, previousStatus, status);
            
            return savedTransaction;
        }
        throw new RuntimeException("Transaction not found with id: " + transactionId);
    }

    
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
    
    /**
     * Process refund for a transaction and send notification email
     */
    public Transaction processRefund(Long transactionId, String refundReason) {
        Optional<Transaction> optionalTransaction = transactionRepository.findById(transactionId);
        if (optionalTransaction.isPresent()) {
            Transaction transaction = optionalTransaction.get();
            
            if (transaction.getPaymentStatus() == PaymentStatus.COMPLETED) {
                String refundId = "REF" + System.currentTimeMillis();
                BigDecimal refundAmount = transaction.getAmount();
                
                transaction.processRefund(refundId, refundAmount, refundReason);
                Transaction savedTransaction = transactionRepository.save(transaction);
                
                // Send refund notification email
                sendRefundNotificationEmail(savedTransaction);
                
                return savedTransaction;
            } else {
                throw new RuntimeException("Cannot refund transaction that is not completed");
            }
        }
        throw new RuntimeException("Transaction not found with id: " + transactionId);
    }
    
    /**
     * Process partial or full refund for a transaction with custom amount
     * @param transactionId The transaction ID to refund
     * @param refundAmount The amount to refund (null for full refund)
     * @param refundReason The reason for refund
     * @return Updated transaction
     */
    public Transaction processRefundWithAmount(Long transactionId, BigDecimal refundAmount, String refundReason) {
        Optional<Transaction> optionalTransaction = transactionRepository.findById(transactionId);
        if (optionalTransaction.isPresent()) {
            Transaction transaction = optionalTransaction.get();
            
            // Validate transaction can be refunded
            PaymentStatus status = transaction.getPaymentStatus();
            if (status != PaymentStatus.COMPLETED && status != PaymentStatus.FAILED) {
                throw new RuntimeException("Cannot refund transaction that is not completed or failed. Current status: " + status);
            }
            
            if (transaction.isRefunded()) {
                throw new RuntimeException("Transaction has already been refunded");
            }
            
            // Determine refund amount
            BigDecimal actualRefundAmount = refundAmount != null ? refundAmount : transaction.getAmount();
            
            // Validate refund amount
            if (actualRefundAmount.compareTo(BigDecimal.ZERO) <= 0) {
                throw new RuntimeException("Refund amount must be greater than zero");
            }
            
            if (actualRefundAmount.compareTo(transaction.getAmount()) > 0) {
                throw new RuntimeException("Refund amount cannot exceed original transaction amount");
            }
            
            String refundId = "REF" + System.currentTimeMillis();
            transaction.processRefund(refundId, actualRefundAmount, refundReason);
            Transaction savedTransaction = transactionRepository.save(transaction);
            
            // Send refund notification email
            sendRefundNotificationEmail(savedTransaction);
            
            logger.info("Processed refund for transaction ID: {}, Amount: {}, Reason: {}", 
                       transactionId, actualRefundAmount, refundReason);
            
            return savedTransaction;
        }
        throw new RuntimeException("Transaction not found with id: " + transactionId);
    }
    
    /**
     * Check if a transaction can be refunded
     * @param transactionId The transaction ID to check
     * @return RefundEligibility object with eligibility status and reason
     */
    public RefundEligibility checkRefundEligibility(Long transactionId) {
        Optional<Transaction> optionalTransaction = transactionRepository.findById(transactionId);
        if (optionalTransaction.isEmpty()) {
            return new RefundEligibility(false, "Transaction not found", null);
        }
        
        Transaction transaction = optionalTransaction.get();
        
        // Check if already refunded
        if (transaction.isRefunded()) {
            return new RefundEligibility(false, "Transaction has already been refunded", transaction.getRefundAmount());
        }
        
        // Check payment status - allow refunds for COMPLETED or FAILED transactions
        PaymentStatus status = transaction.getPaymentStatus();
        if (status != PaymentStatus.COMPLETED && status != PaymentStatus.FAILED) {
            return new RefundEligibility(false, "Transaction must be completed or failed to be refunded. Current status: " + status, null);
        }
        
        // For failed transactions, check if money was potentially debited
        if (status == PaymentStatus.FAILED) {
            // Check if there's evidence of payment processing (gateway IDs or specific failure reasons)
            boolean hasGatewayId = transaction.getPaymentGatewayTransactionId() != null || transaction.getGatewayPaymentId() != null;
            boolean isSystemFailure = transaction.getFailureReason() != null && 
                (transaction.getFailureReason().toLowerCase().contains("system") ||
                 transaction.getFailureReason().toLowerCase().contains("network") ||
                 transaction.getFailureReason().toLowerCase().contains("timeout") ||
                 transaction.getFailureReason().toLowerCase().contains("gateway") ||
                 !transaction.getFailureReason().toLowerCase().contains("cancel"));
            
            if (!hasGatewayId && !isSystemFailure) {
                return new RefundEligibility(false, "Failed transaction does not appear to have been debited", null);
            }
        }
        
        // For completed transactions, check if payment gateway information exists
        if (status == PaymentStatus.COMPLETED && 
            (transaction.getPaymentGateway() == null || transaction.getPaymentGatewayTransactionId() == null)) {
            return new RefundEligibility(false, "No payment gateway information available for refund", null);
        }
        
        // Check transaction age (optional business rule - e.g., no refunds after 90 days)
        if (transaction.getTransactionTime() != null && 
            transaction.getTransactionTime().isBefore(LocalDateTime.now().minusDays(90))) {
            return new RefundEligibility(false, "Transaction is too old for refund (>90 days)", null);
        }
        
        return new RefundEligibility(true, "Transaction is eligible for refund", transaction.getAmount());
    }
    
    /**
     * Get all refundable transactions
     * @return List of transactions that can be refunded
     */
    public List<Transaction> getRefundableTransactions() {
        return transactionRepository.findByPaymentStatus(PaymentStatus.COMPLETED)
                .stream()
                .filter(tx -> !tx.isRefunded())
                .filter(tx -> tx.getPaymentGateway() != null && tx.getPaymentGatewayTransactionId() != null)
                .filter(tx -> tx.getTransactionTime() == null || 
                             tx.getTransactionTime().isAfter(LocalDateTime.now().minusDays(90)))
                .collect(java.util.stream.Collectors.toList());
    }
    
    /**
     * Inner class for refund eligibility response
     */
    public static class RefundEligibility {
        private final boolean eligible;
        private final String reason;
        private final BigDecimal maxRefundAmount;
        
        public RefundEligibility(boolean eligible, String reason, BigDecimal maxRefundAmount) {
            this.eligible = eligible;
            this.reason = reason;
            this.maxRefundAmount = maxRefundAmount;
        }
        
        public boolean isEligible() { return eligible; }
        public String getReason() { return reason; }
        public BigDecimal getMaxRefundAmount() { return maxRefundAmount; }
    }
    
    /**
     * Send email notifications based on transaction status changes
     */
    private void sendEmailOnStatusChange(Transaction transaction, PaymentStatus previousStatus, PaymentStatus newStatus) {
        try {
            // Send email based on new status
            switch (newStatus) {
                case COMPLETED:
                    if (previousStatus != PaymentStatus.COMPLETED) {
                        sendPaymentSuccessEmail(transaction);
                    }
                    break;
                case FAILED:
                    if (previousStatus != PaymentStatus.FAILED) {
                        sendPaymentFailureEmail(transaction);
                    }
                    break;
                case REFUNDED:
                    if (previousStatus != PaymentStatus.REFUNDED) {
                        sendRefundNotificationEmail(transaction);
                    }
                    break;
                case CANCELLED:
                    // Could add cancellation email notification here if needed
                    logger.info("Transaction {} was cancelled", transaction.getId());
                    break;
                default:
                    // No email notification for PENDING or other statuses
                    break;
            }
        } catch (Exception e) {
            logger.error("Failed to send email notification for transaction status change: {}", transaction.getId(), e);
        }
    }
    
    /**
     * Send payment success email notification to user
     */
    private void sendPaymentSuccessEmail(Transaction transaction) {
        try {
            if (transaction.getUser() != null && transaction.getUser().getEmail() != null) {
                String userEmail = transaction.getUser().getEmail();
                String fullName = transaction.getUser().getFullName();
                String transactionId = transaction.getTransactionReference();
                String transactionDate = transaction.getTransactionTime().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy hh:mm a"));
                Double amount = transaction.getAmount().doubleValue();
                String tollPlazaName = transaction.getTollPlaza() != null ? transaction.getTollPlaza().getName() : "N/A";
                String location = transaction.getTollPlaza() != null ? transaction.getTollPlaza().getLocation() : "N/A";
                String state = transaction.getTollPlaza() != null ? transaction.getTollPlaza().getState() : "N/A";
                String vehicleNumber = transaction.getVehicle() != null ? transaction.getVehicle().getLicensePlate() : "N/A";
                
                emailService.sendPaymentSuccessEmail(
                    userEmail, fullName, transactionId, transactionDate, amount, 
                    tollPlazaName, location, state, vehicleNumber
                );
                
                logger.info("Payment success email sent to user: {}", userEmail);
            }
        } catch (Exception e) {
            logger.error("Failed to send payment success email for transaction: {}", transaction.getId(), e);
        }
    }
    
    /**
     * Send payment failure email notification to user
     */
    private void sendPaymentFailureEmail(Transaction transaction) {
        try {
            if (transaction.getUser() != null && transaction.getUser().getEmail() != null) {
                String userEmail = transaction.getUser().getEmail();
                String fullName = transaction.getUser().getFullName();
                String transactionId = transaction.getTransactionReference();
                String transactionDate = transaction.getTransactionTime().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy hh:mm a"));
                Double amount = transaction.getAmount().doubleValue();
                String tollPlazaName = transaction.getTollPlaza() != null ? transaction.getTollPlaza().getName() : "N/A";
                String location = transaction.getTollPlaza() != null ? transaction.getTollPlaza().getLocation() : "N/A";
                String state = transaction.getTollPlaza() != null ? transaction.getTollPlaza().getState() : "N/A";
                String vehicleNumber = transaction.getVehicle() != null ? transaction.getVehicle().getLicensePlate() : "N/A";
                String failureReason = transaction.getFailureReason() != null ? transaction.getFailureReason() : "Payment processing failed";
                String refundStatus = "No refund required";
                
                // Check if refund is applicable
                if (transaction.getRefundAmount() != null && transaction.getRefundAmount().compareTo(BigDecimal.ZERO) > 0) {
                    refundStatus = "Refund will be processed within 3-5 business days";
                }
                
                emailService.sendPaymentFailureEmail(
                    userEmail, fullName, transactionId, transactionDate, amount, 
                    tollPlazaName, location, state, vehicleNumber, failureReason, refundStatus
                );
                
                logger.info("Payment failure email sent to user: {}", userEmail);
            }
        } catch (Exception e) {
            logger.error("Failed to send payment failure email for transaction: {}", transaction.getId(), e);
        }
    }
    
    /**
     * Send refund notification email to user
     */
    private void sendRefundNotificationEmail(Transaction transaction) {
        try {
            if (transaction.getUser() != null && transaction.getUser().getEmail() != null && 
                transaction.getRefundProcessedAt() != null) {
                String userEmail = transaction.getUser().getEmail();
                String fullName = transaction.getUser().getFullName();
                String refundId = transaction.getRefundId();
                String refundDate = transaction.getRefundProcessedAt().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy hh:mm a"));
                Double refundAmount = transaction.getRefundAmount().doubleValue();
                String refundMethod = "Original Payment Method";
                String refundReason = transaction.getRefundReason() != null ? transaction.getRefundReason() : "Payment refund";
                String originalTransactionId = transaction.getTransactionReference();
                String originalTransactionDate = transaction.getTransactionTime().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy hh:mm a"));
                Double originalAmount = transaction.getAmount().doubleValue();
                String tollPlazaName = transaction.getTollPlaza() != null ? transaction.getTollPlaza().getName() : "N/A";
                String expectedCreditDate = transaction.getRefundProcessedAt().plusDays(5).format(DateTimeFormatter.ofPattern("MMMM dd, yyyy"));
                
                emailService.sendRefundNotificationEmail(
                    userEmail, fullName, refundId, refundDate, refundAmount, refundMethod,
                    refundReason, originalTransactionId, originalTransactionDate, originalAmount,
                    tollPlazaName, expectedCreditDate
                );
                
                logger.info("Refund notification email sent to user: {}", userEmail);
            }
        } catch (Exception e) {
            logger.error("Failed to send refund notification email for transaction: {}", transaction.getId(), e);
        }
    }
}
