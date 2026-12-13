package com.trackmyexpense.service;

import com.trackmyexpense.dto.AnalyticsSummary;
import com.trackmyexpense.dto.CategorySlice;
import com.trackmyexpense.dto.DashboardSummary;
import com.trackmyexpense.dto.TransactionRequest;
import com.trackmyexpense.entity.TransactionType;
import com.trackmyexpense.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DashboardAndAnalyticsTest {

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private AnalyticsService analyticsService;

    @Autowired
    private TransactionRepository repository;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        LocalDate today = LocalDate.now();
        LocalDate lastMonth = YearMonth.now().minusMonths(1).atDay(10);

        create("Salary", "10000.00", "INCOME", "Salary", today);
        create("Groceries", "4000.00", "EXPENSE", "Food", today);
        create("Fuel", "1000.00", "EXPENSE", "Transportation", lastMonth);
    }

    private void create(String title, String amount, String type, String category, LocalDate date) {
        TransactionRequest request = new TransactionRequest();
        request.setTitle(title);
        request.setAmount(new BigDecimal(amount));
        request.setType(type);
        request.setCategory(category);
        request.setDate(date);
        transactionService.create(request);
    }

    @Test
    void dashboardAddsUpIncomeExpensesAndSavings() {
        DashboardSummary summary = dashboardService.getSummary();

        assertThat(summary.getTotalIncome()).isEqualByComparingTo("10000.00");
        assertThat(summary.getTotalExpense()).isEqualByComparingTo("5000.00");
        assertThat(summary.getTotalBalance()).isEqualByComparingTo("5000.00");
        assertThat(summary.getMonthlyIncome()).isEqualByComparingTo("10000.00");
        assertThat(summary.getMonthlyExpense()).isEqualByComparingTo("4000.00");
        assertThat(summary.getMonthlySavings()).isEqualByComparingTo("6000.00");
        assertThat(summary.getSavingsRate()).isEqualByComparingTo("60.0");
        assertThat(summary.getTransactionCount()).isEqualTo(3);
        assertThat(summary.getMonthlySeries()).hasSize(12);
        assertThat(summary.getRecentTransactions()).hasSize(3);
        assertThat(summary.getCategoryDistribution()).hasSize(1);
        assertThat(summary.getCategoryDistribution().get(0).getCategory()).isEqualTo("FOOD");
    }

    @Test
    void analyticsFindsHighestSpendingCategoryAndTotals() {
        AnalyticsSummary summary = analyticsService.summary();

        assertThat(summary.getTotalIncome()).isEqualByComparingTo("10000.00");
        assertThat(summary.getTotalExpense()).isEqualByComparingTo("5000.00");
        assertThat(summary.getNetSavings()).isEqualByComparingTo("5000.00");
        assertThat(summary.getTotalTransactions()).isEqualTo(3);
        assertThat(summary.getMonthlySeries()).hasSize(12);
        assertThat(summary.getHighestSpendingCategory().getCategory()).isEqualTo("FOOD");
        assertThat(summary.getHighestSpendingCategory().getAmount()).isEqualByComparingTo("4000.00");
        // Food is 80% of the 5000 spent.
        assertThat(summary.getHighestSpendingCategory().getPercentage())
                .isEqualByComparingTo("80.0");
        assertThat(summary.getPeakSpendingAmount()).isEqualByComparingTo("4000.00");
    }

    @Test
    void analyticsUsesTheTwelveMonthWindowForAverages() {
        AnalyticsSummary summary = analyticsService.summary();
        // 5000 total expenses spread over the 12 month window.
        assertThat(summary.getAverageMonthlyExpense()).isEqualByComparingTo("416.67");
        assertThat(summary.getAverageMonthlyIncome()).isEqualByComparingTo("833.33");
    }

    @Test
    void categoriesAreSortedByAmountDescending() {
        List<CategorySlice> categories = analyticsService.categories();
        assertThat(categories).hasSize(2);
        assertThat(categories.get(0).getCategory()).isEqualTo("FOOD");
        assertThat(categories.get(1).getCategory()).isEqualTo("TRANSPORTATION");
        assertThat(TransactionType.EXPENSE).isEqualTo(TransactionType.EXPENSE);
    }

    @Test
    void emptyDatabaseReturnsZeroesInsteadOfNull() {
        repository.deleteAll();
        DashboardSummary summary = dashboardService.getSummary();

        assertThat(summary.getTotalIncome()).isEqualByComparingTo("0");
        assertThat(summary.getTotalExpense()).isEqualByComparingTo("0");
        assertThat(summary.getMonthlySavings()).isEqualByComparingTo("0");
        assertThat(summary.getTransactionCount()).isZero();
        assertThat(summary.getRecentTransactions()).isEmpty();
        assertThat(summary.getCategoryDistribution()).isEmpty();
        assertThat(summary.getMonthlySeries()).hasSize(12);
    }
}
