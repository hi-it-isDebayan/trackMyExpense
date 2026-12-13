package com.trackmyexpense.dto;

import com.trackmyexpense.entity.Category;

import java.math.BigDecimal;

/**
 * Used directly by a JPQL constructor expression in TransactionRepository.
 */
public class CategoryTotal {

    private final Category category;
    private final BigDecimal total;

    public CategoryTotal(Category category, BigDecimal total) {
        this.category = category;
        this.total = total == null ? BigDecimal.ZERO : total;
    }

    public Category getCategory() {
        return category;
    }

    public String getCategoryLabel() {
        return category.getLabel();
    }

    public BigDecimal getTotal() {
        return total;
    }
}
