package com.trackmyexpense.dto;

import com.trackmyexpense.entity.Category;

import java.util.List;

/**
 * Category dropdown data for the transaction form, grouped by transaction type.
 */
public class CategoryOptions {

    public record Option(String value, String label) {
        public static Option from(Category category) {
            return new Option(category.name(), category.getLabel());
        }
    }

    private final List<Option> income;
    private final List<Option> expense;

    public CategoryOptions(List<Category> income, List<Category> expense) {
        this.income = income.stream().map(Option::from).toList();
        this.expense = expense.stream().map(Option::from).toList();
    }

    public List<Option> getIncome() {
        return income;
    }

    public List<Option> getExpense() {
        return expense;
    }
}
