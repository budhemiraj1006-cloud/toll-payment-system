package com.example.toll_plaza_system.exception;

/**
 * Exception class for wallet-related operations
 */
public class WalletException extends RuntimeException {
    
    private String errorCode;
    private Object[] parameters;
    
    public WalletException(String message) {
        super(message);
    }
    
    public WalletException(String message, Throwable cause) {
        super(message, cause);
    }
    
    public WalletException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
    
    public WalletException(String errorCode, String message, Object... parameters) {
        super(message);
        this.errorCode = errorCode;
        this.parameters = parameters;
    }
    
    public WalletException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }
    
    public String getErrorCode() {
        return errorCode;
    }
    
    public Object[] getParameters() {
        return parameters;
    }
    
    // Static factory methods for common wallet errors
    public static WalletException insufficientBalance(String currentBalance, String requiredAmount) {
        return new WalletException("INSUFFICIENT_BALANCE", 
            String.format("Insufficient wallet balance. Available: %s, Required: %s", currentBalance, requiredAmount));
    }
    
    public static WalletException maxBalanceExceeded(String maxBalance) {
        return new WalletException("MAX_BALANCE_EXCEEDED", 
            String.format("Top-up would exceed maximum wallet balance of %s", maxBalance));
    }
    
    public static WalletException dailyLimitExceeded(String dailyLimit, String alreadyUsed) {
        return new WalletException("DAILY_LIMIT_EXCEEDED", 
            String.format("Daily limit exceeded. Limit: %s, Already used: %s", dailyLimit, alreadyUsed));
    }
    
    public static WalletException invalidAmount(String minAmount, String maxAmount) {
        return new WalletException("INVALID_AMOUNT", 
            String.format("Amount must be between %s and %s", minAmount, maxAmount));
    }
    
    public static WalletException userNotFound(Long userId) {
        return new WalletException("USER_NOT_FOUND", 
            String.format("User not found with ID: %s", userId));
    }
    
    public static WalletException transactionNotFound(String transactionId) {
        return new WalletException("TRANSACTION_NOT_FOUND", 
            String.format("Wallet transaction not found: %s", transactionId));
    }
    
    public static WalletException paymentVerificationFailed() {
        return new WalletException("PAYMENT_VERIFICATION_FAILED", 
            "Payment verification failed. Invalid signature or payment details.");
    }
    
    public static WalletException walletFrozen(String reason) {
        return new WalletException("WALLET_FROZEN", 
            String.format("Wallet is frozen: %s", reason));
    }
}