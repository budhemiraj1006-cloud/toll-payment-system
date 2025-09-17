package com.example.toll_plaza_system.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

public class TransactionSummary {
    
    private LocalDate date;
    private String tollPlazaName;
    private String vehicleType;
    private Long count;
    private Double totalTollAmount;

    // Constructor for total toll collected by date
    public TransactionSummary(LocalDate date, Double totalTollAmount) {
        this.date = date;
        this.totalTollAmount = totalTollAmount;
    }

    // Overload to accept LocalDateTime (from JPA/H2 DATE extraction)
    public TransactionSummary(LocalDateTime dateTime, Double totalTollAmount) {
        this.date = dateTime != null ? dateTime.toLocalDate() : null;
        this.totalTollAmount = totalTollAmount;
    }

    // Overload to accept java.util.Date
    public TransactionSummary(Date date, Double totalTollAmount) {
        this.date = date != null ? date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate() : null;
        this.totalTollAmount = totalTollAmount;
    }

    // Fallback constructor to handle provider-specific date types
    public TransactionSummary(Object dateObj, Double totalTollAmount) {
        if (dateObj instanceof LocalDate ld) {
            this.date = ld;
        } else if (dateObj instanceof LocalDateTime ldt) {
            this.date = ldt.toLocalDate();
        } else if (dateObj instanceof Date d) {
            this.date = d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        } else {
            this.date = null;
        }
        this.totalTollAmount = totalTollAmount;
    }

    // Constructor for totals by a string label (toll plaza name or vehicle type)
    public TransactionSummary(String label, Double totalTollAmount) {
        this.tollPlazaName = label;
        this.vehicleType = label;
        this.totalTollAmount = totalTollAmount;
    }

    // Constructor for transaction count by date
    public TransactionSummary(LocalDate date, Long count) {
        this.date = date;
        this.count = count;
    }

    // Overload to accept LocalDateTime for count
    public TransactionSummary(LocalDateTime dateTime, Long count) {
        this.date = dateTime != null ? dateTime.toLocalDate() : null;
        this.count = count;
    }

    // Overload to accept java.util.Date for count
    public TransactionSummary(Date date, Long count) {
        this.date = date != null ? date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate() : null;
        this.count = count;
    }

    // Fallback constructor for count variant
    public TransactionSummary(Object dateObj, Long count) {
        if (dateObj instanceof LocalDate ld) {
            this.date = ld;
        } else if (dateObj instanceof LocalDateTime ldt) {
            this.date = ldt.toLocalDate();
        } else if (dateObj instanceof Date d) {
            this.date = d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        } else {
            this.date = null;
        }
        this.count = count;
    }

    // Constructor for transaction count by toll plaza
    public TransactionSummary(String tollPlazaName, Long count) {
        this.tollPlazaName = tollPlazaName;
        this.count = count;
    }

    // Getters and Setters
    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public String getTollPlazaName() {
        return tollPlazaName;
    }

    public void setTollPlazaName(String tollPlazaName) {
        this.tollPlazaName = tollPlazaName;
    }

    public String getVehicleType() {
        return vehicleType;
    }

    public void setVehicleType(String vehicleType) {
        this.vehicleType = vehicleType;
    }

    public Long getCount() {
        return count;
    }

    public void setCount(Long count) {
        this.count = count;
    }

    public Double getTotalTollAmount() {
        return totalTollAmount;
    }

    public void setTotalTollAmount(Double totalTollAmount) {
        this.totalTollAmount = totalTollAmount;
    }
}