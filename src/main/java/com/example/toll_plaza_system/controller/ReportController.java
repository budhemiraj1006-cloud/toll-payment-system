package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.dto.TransactionSummary;
import com.example.toll_plaza_system.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
@CrossOrigin(origins = "*")
public class ReportController {

    private final ReportService reportService;

    @Autowired
    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    // Get total toll collected by date range
    @GetMapping("/toll-by-date")
    public ResponseEntity<List<TransactionSummary>> getTotalTollCollectedByDate(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        
        List<TransactionSummary> report = reportService.getTotalTollCollectedByDate(startDate, endDate);
        return ResponseEntity.ok(report);
    }

    // Get total toll collected by toll plaza
    @GetMapping("/toll-by-plaza")
    public ResponseEntity<List<TransactionSummary>> getTotalTollCollectedByTollPlaza() {
        List<TransactionSummary> report = reportService.getTotalTollCollectedByTollPlaza();
        return ResponseEntity.ok(report);
    }

    // Get total toll collected by vehicle type
    @GetMapping("/toll-by-vehicle-type")
    public ResponseEntity<List<TransactionSummary>> getTotalTollCollectedByVehicleType() {
        List<TransactionSummary> report = reportService.getTotalTollCollectedByVehicleType();
        return ResponseEntity.ok(report);
    }

    // Get transaction count by date range
    @GetMapping("/count-by-date")
    public ResponseEntity<List<TransactionSummary>> getTransactionCountByDate(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        
        List<TransactionSummary> report = reportService.getTransactionCountByDate(startDate, endDate);
        return ResponseEntity.ok(report);
    }

    // Get transaction count by toll plaza
    @GetMapping("/count-by-plaza")
    public ResponseEntity<List<TransactionSummary>> getTransactionCountByTollPlaza() {
        List<TransactionSummary> report = reportService.getTransactionCountByTollPlaza();
        return ResponseEntity.ok(report);
    }

    // Get reports for last N days (convenient endpoints)
    @GetMapping("/toll-by-date/last/{days}")
    public ResponseEntity<List<TransactionSummary>> getTollCollectedLastDays(@PathVariable int days) {
        List<TransactionSummary> report = reportService.getTotalTollCollectedByDateRange(days);
        return ResponseEntity.ok(report);
    }

    @GetMapping("/count-by-date/last/{days}")
    public ResponseEntity<List<TransactionSummary>> getTransactionCountLastDays(@PathVariable int days) {
        List<TransactionSummary> report = reportService.getTransactionCountByDateRange(days);
        return ResponseEntity.ok(report);
    }
}