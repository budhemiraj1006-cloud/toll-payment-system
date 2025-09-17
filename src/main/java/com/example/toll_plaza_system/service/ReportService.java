package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.dto.TransactionSummary;
import com.example.toll_plaza_system.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class ReportService {

    private final TransactionRepository transactionRepository;

    @Autowired
    public ReportService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    // Method to generate total toll collected by date report
    public List<TransactionSummary> getTotalTollCollectedByDate(LocalDate startDate, LocalDate endDate) {
        return transactionRepository.getTotalTollCollectedByDate(startDate, endDate);
    }

    // Method to generate total toll collected by toll plaza report
    public List<TransactionSummary> getTotalTollCollectedByTollPlaza() {
        return transactionRepository.getTotalTollCollectedByTollPlaza();
    }

    // Method to generate total toll collected by vehicle type report
    public List<TransactionSummary> getTotalTollCollectedByVehicleType() {
        return transactionRepository.getTotalTollCollectedByVehicleType();
    }

    // Method to generate transaction count by date report
    public List<TransactionSummary> getTransactionCountByDate(LocalDate startDate, LocalDate endDate) {
        return transactionRepository.getTransactionCountByDate(startDate, endDate);
    }

    // Method to generate transaction count by toll plaza report
    public List<TransactionSummary> getTransactionCountByTollPlaza() {
        return transactionRepository.getTransactionCountByTollPlaza();
    }

    // Additional helper methods for comprehensive reporting
    public List<TransactionSummary> getTotalTollCollectedByDateRange(int days) {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days);
        return getTotalTollCollectedByDate(startDate, endDate);
    }

    public List<TransactionSummary> getTransactionCountByDateRange(int days) {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days);
        return getTransactionCountByDate(startDate, endDate);
    }
}