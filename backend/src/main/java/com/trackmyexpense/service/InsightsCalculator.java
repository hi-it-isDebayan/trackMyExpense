package com.trackmyexpense.service;

import com.trackmyexpense.dto.CategorySlice;
import com.trackmyexpense.dto.CategoryTotal;
import com.trackmyexpense.dto.MonthlyPoint;
import com.trackmyexpense.entity.Transaction;
import com.trackmyexpense.repository.TransactionRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Shared calculations used by both the dashboard and the analytics page, so the
 * two screens can never disagree with each other.
 */
@Component
public class InsightsCalculator {

    private static final DateTimeFormatter MONTH_FORMAT =
            DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);

    private final TransactionRepository repository;

    public InsightsCalculator(TransactionRepository repository) {
        this.repository = repository;
    }

    /**
     * Income/expense/savings for the last {@code months} calendar months,
     * including months that have no transactions yet (they show as zero).
     */
    public List<MonthlyPoint> monthlySeries(int months) {
        YearMonth start = YearMonth.now().minusMonths(months - 1L);

        Map<YearMonth, MonthlyPoint> points = new LinkedHashMap<>();
        for (int i = 0; i < months; i++) {
            YearMonth month = start.plusMonths(i);
            points.put(month, new MonthlyPoint(month.toString(),
                    month.format(MONTH_FORMAT)));
        }

        List<Transaction> transactions =
                repository.findByDateGreaterThanEqualOrderByDateAsc(start.atDay(1));
        for (Transaction transaction : transactions) {
            MonthlyPoint point = points.get(YearMonth.from(transaction.getDate()));
            if (point == null) {
                continue;
            }
            if (transaction.getType() == com.trackmyexpense.entity.TransactionType.INCOME) {
                point.addIncome(transaction.getAmount());
            } else {
                point.addExpense(transaction.getAmount());
            }
        }
        return new ArrayList<>(points.values());
    }

    public List<CategorySlice> toSlices(List<CategoryTotal> totals) {
        BigDecimal grandTotal = totals.stream()
                .map(CategoryTotal::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return totals.stream()
                .map(total -> new CategorySlice(total.getCategory(), total.getTotal(),
                        percentage(total.getTotal(), grandTotal)))
                .toList();
    }

    public BigDecimal percentage(BigDecimal part, BigDecimal whole) {
        if (whole == null || whole.signum() == 0 || part == null) {
            return BigDecimal.ZERO;
        }
        return part.multiply(BigDecimal.valueOf(100))
                .divide(whole, 1, RoundingMode.HALF_UP);
    }

    public BigDecimal savingsRate(BigDecimal income, BigDecimal savings) {
        if (income == null || income.signum() == 0 || savings == null) {
            return BigDecimal.ZERO;
        }
        return savings.multiply(BigDecimal.valueOf(100))
                .divide(income, 1, RoundingMode.HALF_UP);
    }

    public static BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
