package com.trackmyexpense.repository;

import com.trackmyexpense.entity.Category;
import com.trackmyexpense.entity.Transaction;
import com.trackmyexpense.entity.TransactionType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds one database query from any combination of filters. Every parameter is
 * optional, so the transactions page can search, filter by type, category or date
 * range without needing five different repository methods.
 */
public final class TransactionSpecifications {

    private TransactionSpecifications() {
    }

    public static Specification<Transaction> withFilters(String search,
                                                         TransactionType type,
                                                         Category category,
                                                         LocalDate from,
                                                         LocalDate to) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (type != null) {
                predicates.add(builder.equal(root.get("type"), type));
            }
            if (category != null) {
                predicates.add(builder.equal(root.get("category"), category));
            }
            if (from != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("date"), from));
            }
            if (to != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("date"), to));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("title")), pattern),
                        builder.like(builder.lower(root.get("description")), pattern)
                ));
            }

            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
