package com.trackmyexpense.service;

import com.trackmyexpense.dto.AnalyticsSummary;
import com.trackmyexpense.dto.CategorySlice;
import com.trackmyexpense.dto.MonthlyPoint;
import com.trackmyexpense.entity.TransactionType;
import com.trackmyexpense.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

import static com.trackmyexpense.service.InsightsCalculator.zeroIfNull;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private static final int MONTHS = 12;

    private final TransactionRepository repository;
    private final InsightsCalculator calculator;

    public AnalyticsService(TransactionRepository repository, InsightsCalculator calculator) {
        this.repository = repository;
        this.calculator = calculator;
    }

    public List<MonthlyPoint> monthly() {
        return calculator.monthlySeries(MONTHS);
    }

    public List<CategorySlice> categories() {
        return calculator.toSlices(repository.sumByCategory(TransactionType.EXPENSE));
    }

    public AnalyticsSummary summary() {
        List<MonthlyPoint> series = calculator.monthlySeries(MONTHS);
        List<CategorySlice> categories = calculator.toSlices(
                repository.sumByCategory(TransactionType.EXPENSE));

        BigDecimal totalIncome = zeroIfNull(repository.sumByType(TransactionType.INCOME));
        BigDecimal totalExpense = zeroIfNull(repository.sumByType(TransactionType.EXPENSE));
        BigDecimal netSavings = totalIncome.subtract(totalExpense);

        BigDecimal seriesIncome = series.stream()
                .map(MonthlyPoint::getIncome)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal seriesExpense = series.stream()
                .map(MonthlyPoint::getExpense)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        MonthlyPoint current = series.get(series.size() - 1);
        MonthlyPoint previous = series.get(series.size() - 2);

        MonthlyPoint peakSpending = series.stream()
                .max(Comparator.comparing(MonthlyPoint::getExpense))
                .orElse(current);
        MonthlyPoint bestSavings = series.stream()
                .max(Comparator.comparing(MonthlyPoint::getSavings))
                .orElse(current);

        AnalyticsSummary summary = new AnalyticsSummary();
        summary.setTotalIncome(totalIncome);
        summary.setTotalExpense(totalExpense);
        summary.setNetSavings(netSavings);
        summary.setSavingsRate(calculator.savingsRate(totalIncome, netSavings));
        summary.setAverageMonthlyIncome(seriesIncome.divide(
                BigDecimal.valueOf(MONTHS), 2, RoundingMode.HALF_UP));
        summary.setAverageMonthlyExpense(seriesExpense.divide(
                BigDecimal.valueOf(MONTHS), 2, RoundingMode.HALF_UP));
        summary.setTotalTransactions(repository.count());

        summary.setCurrentMonthExpense(current.getExpense());
        summary.setPreviousMonthExpense(previous.getExpense());
        summary.setExpenseChangePercent(changePercent(current.getExpense(), previous.getExpense()));

        summary.setHighestSpendingCategory(categories.isEmpty() ? null : categories.get(0));
        summary.setPeakSpendingMonth(peakSpending.getLabel());
        summary.setPeakSpendingAmount(peakSpending.getExpense());
        summary.setBestSavingsMonth(bestSavings.getLabel());
        summary.setBestSavingsAmount(bestSavings.getSavings());
        summary.setMonthlySeries(series);
        summary.setCategoryDistribution(categories);
        return summary;
    }

    private BigDecimal changePercent(BigDecimal current, BigDecimal previous) {
        if (previous == null || previous.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return current.subtract(previous)
                .multiply(BigDecimal.valueOf(100))
                .divide(previous, 1, RoundingMode.HALF_UP);
    }
}
