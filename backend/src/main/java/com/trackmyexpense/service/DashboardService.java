package com.trackmyexpense.service;

import com.trackmyexpense.dto.DashboardSummary;
import com.trackmyexpense.dto.TransactionResponse;
import com.trackmyexpense.entity.TransactionType;
import com.trackmyexpense.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import static com.trackmyexpense.service.InsightsCalculator.zeroIfNull;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final TransactionRepository repository;
    private final InsightsCalculator calculator;

    public DashboardService(TransactionRepository repository, InsightsCalculator calculator) {
        this.repository = repository;
        this.calculator = calculator;
    }

    public DashboardSummary getSummary() {
        BigDecimal totalIncome = zeroIfNull(repository.sumByType(TransactionType.INCOME));
        BigDecimal totalExpense = zeroIfNull(repository.sumByType(TransactionType.EXPENSE));

        YearMonth currentMonth = YearMonth.now();
        LocalDate monthStart = currentMonth.atDay(1);
        LocalDate monthEnd = currentMonth.atEndOfMonth();

        BigDecimal monthlyIncome =
                zeroIfNull(repository.sumByTypeBetween(TransactionType.INCOME, monthStart, monthEnd));
        BigDecimal monthlyExpense =
                zeroIfNull(repository.sumByTypeBetween(TransactionType.EXPENSE, monthStart, monthEnd));
        BigDecimal monthlySavings = monthlyIncome.subtract(monthlyExpense);

        DashboardSummary summary = new DashboardSummary();
        summary.setTotalIncome(totalIncome);
        summary.setTotalExpense(totalExpense);
        summary.setTotalBalance(totalIncome.subtract(totalExpense));
        summary.setMonthlyIncome(monthlyIncome);
        summary.setMonthlyExpense(monthlyExpense);
        summary.setMonthlySavings(monthlySavings);
        summary.setCurrentMonthExpense(monthlyExpense);
        summary.setSavingsRate(calculator.savingsRate(monthlyIncome, monthlySavings));
        summary.setMonthLabel(currentMonth.format(
                DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)));
        summary.setTransactionCount(repository.count());

        List<TransactionResponse> recent = repository.findTop6ByOrderByDateDescIdDesc()
                .stream()
                .map(TransactionResponse::from)
                .toList();
        summary.setRecentTransactions(recent);
        summary.setMonthlySeries(calculator.monthlySeries(12));
        summary.setCategoryDistribution(calculator.toSlices(
                repository.sumByCategoryBetween(TransactionType.EXPENSE, monthStart, monthEnd)));
        return summary;
    }
}
