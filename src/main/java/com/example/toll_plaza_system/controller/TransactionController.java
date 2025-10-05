package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.entity.Transaction.PaymentStatus;
import com.example.toll_plaza_system.entity.Transaction.TransactionType;
import com.example.toll_plaza_system.repository.UserRepository;
import com.example.toll_plaza_system.repository.TollPlazaRepository;
import com.example.toll_plaza_system.repository.VehicleRepository;
import com.example.toll_plaza_system.service.TransactionService;import com.example.toll_plaza_system.service.RealTimeTransactionService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/transactions")
@CrossOrigin(origins = "*")
public class TransactionController {

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TollPlazaRepository tollPlazaRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private RealTimeTransactionService realTimeTransactionService;

    // -------------------------
    // Create Transaction
    // -------------------------
    @PostMapping
    public ResponseEntity<Transaction> createTransaction(@RequestBody CreateTransactionRequest request) {
        try {
            Transaction transaction = transactionService.createTransaction(
                    request.getAmount(),
                    request.getTransactionType(),
                    request.getUserId(),
                    request.getTollPlazaId(),
                    request.getVehicleId()
            );
            
            // Broadcast real-time transaction creation
            try {
                realTimeTransactionService.broadcastTransactionCreated(transaction);
                realTimeTransactionService.sendUserNotification(
                    transaction.getUser() != null ? transaction.getUser().getId() : null,
                    "New transaction created: " + transaction.getAmount(),
                    "TRANSACTION_CREATED"
                );
            } catch (Exception rtEx) {
                // Log but don't fail the transaction creation
                System.err.println("Failed to broadcast transaction creation: " + rtEx.getMessage());
            }
            
            return new ResponseEntity<>(transaction, HttpStatus.CREATED);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // -------------------------
    // Basic CRUD
    // -------------------------
    @GetMapping("/{id}")
    public ResponseEntity<Transaction> getTransactionById(@PathVariable Long id) {
        return transactionService.findTransactionById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<List<Transaction>> getAllTransactions(
            @RequestParam(defaultValue = "false") boolean originalOnly,
            @RequestParam(defaultValue = "0") int limit) {
        
        if (originalOnly) {
            // For admin dashboard - show only original user transactions
            if (limit > 0) {
                Pageable pageable = PageRequest.of(0, limit);
                return ResponseEntity.ok(transactionService.findOriginalUserTransactions(0, limit).getContent());
            } else {
                return ResponseEntity.ok(transactionService.findOriginalUserTransactions());
            }
        } else {
            // Default behavior - show all transactions
            List<Transaction> allTransactions = transactionService.findAllTransactions();
            if (limit > 0 && limit < allTransactions.size()) {
                return ResponseEntity.ok(allTransactions.subList(0, limit));
            }
            return ResponseEntity.ok(allTransactions);
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTransaction(@PathVariable Long id) {
        transactionService.deleteTransaction(id);
        return ResponseEntity.noContent().build();
    }

    // -------------------------
    // History Endpoints (Entities + DTOs)
    // -------------------------
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Transaction>> getTransactionsByUserId(@PathVariable Long userId) {
        return userRepository.findById(userId)
                .map(user -> ResponseEntity.ok(transactionService.getTransactionHistoryByUser(user)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/user/{userId}/paginated")
    public ResponseEntity<Page<Transaction>> getTransactionsByUserIdPaginated(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return userRepository.findById(userId)
                .map(user -> ResponseEntity.ok(transactionService.getTransactionHistoryByUser(user, page, size)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/toll-plaza/{tollPlazaId}")
    public ResponseEntity<List<Transaction>> getTransactionsByTollPlazaId(@PathVariable Long tollPlazaId) {
        return tollPlazaRepository.findById(tollPlazaId)
                .map(plaza -> ResponseEntity.ok(transactionService.getTransactionHistoryByTollPlaza(plaza)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/vehicle/{vehicleId}")
    public ResponseEntity<List<Transaction>> getTransactionsByVehicleId(@PathVariable Long vehicleId) {
        return vehicleRepository.findById(vehicleId)
                .map(vehicle -> ResponseEntity.ok(transactionService.getTransactionHistoryByVehicle(vehicle)))
                .orElse(ResponseEntity.notFound().build());
    }

    // Removed vehicle number DTO endpoint (no corresponding service method)

    @GetMapping("/user/{userId}/date-range")
    public ResponseEntity<List<Transaction>> getTransactionsByUserAndDateRange(
            @PathVariable Long userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        return userRepository.findById(userId)
                .map(user -> ResponseEntity.ok(transactionService.getTransactionHistoryByUserAndDateRange(user, startDate, endDate)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/user/{userId}/recent")
    public ResponseEntity<List<Transaction>> getRecentTransactionsByUser(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "5") int limit) {
        return userRepository.findById(userId)
                .map(user -> ResponseEntity.ok(transactionService.getRecentTransactionsByUser(user, limit)))
                .orElse(ResponseEntity.notFound().build());
    }

    // -------------------------
    // Filters & Queries
    // -------------------------
    @GetMapping("/status/{status}")
    public ResponseEntity<List<Transaction>> getTransactionsByStatus(@PathVariable PaymentStatus status) {
        return ResponseEntity.ok(transactionService.getTransactionsByPaymentStatus(status));
    }

    @GetMapping("/type/{type}")
    public ResponseEntity<List<Transaction>> getTransactionsByType(@PathVariable TransactionType type) {
        return ResponseEntity.ok(transactionService.getTransactionsByTransactionType(type));
    }

    @GetMapping("/reference/{reference}")
    public ResponseEntity<Transaction> getTransactionByReference(@PathVariable String reference) {
        return transactionService.getTransactionByReference(reference)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/amount-range")
    public ResponseEntity<List<Transaction>> getTransactionsByAmountRange(
            @RequestParam BigDecimal minAmount,
            @RequestParam BigDecimal maxAmount) {
        return ResponseEntity.ok(transactionService.getTransactionsByAmountRange(minAmount, maxAmount));
    }

    // -------------------------
    // Customer: My Transactions (simple variant using userId)
    // -------------------------
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<Transaction>> getMyTransactions() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) return ResponseEntity.status(401).build();
        return userRepository.findByUsername(auth.getName())
                .map(user -> ResponseEntity.ok(transactionService.getTransactionHistoryByUser(user)))
                .orElse(ResponseEntity.notFound().build());
    }

    // -------------------------
    // Test: My Transactions (without authentication for testing)
    // -------------------------
    @GetMapping("/me-test")
    public ResponseEntity<List<Transaction>> getMyTransactionsForTesting() {
        // Use first user for testing, similar to dashboard controller
        return userRepository.findAll().stream().findFirst()
                .map(user -> ResponseEntity.ok(transactionService.getTransactionHistoryByUser(user)))
                .orElse(ResponseEntity.ok(List.of())); // Return empty list if no users
    }

    // -------------------------
    // Admin: Original Transactions
    // -------------------------
    
    @GetMapping("/admin/original")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Transaction>> getOriginalUserTransactions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        
        if (page == 0 && size == 50) {
            // Return all original transactions
            return ResponseEntity.ok(transactionService.findOriginalUserTransactions());
        } else {
            // Return paginated results
            return ResponseEntity.ok(transactionService.findOriginalUserTransactions(page, size).getContent());
        }
    }
    
    @GetMapping("/admin/original/count")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Long> getOriginalUserTransactionsCount() {
        return ResponseEntity.ok(transactionService.countOriginalUserTransactions());
    }

    // -------------------------
    // Admin: CSV Export
    // -------------------------
    @GetMapping(value = "/export.csv", produces = "text/csv")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> exportTransactionsCsv() {
        // Export only original user transactions (excludes test/system transactions)
        List<Transaction> all = transactionService.findOriginalUserTransactions();
        StringBuilder sb = new StringBuilder();
        sb.append("id,amount,status,type,createdAt,userId,vehicleId,tollPlazaId,gatewayId,reference\n");
        for (Transaction t : all) {
            sb.append(n(t.getId()))
              .append(',').append(n(t.getAmount()))
              .append(',').append(n(t.getPaymentStatus()))
              .append(',').append(n(t.getTransactionType()))
              .append(',').append(n(t.getTransactionTime()))
              .append(',').append(t.getUser() != null ? n(t.getUser().getId()) : "")
              .append(',').append(t.getVehicle() != null ? n(t.getVehicle().getId()) : "")
              .append(',').append(t.getTollPlaza() != null ? n(t.getTollPlaza().getId()) : "")
              .append(',').append(csvSafe(t.getPaymentGatewayTransactionId()))
              .append(',').append(csvSafe(t.getTransactionReference()))
              .append('\n');
        }
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=transactions.csv");
        return ResponseEntity.ok().headers(headers).body(sb.toString());
    }

    private static String n(Object o) { return o == null ? "" : String.valueOf(o); }
    private static String csvSafe(String s) {
        if (s == null) return "";
        String q = s.replace("\"", "\"\"");
        if (q.contains(",") || q.contains("\n") || q.contains("\"")) {
            return "\"" + q + "\"";
        }
        return q;
    }

    // -------------------------
    // Summaries & Statistics
    // -------------------------
    @GetMapping("/user/{userId}/count")
    public ResponseEntity<Long> getTransactionCountByUser(@PathVariable Long userId) {
        return userRepository.findById(userId)
                .map(user -> ResponseEntity.ok(transactionService.getTransactionCountByUser(user)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/user/{userId}/total-amount")
    public ResponseEntity<BigDecimal> getTotalAmountByUser(@PathVariable Long userId) {
        return userRepository.findById(userId)
                .map(user -> ResponseEntity.ok(transactionService.getTotalAmountByUser(user)))
                .orElse(ResponseEntity.notFound().build());
    }

    // Removed summary endpoint (DTO type not present)

    // Removed vehicle statistics endpoint (DTO type not present)

    // -------------------------
    // Update
    // -------------------------
    @PutMapping("/{id}/status")
    public ResponseEntity<Transaction> updateTransactionStatus(
            @PathVariable Long id,
            @RequestParam PaymentStatus status) {
        try {
            // Get original transaction to compare status
            Transaction originalTransaction = transactionService.findTransactionById(id).orElse(null);
            PaymentStatus oldStatus = originalTransaction != null ? originalTransaction.getPaymentStatus() : null;
            
            Transaction updatedTransaction = transactionService.updatePaymentStatus(id, status);
            
            // Broadcast real-time status change
            try {
                if (oldStatus != null && !oldStatus.equals(status)) {
                    realTimeTransactionService.broadcastTransactionStatusChanged(
                        updatedTransaction, oldStatus, status
                    );
                    
                    // Send user notification for status change
                    realTimeTransactionService.sendUserNotification(
                        updatedTransaction.getUser() != null ? updatedTransaction.getUser().getId() : null,
                        "Transaction status updated: " + oldStatus + " → " + status,
                        "TRANSACTION_STATUS_CHANGED"
                    );
                    
                    // Send admin alert for failed transactions
                    if (status == PaymentStatus.FAILED) {
                        realTimeTransactionService.sendAdminAlert(
                            "Transaction failed: ID " + id + ", Amount: " + updatedTransaction.getAmount(),
                            "TRANSACTION_FAILED",
                            "WARNING"
                        );
                    }
                }
            } catch (Exception rtEx) {
                // Log but don't fail the status update
                System.err.println("Failed to broadcast status change: " + rtEx.getMessage());
            }
            
            return ResponseEntity.ok(updatedTransaction);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // -------------------------
    // Receipt
    // -------------------------
    @GetMapping(value = "/{id}/receipt", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> getReceipt(@PathVariable Long id) {
        return transactionService.findTransactionById(id)
                .map(tx -> {
                    String html = "" +
                            "<html><head><title>Toll Receipt</title>" +
                            "<style>body{font-family:Arial,Helvetica,sans-serif;padding:24px} .card{max-width:560px;margin:auto;border:1px solid #e5e7eb;border-radius:8px;padding:20px;box-shadow:0 2px 6px rgba(0,0,0,0.05)} h1{font-size:20px;margin:0 0 12px} table{width:100%;border-collapse:collapse} td{padding:8px 0;border-bottom:1px solid #f1f5f9} .ok{color:#16a34a} .fail{color:#dc2626} .muted{color:#64748b;font-size:12px}</style>" +
                            "</head><body>" +
                            "<div class=\"card\">" +
                            "<h1>Toll Payment Receipt</h1>" +
                            "<table>" +
                            row("Receipt #", String.valueOf(tx.getId())) +
                            row("Status", statusLabel(tx.getPaymentStatus())) +
                            row("Amount", String.valueOf(tx.getAmount())) +
                            row("Method", nullSafe(tx.getPaymentMethod())) +
                            row("Gateway Ref", nullSafe(tx.getPaymentGatewayTransactionId())) +
                            row("Reference", nullSafe(tx.getTransactionReference())) +
                            row("Date/Time", String.valueOf(tx.getTransactionTime())) +
                            row("Vehicle", tx.getVehicle() != null ? nullSafe(tx.getVehicle().getLicensePlate()) : "-") +
                            row("Toll Plaza", tx.getTollPlaza() != null ? nullSafe(tx.getTollPlaza().getName()) : "-") +
                            "</table>" +
                            "<p class=\"muted\">Thank you for using Toll Plaza System.</p>" +
                            "</div></body></html>";
                    return ResponseEntity.ok(html);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    private static String row(String label, String value) {
        return "<tr><td><strong>" + label + "</strong></td><td style=\"text-align:right\">" + (value == null ? "-" : value) + "</td></tr>";
    }

    private static String statusLabel(PaymentStatus status) {
        String cls = (status == PaymentStatus.COMPLETED) ? "ok" : (status == PaymentStatus.FAILED ? "fail" : "");
        return "<span class=\"" + cls + "\">" + status + "</span>";
    }

    private static String nullSafe(String s) { return s == null ? "-" : s; }

    // -------------------------
    // Admin: Refund Management
    // -------------------------
    
    @PostMapping("/admin/{id}/refund")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> processRefund(
            @PathVariable Long id,
            @RequestBody RefundRequest refundRequest) {
        try {
            // Check refund eligibility first
            TransactionService.RefundEligibility eligibility = transactionService.checkRefundEligibility(id);
            if (!eligibility.isEligible()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", eligibility.getReason()
                ));
            }
            
            // Process the refund
            Transaction refundedTransaction = transactionService.processRefundWithAmount(
                id, 
                refundRequest.getAmount(), 
                refundRequest.getReason() != null ? refundRequest.getReason() : "Admin initiated refund"
            );
            
            // Broadcast real-time refund notification
            try {
                if (realTimeTransactionService != null) {
                    realTimeTransactionService.broadcastTransactionStatusChanged(
                        refundedTransaction, PaymentStatus.COMPLETED, PaymentStatus.REFUNDED
                    );
                    
                    // Send user notification
                    realTimeTransactionService.sendUserNotification(
                        refundedTransaction.getUser() != null ? refundedTransaction.getUser().getId() : null,
                        "Refund processed for transaction #" + id + ": ₹" + refundedTransaction.getRefundAmount(),
                        "REFUND_PROCESSED"
                    );
                }
            } catch (Exception rtEx) {
                // Log but don't fail the refund
                System.err.println("Failed to broadcast refund notification: " + rtEx.getMessage());
            }
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Refund processed successfully",
                "transactionId", refundedTransaction.getId(),
                "refundAmount", refundedTransaction.getRefundAmount(),
                "refundId", refundedTransaction.getRefundId(),
                "status", refundedTransaction.getPaymentStatus()
            ));
            
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of(
                "success", false,
                "message", "Internal server error: " + e.getMessage()
            ));
        }
    }
    
    @GetMapping("/admin/{id}/refund-eligibility")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> checkRefundEligibility(@PathVariable Long id) {
        try {
            TransactionService.RefundEligibility eligibility = transactionService.checkRefundEligibility(id);
            
            return ResponseEntity.ok(Map.of(
                "eligible", eligibility.isEligible(),
                "reason", eligibility.getReason(),
                "maxRefundAmount", eligibility.getMaxRefundAmount() != null ? eligibility.getMaxRefundAmount() : 0
            ));
            
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of(
                "eligible", false,
                "reason", "Error checking eligibility: " + e.getMessage(),
                "maxRefundAmount", 0
            ));
        }
    }
    
    @GetMapping("/admin/refundable")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Transaction>> getRefundableTransactions() {
        try {
            List<Transaction> refundableTransactions = transactionService.getRefundableTransactions();
            return ResponseEntity.ok(refundableTransactions);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(List.of());
        }
    }
    
    // -------------------------
    // DTOs
    // -------------------------
    public static class RefundRequest {
        private BigDecimal amount;  // null for full refund
        private String reason;
        
        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }
        
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
    
    public static class CreateTransactionRequest {
        private BigDecimal amount;
        private TransactionType transactionType;
        private Long userId;
        private Long tollPlazaId;
        private Long vehicleId;

        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }

        public TransactionType getTransactionType() { return transactionType; }
        public void setTransactionType(TransactionType transactionType) { this.transactionType = transactionType; }

        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }

        public Long getTollPlazaId() { return tollPlazaId; }
        public void setTollPlazaId(Long tollPlazaId) { this.tollPlazaId = tollPlazaId; }

        public Long getVehicleId() { return vehicleId; }
        public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    }
}
