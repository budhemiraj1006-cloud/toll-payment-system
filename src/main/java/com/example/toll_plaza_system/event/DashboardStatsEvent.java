package com.example.toll_plaza_system.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Event class for real-time dashboard statistics updates
 * Used to broadcast dashboard statistics changes to admin clients
 */
public class DashboardStatsEvent {
    
    private long totalUsers;
    private long totalPlazas;
    private long totalVehicles;
    private long totalTransactions;
    private long completedTransactions;
    private long pendingTransactions;
    private long failedTransactions;
    private BigDecimal todayRevenue;
    private BigDecimal monthRevenue;
    private BigDecimal totalRevenue;
    private long vehiclesToday;
    private Map<String, Long> statusBreakdown;
    private Map<String, Long> topTollPlazas;
    private Map<String, Long> topUsers;
    private LocalDateTime timestamp;
    private String triggerEvent; // What caused this update
    
    public DashboardStatsEvent() {
        this.timestamp = LocalDateTime.now();
    }
    
    public DashboardStatsEvent(String triggerEvent) {
        this();
        this.triggerEvent = triggerEvent;
    }
    
    // Static factory methods
    public static DashboardStatsEvent transactionCreated() {
        return new DashboardStatsEvent("TRANSACTION_CREATED");
    }
    
    public static DashboardStatsEvent transactionUpdated() {
        return new DashboardStatsEvent("TRANSACTION_UPDATED");
    }
    
    public static DashboardStatsEvent userRegistered() {
        return new DashboardStatsEvent("USER_REGISTERED");
    }
    
    public static DashboardStatsEvent vehicleAdded() {
        return new DashboardStatsEvent("VEHICLE_ADDED");
    }
    
    public static DashboardStatsEvent plazaCreated() {
        return new DashboardStatsEvent("PLAZA_CREATED");
    }
    
    // Builder pattern for easy construction
    public static class Builder {
        private DashboardStatsEvent event;
        
        public Builder(String triggerEvent) {
            this.event = new DashboardStatsEvent(triggerEvent);
        }
        
        public Builder totalUsers(long totalUsers) {
            event.totalUsers = totalUsers;
            return this;
        }
        
        public Builder totalPlazas(long totalPlazas) {
            event.totalPlazas = totalPlazas;
            return this;
        }
        
        public Builder totalVehicles(long totalVehicles) {
            event.totalVehicles = totalVehicles;
            return this;
        }
        
        public Builder totalTransactions(long totalTransactions) {
            event.totalTransactions = totalTransactions;
            return this;
        }
        
        public Builder completedTransactions(long completedTransactions) {
            event.completedTransactions = completedTransactions;
            return this;
        }
        
        public Builder pendingTransactions(long pendingTransactions) {
            event.pendingTransactions = pendingTransactions;
            return this;
        }
        
        public Builder failedTransactions(long failedTransactions) {
            event.failedTransactions = failedTransactions;
            return this;
        }
        
        public Builder todayRevenue(BigDecimal todayRevenue) {
            event.todayRevenue = todayRevenue;
            return this;
        }
        
        public Builder monthRevenue(BigDecimal monthRevenue) {
            event.monthRevenue = monthRevenue;
            return this;
        }
        
        public Builder totalRevenue(BigDecimal totalRevenue) {
            event.totalRevenue = totalRevenue;
            return this;
        }
        
        public Builder vehiclesToday(long vehiclesToday) {
            event.vehiclesToday = vehiclesToday;
            return this;
        }
        
        public Builder statusBreakdown(Map<String, Long> statusBreakdown) {
            event.statusBreakdown = statusBreakdown;
            return this;
        }
        
        public Builder topTollPlazas(Map<String, Long> topTollPlazas) {
            event.topTollPlazas = topTollPlazas;
            return this;
        }
        
        public Builder topUsers(Map<String, Long> topUsers) {
            event.topUsers = topUsers;
            return this;
        }
        
        public DashboardStatsEvent build() {
            return event;
        }
    }
    
    // Getters and Setters
    public long getTotalUsers() { return totalUsers; }
    public void setTotalUsers(long totalUsers) { this.totalUsers = totalUsers; }
    
    public long getTotalPlazas() { return totalPlazas; }
    public void setTotalPlazas(long totalPlazas) { this.totalPlazas = totalPlazas; }
    
    public long getTotalVehicles() { return totalVehicles; }
    public void setTotalVehicles(long totalVehicles) { this.totalVehicles = totalVehicles; }
    
    public long getTotalTransactions() { return totalTransactions; }
    public void setTotalTransactions(long totalTransactions) { this.totalTransactions = totalTransactions; }
    
    public long getCompletedTransactions() { return completedTransactions; }
    public void setCompletedTransactions(long completedTransactions) { this.completedTransactions = completedTransactions; }
    
    public long getPendingTransactions() { return pendingTransactions; }
    public void setPendingTransactions(long pendingTransactions) { this.pendingTransactions = pendingTransactions; }
    
    public long getFailedTransactions() { return failedTransactions; }
    public void setFailedTransactions(long failedTransactions) { this.failedTransactions = failedTransactions; }
    
    public BigDecimal getTodayRevenue() { return todayRevenue; }
    public void setTodayRevenue(BigDecimal todayRevenue) { this.todayRevenue = todayRevenue; }
    
    public BigDecimal getMonthRevenue() { return monthRevenue; }
    public void setMonthRevenue(BigDecimal monthRevenue) { this.monthRevenue = monthRevenue; }
    
    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }
    
    public long getVehiclesToday() { return vehiclesToday; }
    public void setVehiclesToday(long vehiclesToday) { this.vehiclesToday = vehiclesToday; }
    
    public Map<String, Long> getStatusBreakdown() { return statusBreakdown; }
    public void setStatusBreakdown(Map<String, Long> statusBreakdown) { this.statusBreakdown = statusBreakdown; }
    
    public Map<String, Long> getTopTollPlazas() { return topTollPlazas; }
    public void setTopTollPlazas(Map<String, Long> topTollPlazas) { this.topTollPlazas = topTollPlazas; }
    
    public Map<String, Long> getTopUsers() { return topUsers; }
    public void setTopUsers(Map<String, Long> topUsers) { this.topUsers = topUsers; }
    
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    
    public String getTriggerEvent() { return triggerEvent; }
    public void setTriggerEvent(String triggerEvent) { this.triggerEvent = triggerEvent; }
    
    @Override
    public String toString() {
        return String.format("DashboardStatsEvent{trigger=%s, transactions=%d, revenue=%.2f, timestamp=%s}", 
            triggerEvent, totalTransactions, todayRevenue, timestamp);
    }
}
