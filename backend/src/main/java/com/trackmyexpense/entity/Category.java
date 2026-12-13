package com.trackmyexpense.entity;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Fixed list of categories. Each category belongs to exactly one transaction type,
 * which lets the application reject combinations such as an income transaction
 * labelled "Food".
 */
public enum Category {

    SALARY("Salary", TransactionType.INCOME),
    FREELANCING("Freelancing", TransactionType.INCOME),
    BUSINESS("Business", TransactionType.INCOME),
    INVESTMENTS("Investments", TransactionType.INCOME),
    OTHER_INCOME("Other Income", TransactionType.INCOME),

    FOOD("Food", TransactionType.EXPENSE),
    TRANSPORTATION("Transportation", TransactionType.EXPENSE),
    SHOPPING("Shopping", TransactionType.EXPENSE),
    EDUCATION("Education", TransactionType.EXPENSE),
    HEALTHCARE("Healthcare", TransactionType.EXPENSE),
    ENTERTAINMENT("Entertainment", TransactionType.EXPENSE),
    BILLS("Bills", TransactionType.EXPENSE),
    OTHER_EXPENSES("Other Expenses", TransactionType.EXPENSE);

    private final String label;
    private final TransactionType type;

    Category(String label, TransactionType type) {
        this.label = label;
        this.type = type;
    }

    public String getLabel() {
        return label;
    }

    public TransactionType getType() {
        return type;
    }

    public static List<Category> byType(TransactionType type) {
        return Arrays.stream(values())
                .filter(category -> category.type == type)
                .toList();
    }

    /**
     * Accepts "FOOD", "food", "Food" or "other expenses" and returns the matching
     * category. Returning an empty Optional lets the caller build a friendly error.
     */
    public static Optional<Category> fromValue(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT)
                .replace('-', '_')
                .replace(' ', '_');
        for (Category category : values()) {
            if (category.name().equals(normalized)) {
                return Optional.of(category);
            }
        }
        for (Category category : values()) {
            if (category.label.toUpperCase(Locale.ROOT).equals(value.trim().toUpperCase(Locale.ROOT))) {
                return Optional.of(category);
            }
        }
        return Optional.empty();
    }
}
