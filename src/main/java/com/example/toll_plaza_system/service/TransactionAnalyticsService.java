package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.entity.Transaction;
import com.example.toll_plaza_system.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class TransactionAnalyticsService {

    @Autowired
    private TransactionRepository transactionRepository;

    /**
     * Get daily transaction summary for a user
     */
    public Map<String, Object> getDailyTransactionSummary(Long userId, LocalDateTime date) {
        LocalDateTime startOfDay = date.truncatedTo(ChronoUnit.DAYS);
        LocalDateTime endOfDay = startOfDay.plusDays(1).minusNanos(1);

        List<Transaction> dailyTransactions = transactionRepository
                .findByUserAndDateRange(new com.example.toll_plaza_system.entity.User(){
                { setId(userId); }
            }, startOfDay, endOfDay);

        Map<String, Object> summary = new HashMap<>();
        summary.put("date", date.toLocalDate());
        summary.put("totalTransactions", dailyTransactions.size());
        summary.put("totalAmount", dailyTransactions.stream()
                .mapToDouble(t -> t.getAmount().doubleValue())
                .sum());
        summary.put("averageAmount", dailyTransactions.isEmpty() ? 0.0 :
                dailyTransactions.stream()
                        .mapToDouble(t -> t.getAmount().doubleValue())
                        .average()
                        .orElse(0.0));

        return summary;
    }

    /**
     * Get monthly transaction summary for a user
     */
    public Map<String, Object> getMonthlyTransactionSummary(Long userId, int year, int month) {
        LocalDateTime startOfMonth = LocalDateTime.of(year, month, 1, 0, 0);
        LocalDateTime endOfMonth = startOfMonth.plusMonths(1).minusNanos(1);

        List<Transaction> monthlyTransactions = transactionRepository
                .findByUserAndDateRange(new com.example.toll_plaza_system.entity.User(){
                { setId(userId); }
            }, startOfMonth, endOfMonth);

        Map<String, Object> summary = new HashMap<>();
        summary.put("year", year);
        summary.put("month", month);
        summary.put("totalTransactions", monthlyTransactions.size());
        summary.put("totalAmount", monthlyTransactions.stream()
                .mapToDouble(t -> t.getAmount().doubleValue())
                .sum());
        summary.put("averageAmount", monthlyTransactions.isEmpty() ? 0.0 :
                monthlyTransactions.stream()
                        .mapToDouble(t -> t.getAmount().doubleValue())
                        .average()
                        .orElse(0.0));

        // Group by status
        Map<Transaction.PaymentStatus, Long> statusCount = monthlyTransactions.stream()
                .collect(Collectors.groupingBy(
                        Transaction::getPaymentStatus,
                        Collectors.counting()
                ));
        summary.put("statusBreakdown", statusCount);

        return summary;
    }

    /**
     * Get transaction frequency analysis for a user
     */
    public Map<String, Object> getTransactionFrequencyAnalysis(Long userId, LocalDateTime startDate, LocalDateTime endDate) {
        List<Transaction> transactions = transactionRepository
                .findByUserAndDateRange(new com.example.toll_plaza_system.entity.User(){
                { setId(userId); }
            }, startDate, endDate);

        Map<String, Object> analysis = new HashMap<>();

        // Group by day of week
        Map<String, Long> dayOfWeekCount = transactions.stream()
                .collect(Collectors.groupingBy(
                        t -> t.getTransactionTime().getDayOfWeek().toString(),
                        Collectors.counting()
                ));

        // Group by hour of day
        Map<Integer, Long> hourOfDayCount = transactions.stream()
                .collect(Collectors.groupingBy(
                        t -> t.getTransactionTime().getHour(),
                        Collectors.counting()
                ));

        analysis.put("dayOfWeekFrequency", dayOfWeekCount);
        analysis.put("hourOfDayFrequency", hourOfDayCount);
        analysis.put("totalTransactions", transactions.size());
        analysis.put("dateRange", Map.of("start", startDate, "end", endDate));

        return analysis;
    }

    /**
     * Get top spending toll plazas for a user
     */
    public List<Map<String, Object>> getTopSpendingTollPlazas(Long userId, int limit) {
        List<Transaction> userTransactions = transactionRepository.findByUser(new com.example.toll_plaza_system.entity.User(){
            { setId(userId); }
        });

        return userTransactions.stream()
                .collect(Collectors.groupingBy(
                        t -> t.getTollPlaza().getId(),
                        Collectors.summingDouble(t -> t.getAmount().doubleValue())
                ))
                .entrySet()
                .stream()
                .map(entry -> {
                    Map<String, Object> plaza = new HashMap<>();
                    plaza.put("tollPlazaId", entry.getKey());
                    plaza.put("totalAmount", entry.getValue());
                    plaza.put("transactionCount", userTransactions.stream()
                            .filter(t -> t.getTollPlaza().getId().equals(entry.getKey()))
                            .count());
                    return plaza;
                })
                .sorted((a, b) -> Double.compare((Double) b.get("totalAmount"), (Double) a.get("totalAmount")))
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * Get transaction trends for a toll plaza
     */
    public Map<String, Object> getTollPlazaTransactionTrends(Long tollPlazaId, LocalDateTime startDate, LocalDateTime endDate) {
        List<Transaction> transactions = transactionRepository
                .findByTollPlazaAndDateRange(new com.example.toll_plaza_system.entity.TollPlaza(){
                { setId(tollPlazaId); }
            }, startDate, endDate);

        Map<String, Object> trends = new HashMap<>();

        // Group by date
        Map<String, Double> dailyRevenue = transactions.stream()
                .collect(Collectors.groupingBy(
                        t -> t.getTransactionTime().toLocalDate().toString(),
                        Collectors.summingDouble(t -> t.getAmount().doubleValue())
                ));

        // Group by status
        Map<Transaction.PaymentStatus, Long> statusCount = transactions.stream()
                .collect(Collectors.groupingBy(
                        Transaction::getPaymentStatus,
                        Collectors.counting()
                ));

        trends.put("dailyRevenue", dailyRevenue);
        trends.put("statusBreakdown", statusCount);
        trends.put("totalTransactions", transactions.size());
        trends.put("totalRevenue", transactions.stream().mapToDouble(t -> t.getAmount().doubleValue()).sum());
        trends.put("averageTransactionAmount", transactions.isEmpty() ? 0.0 :
                transactions.stream().mapToDouble(t -> t.getAmount().doubleValue()).average().orElse(0.0));

        return trends;
    }

    /**
     * Get payment method statistics
     */
    public Map<String, Object> getPaymentMethodStatistics(Long userId) {
        List<Transaction> userTransactions = transactionRepository.findByUser(new com.example.toll_plaza_system.entity.User(){
            { setId(userId); }
        });

        Map<String, Long> paymentMethodCount = userTransactions.stream()
                .filter(t -> t.getPaymentMethod() != null)
                .collect(Collectors.groupingBy(
                        Transaction::getPaymentMethod,
                        Collectors.counting()
                ));

        Map<String, Double> paymentMethodAmount = userTransactions.stream()
                .filter(t -> t.getPaymentMethod() != null)
                .collect(Collectors.groupingBy(
                        Transaction::getPaymentMethod,
                        Collectors.summingDouble(t -> t.getAmount().doubleValue())
                ));

        Map<String, Object> statistics = new HashMap<>();
        statistics.put("countByMethod", paymentMethodCount);
        statistics.put("amountByMethod", paymentMethodAmount);
        statistics.put("totalTransactions", userTransactions.size());

        return statistics;
    }

    /**
     * Get transaction success rate
     */
    public Map<String, Object> getTransactionSuccessRate(Long userId) {
        List<Transaction> userTransactions = transactionRepository.findByUser(new com.example.toll_plaza_system.entity.User(){
            { setId(userId); }
        });

        long totalTransactions = userTransactions.size();
        long successfulTransactions = userTransactions.stream()
                .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.COMPLETED)
                .count();
        long failedTransactions = userTransactions.stream()
                .filter(t -> t.getPaymentStatus() == Transaction.PaymentStatus.FAILED)
                .count();

        double successRate = totalTransactions > 0 ? (double) successfulTransactions / totalTransactions * 100 : 0.0;
        double failureRate = totalTransactions > 0 ? (double) failedTransactions / totalTransactions * 100 : 0.0;

        Map<String, Object> rates = new HashMap<>();
        rates.put("totalTransactions", totalTransactions);
        rates.put("successfulTransactions", successfulTransactions);
        rates.put("failedTransactions", failedTransactions);
        rates.put("successRate", successRate);
        rates.put("failureRate", failureRate);

        return rates;
    }
}