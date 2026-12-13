package com.trackmyexpense.dto;

import com.trackmyexpense.entity.Transaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public class TransactionResponse {

    private Long id;
    private String title;
    private BigDecimal amount;
    private String type;
    private String category;
    private String categoryLabel;
    private LocalDate date;
    private String description;
    private Instant createdAt;

    public static TransactionResponse from(Transaction transaction) {
        TransactionResponse response = new TransactionResponse();
        response.id = transaction.getId();
        response.title = transaction.getTitle();
        response.amount = transaction.getAmount();
        response.type = transaction.getType().name();
        response.category = transaction.getCategory().name();
        response.categoryLabel = transaction.getCategory().getLabel();
        response.date = transaction.getDate();
        response.description = transaction.getDescription();
        response.createdAt = transaction.getCreatedAt();
        return response;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getType() {
        return type;
    }

    public String getCategory() {
        return category;
    }

    public String getCategoryLabel() {
        return categoryLabel;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getDescription() {
        return description;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
