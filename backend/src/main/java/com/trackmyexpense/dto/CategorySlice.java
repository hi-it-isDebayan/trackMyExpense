package com.trackmyexpense.dto;

import com.trackmyexpense.entity.Category;

import java.math.BigDecimal;

/**
 * One slice of the category chart (already includes its percentage share).
 */
public class CategorySlice {

    private final String category;
    private final String categoryLabel;
    private final BigDecimal amount;
    private final BigDecimal percentage;

    public CategorySlice(Category category, BigDecimal amount, BigDecimal percentage) {
        this.category = category.name();
        this.categoryLabel = category.getLabel();
        this.amount = amount;
        this.percentage = percentage;
    }

    public String getCategory() {
        return category;
    }

    public String getCategoryLabel() {
        return categoryLabel;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getPercentage() {
        return percentage;
    }
}
