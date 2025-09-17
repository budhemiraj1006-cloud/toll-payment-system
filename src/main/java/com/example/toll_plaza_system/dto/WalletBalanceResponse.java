package com.example.toll_plaza_system.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class WalletBalanceResponse {
    
    private Long userId;
    private BigDecimal currentBalance;
    private BigDecimal maxBalance;
    private BigDecimal minBalance;
    
    // Daily limits and usage
    private BigDecimal dailyTopUpLimit;
    private BigDecimal remainingDailyTopUpLimit;
    private BigDecimal todaysTopUps;
    private BigDecimal todaysSpending;
    private BigDecimal dailySpendingLimit;
    private BigDecimal remainingDailySpendingLimit;
    
    // Transaction limits
    private BigDecimal minTopUpAmount;
    private BigDecimal maxTopUpAmount;
    private BigDecimal minTransactionAmount;
    private BigDecimal maxTransactionAmount;
    
    // Statistics
    private Long totalTransactions;
    private Long pendingTransactions;
    private BigDecimal totalTopUps;
    private BigDecimal totalSpent;
    
    // Wallet features
    private boolean autoTopUpEnabled;
    private BigDecimal autoTopUpThreshold;
    private BigDecimal autoTopUpAmount;
    private boolean cashbackEnabled;
    private double cashbackPercentage;
    
    // Notifications
    private boolean lowBalanceAlert;
    private BigDecimal lowBalanceThreshold;
    
    // Last updated
    private LocalDateTime lastUpdated;
    
    // Formatted display values
    private String formattedCurrentBalance;
    private String formattedMaxBalance;
    private String formattedDailyLimit;
    
    // Constructors
    public WalletBalanceResponse() {}
    
    public WalletBalanceResponse(Long userId, BigDecimal currentBalance) {
        this.userId = userId;
        this.currentBalance = currentBalance;
        this.lastUpdated = LocalDateTime.now();
        this.formattedCurrentBalance = "₹" + (currentBalance != null ? currentBalance.toString() : "0.00");
    }
    
    // Helper methods for formatted display
    public String getFormattedCurrentBalance() {
        return "₹" + (currentBalance != null ? currentBalance.toString() : "0.00");
    }
    
    public String getFormattedMaxBalance() {
        return "₹" + (maxBalance != null ? maxBalance.toString() : "0.00");
    }
    
    public String getFormattedDailyLimit() {
        return "₹" + (dailyTopUpLimit != null ? dailyTopUpLimit.toString() : "0.00");
    }
    
    public boolean isLowBalance() {
        if (currentBalance == null || lowBalanceThreshold == null) {
            return false;
        }
        return currentBalance.compareTo(lowBalanceThreshold) <= 0;
    }
    
    public boolean canTopUp(BigDecimal amount) {
        if (amount == null || currentBalance == null || maxBalance == null) {
            return false;
        }
        return currentBalance.add(amount).compareTo(maxBalance) <= 0;
    }
    
    public boolean canSpend(BigDecimal amount) {
        if (amount == null || currentBalance == null) {
            return false;
        }
        return currentBalance.compareTo(amount) >= 0;
    }
    
    // Getters and Setters
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    
    public BigDecimal getCurrentBalance() { return currentBalance; }
    public void setCurrentBalance(BigDecimal currentBalance) { this.currentBalance = currentBalance; }
    
    public BigDecimal getMaxBalance() { return maxBalance; }
    public void setMaxBalance(BigDecimal maxBalance) { this.maxBalance = maxBalance; }
    
    public BigDecimal getMinBalance() { return minBalance; }
    public void setMinBalance(BigDecimal minBalance) { this.minBalance = minBalance; }
    
    public BigDecimal getDailyTopUpLimit() { return dailyTopUpLimit; }
    public void setDailyTopUpLimit(BigDecimal dailyTopUpLimit) { this.dailyTopUpLimit = dailyTopUpLimit; }
    
    public BigDecimal getRemainingDailyTopUpLimit() { return remainingDailyTopUpLimit; }
    public void setRemainingDailyTopUpLimit(BigDecimal remainingDailyTopUpLimit) { this.remainingDailyTopUpLimit = remainingDailyTopUpLimit; }
    
    public BigDecimal getTodaysTopUps() { return todaysTopUps; }
    public void setTodaysTopUps(BigDecimal todaysTopUps) { this.todaysTopUps = todaysTopUps; }
    
    public BigDecimal getTodaysSpending() { return todaysSpending; }
    public void setTodaysSpending(BigDecimal todaysSpending) { this.todaysSpending = todaysSpending; }
    
    public LocalDateTime getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(LocalDateTime lastUpdated) { this.lastUpdated = lastUpdated; }
    
    // Static factory methods
    public static WalletBalanceResponse basic(Long userId, BigDecimal balance) {
        WalletBalanceResponse response = new WalletBalanceResponse();
        response.setUserId(userId);
        response.setCurrentBalance(balance);
        response.setLastUpdated(LocalDateTime.now());
        return response;
    }
    
    public static WalletBalanceResponse error(Long userId, String error) {
        WalletBalanceResponse response = new WalletBalanceResponse();
        response.setUserId(userId);
        response.setCurrentBalance(BigDecimal.ZERO);
        response.setLastUpdated(LocalDateTime.now());
        return response;
    }
}