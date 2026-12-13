package com.trackmyexpense.service;

import com.trackmyexpense.dto.TransactionRequest;
import com.trackmyexpense.dto.TransactionResponse;
import com.trackmyexpense.entity.Category;
import com.trackmyexpense.entity.Transaction;
import com.trackmyexpense.entity.TransactionType;
import com.trackmyexpense.exception.InvalidRequestException;
import com.trackmyexpense.exception.ResourceNotFoundException;
import com.trackmyexpense.repository.TransactionRepository;
import com.trackmyexpense.repository.TransactionSpecifications;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
public class TransactionService {

    private final TransactionRepository repository;

    public TransactionService(TransactionRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> search(String search, String type, String category,
                                            LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidRequestException("The start date must be before the end date.");
        }

        TransactionType parsedType = parseType(type);
        Category parsedCategory = parseCategory(category);

        Sort newestFirst = Sort.by(Sort.Order.desc("date"), Sort.Order.desc("id"));
        return repository.findAll(
                        TransactionSpecifications.withFilters(search, parsedType, parsedCategory, from, to),
                        newestFirst)
                .stream()
                .map(TransactionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public TransactionResponse findById(Long id) {
        return TransactionResponse.from(getEntity(id));
    }

    @Transactional
    public TransactionResponse create(TransactionRequest request) {
        Transaction transaction = new Transaction();
        apply(transaction, request);
        return TransactionResponse.from(repository.save(transaction));
    }

    @Transactional
    public TransactionResponse update(Long id, TransactionRequest request) {
        Transaction transaction = getEntity(id);
        apply(transaction, request);
        return TransactionResponse.from(repository.save(transaction));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(getEntity(id));
    }

    private Transaction getEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction " + id + " was not found."));
    }

    private void apply(Transaction transaction, TransactionRequest request) {
        TransactionType type = parseType(request.getType());
        Category category = parseCategory(request.getCategory());

        if (category.getType() != type) {
            throw new InvalidRequestException("Category '" + category.getLabel()
                    + "' cannot be used with the " + type.name() + " type.");
        }

        BigDecimal amount = request.getAmount();
        if (amount == null || amount.signum() <= 0) {
            throw new InvalidRequestException("Amount must be greater than zero.");
        }
        if (amount.scale() > 2) {
            throw new InvalidRequestException("Amount can have at most 2 decimal places.");
        }
        if (amount.precision() - amount.scale() > 10) {
            throw new InvalidRequestException("Amount is too large.");
        }

        String title = request.getTitle() == null ? "" : request.getTitle().trim();
        if (title.isEmpty()) {
            throw new InvalidRequestException("Title is required.");
        }
        if (title.length() > 120) {
            throw new InvalidRequestException("Title cannot be longer than 120 characters.");
        }

        if (request.getDate() == null) {
            throw new InvalidRequestException("Date is required.");
        }
        if (request.getDate().isAfter(LocalDate.now())) {
            throw new InvalidRequestException("Date cannot be in the future.");
        }

        String description = request.getDescription() == null ? null : request.getDescription().trim();
        if (description != null && description.isEmpty()) {
            description = null;
        }
        if (description != null && description.length() > 500) {
            throw new InvalidRequestException("Description cannot be longer than 500 characters.");
        }

        transaction.setTitle(title);
        transaction.setAmount(amount.setScale(2));
        transaction.setType(type);
        transaction.setCategory(category);
        transaction.setDate(request.getDate());
        transaction.setDescription(description);
    }

    public static TransactionType parseType(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "INCOME" -> TransactionType.INCOME;
            case "EXPENSE" -> TransactionType.EXPENSE;
            default -> throw new InvalidRequestException(
                    "Type must be either INCOME or EXPENSE, not '" + value + "'.");
        };
    }

    public static Category parseCategory(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Category.fromValue(value)
                .orElseThrow(() -> new InvalidRequestException("Unknown category '" + value + "'."));
    }
}
