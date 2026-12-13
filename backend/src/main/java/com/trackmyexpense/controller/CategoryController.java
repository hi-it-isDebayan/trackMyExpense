package com.trackmyexpense.controller;

import com.trackmyexpense.dto.CategoryOptions;
import com.trackmyexpense.entity.Category;
import com.trackmyexpense.entity.TransactionType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    @GetMapping
    public CategoryOptions categories() {
        return new CategoryOptions(Category.byType(TransactionType.INCOME),
                Category.byType(TransactionType.EXPENSE));
    }
}
