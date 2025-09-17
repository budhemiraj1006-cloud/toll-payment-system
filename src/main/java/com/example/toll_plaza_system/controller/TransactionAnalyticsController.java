package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.service.TransactionAnalyticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/transactions/analytics")
@CrossOrigin(origins = "*")
public class TransactionAnalyticsController {

    @Autowired
    private TransactionAnalyticsService analyticsService;

    /**
     * Get daily transaction summary for a user
     */
    @GetMapping("/user/{userId}/daily")
    public ResponseEntity<Map<String, Object>> getDailyTransactionSummary(
            @PathVariable Long userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime date) {
        try {
            Map<String, Object> summary = analyticsService.getDailyTransactionSummary(userId, date);
            return new ResponseEntity<>(summary, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get monthly transaction summary for a user
     */
    @GetMapping("/user/{userId}/monthly")
    public ResponseEntity<Map<String, Object>> getMonthlyTransactionSummary(
            @PathVariable Long userId,
            @RequestParam int year,
            @RequestParam int month) {
        try {
            Map<String, Object> summary = analyticsService.getMonthlyTransactionSummary(userId, year, month);
            return new ResponseEntity<>(summary, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get transaction frequency analysis for a user
     */
    @GetMapping("/user/{userId}/frequency")
    public ResponseEntity<Map<String, Object>> getTransactionFrequencyAnalysis(
            @PathVariable Long userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        try {
            Map<String, Object> analysis = analyticsService.getTransactionFrequencyAnalysis(userId, startDate, endDate);
            return new ResponseEntity<>(analysis, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get top spending toll plazas for a user
     */
    @GetMapping("/user/{userId}/top-plazas")
    public ResponseEntity<List<Map<String, Object>>> getTopSpendingTollPlazas(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "5") int limit) {
        try {
            List<Map<String, Object>> topPlazas = analyticsService.getTopSpendingTollPlazas(userId, limit);
            return new ResponseEntity<>(topPlazas, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get transaction trends for a toll plaza
     */
    @GetMapping("/toll-plaza/{tollPlazaId}/trends")
    public ResponseEntity<Map<String, Object>> getTollPlazaTransactionTrends(
            @PathVariable Long tollPlazaId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        try {
            Map<String, Object> trends = analyticsService.getTollPlazaTransactionTrends(tollPlazaId, startDate, endDate);
            return new ResponseEntity<>(trends, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get payment method statistics for a user
     */
    @GetMapping("/user/{userId}/payment-methods")
    public ResponseEntity<Map<String, Object>> getPaymentMethodStatistics(@PathVariable Long userId) {
        try {
            Map<String, Object> statistics = analyticsService.getPaymentMethodStatistics(userId);
            return new ResponseEntity<>(statistics, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get transaction success rate for a user
     */
    @GetMapping("/user/{userId}/success-rate")
    public ResponseEntity<Map<String, Object>> getTransactionSuccessRate(@PathVariable Long userId) {
        try {
            Map<String, Object> successRate = analyticsService.getTransactionSuccessRate(userId);
            return new ResponseEntity<>(successRate, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}