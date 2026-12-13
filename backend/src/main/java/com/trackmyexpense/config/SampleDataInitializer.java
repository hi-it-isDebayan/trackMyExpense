package com.trackmyexpense.config;

import com.trackmyexpense.entity.Category;
import com.trackmyexpense.entity.Transaction;
import com.trackmyexpense.entity.TransactionType;
import com.trackmyexpense.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Inserts realistic demo transactions the first time the application starts so
 * the dashboard and charts are not empty. If the table already contains rows,
 * nothing is inserted - restarting the app never duplicates data.
 *
 * Disable with app.seed-data=false (or SEED_DATA=false).
 */
@Component
public class SampleDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SampleDataInitializer.class);
    private static final int MONTHS = 12;

    private final TransactionRepository repository;
    private final boolean seedData;

    public SampleDataInitializer(TransactionRepository repository,
                                 @Value("${app.seed-data:true}") boolean seedData) {
        this.repository = repository;
        this.seedData = seedData;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedData) {
            log.info("Sample data is disabled (app.seed-data=false).");
            return;
        }
        long existing = repository.count();
        if (existing > 0) {
            log.info("Database already contains {} transactions - sample data skipped.", existing);
            return;
        }

        Random random = new Random(2024);
        LocalDate today = LocalDate.now();
        List<Transaction> transactions = new ArrayList<>();

        for (int monthsAgo = MONTHS - 1; monthsAgo >= 0; monthsAgo--) {
            YearMonth month = YearMonth.now().minusMonths(monthsAgo);
            boolean latest = monthsAgo == 0;

            // ---------------- Income ----------------
            add(transactions, month, 1, "Monthly salary", 85000,
                    TransactionType.INCOME, Category.SALARY,
                    "Salary credited by employer", today);

            if (random.nextDouble() < 0.65) {
                add(transactions, month, 7, "Freelance project", between(random, 8000, 22000),
                        TransactionType.INCOME, Category.FREELANCING,
                        "Payment from a freelance client", today);
            }
            if (monthsAgo % 3 == 0) {
                add(transactions, month, 15, "Mutual fund dividend", 3500,
                        TransactionType.INCOME, Category.INVESTMENTS,
                        "Quarterly dividend payout", today);
            }
            if (random.nextDouble() < 0.2) {
                add(transactions, month, 21, "Small business income", between(random, 15000, 40000),
                        TransactionType.INCOME, Category.BUSINESS,
                        "Weekend business sales", today);
            }
            if (random.nextDouble() < 0.15) {
                add(transactions, month, 25, "Cashback reward", between(random, 300, 1200),
                        TransactionType.INCOME, Category.OTHER_INCOME,
                        "Credit card cashback", today);
            }

            // ---------------- Expenses ----------------
            add(transactions, month, 3, "Monthly rent", 18000,
                    TransactionType.EXPENSE, Category.BILLS,
                    "House rent payment", today);
            add(transactions, month, 8, "Electricity bill", between(random, 1200, 2600),
                    TransactionType.EXPENSE, Category.BILLS,
                    "Monthly electricity usage", today);
            add(transactions, month, 10, "Internet plan", 999,
                    TransactionType.EXPENSE, Category.BILLS,
                    "Broadband subscription", today);

            add(transactions, month, 5, "Groceries", between(random, 2500, 6000),
                    TransactionType.EXPENSE, Category.FOOD,
                    "Weekly grocery shopping", today);
            add(transactions, month, 20, "Groceries", between(random, 2000, 5000),
                    TransactionType.EXPENSE, Category.FOOD,
                    "Groceries for the second half of the month", today);
            add(transactions, month, 14, "Dinner with friends", between(random, 800, 2200),
                    TransactionType.EXPENSE, Category.FOOD,
                    "Restaurant bill", today);

            add(transactions, month, 6, "Fuel", between(random, 1800, 3200),
                    TransactionType.EXPENSE, Category.TRANSPORTATION,
                    "Petrol for the daily commute", today);

            add(transactions, month, 12, "Streaming subscription", 649,
                    TransactionType.EXPENSE, Category.ENTERTAINMENT,
                    "Monthly streaming plan", today);
            if (random.nextDouble() < 0.5) {
                add(transactions, month, 22, "Movie night", between(random, 500, 1500),
                        TransactionType.EXPENSE, Category.ENTERTAINMENT,
                        "Cinema tickets", today);
            }
            if (random.nextDouble() < 0.5) {
                add(transactions, month, 18, "Online shopping", between(random, 1500, 6000),
                        TransactionType.EXPENSE, Category.SHOPPING,
                        "Clothing and household items", today);
            }
            if (random.nextDouble() < 0.3) {
                add(transactions, month, 16, "Pharmacy", between(random, 600, 3500),
                        TransactionType.EXPENSE, Category.HEALTHCARE,
                        "Medicines and check-up", today);
            }
            if (random.nextDouble() < 0.25) {
                add(transactions, month, 9, "Online course", between(random, 1500, 5000),
                        TransactionType.EXPENSE, Category.EDUCATION,
                        "Skill development course", today);
            }
            if (random.nextDouble() < 0.3 && !latest) {
                add(transactions, month, 27, "Miscellaneous", between(random, 400, 1500),
                        TransactionType.EXPENSE, Category.OTHER_EXPENSES,
                        "Small unplanned purchase", today);
            }
        }

        repository.saveAll(transactions);
        log.info("Inserted {} sample transactions for the last {} months.", transactions.size(), MONTHS);
    }

    private int between(Random random, int min, int max) {
        return min + random.nextInt(max - min + 1);
    }

    private void add(List<Transaction> transactions, YearMonth month, int day, String title,
                     double amount, TransactionType type, Category category,
                     String description, LocalDate today) {
        LocalDate date = month.atDay(Math.min(day, month.lengthOfMonth()));
        if (date.isAfter(today)) {
            return;
        }
        Transaction transaction = new Transaction();
        transaction.setTitle(title);
        transaction.setAmount(BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP));
        transaction.setType(type);
        transaction.setCategory(category);
        transaction.setDate(date);
        transaction.setDescription(description);
        transactions.add(transaction);
    }
}
