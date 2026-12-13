package com.trackmyexpense.dto;

import java.math.BigDecimal;

/**
 * Income, expense and savings for one calendar month.
 */
public class MonthlyPoint {

    private final String month;
    private final String label;
    private BigDecimal income = BigDecimal.ZERO;
    private BigDecimal expense = BigDecimal.ZERO;

    public MonthlyPoint(String month, String label) {
        this.month = month;
        this.label = label;
    }

    public String getMonth() {
        return month;
    }

    public String getLabel() {
        return label;
    }

    public BigDecimal getIncome() {
        return income;
    }

    public void addIncome(BigDecimal value) {
        this.income = this.income.add(value);
    }

    public BigDecimal getExpense() {
        return expense;
    }

    public void addExpense(BigDecimal value) {
        this.expense = this.expense.add(value);
    }

    public BigDecimal getSavings() {
        return income.subtract(expense);
    }
}
