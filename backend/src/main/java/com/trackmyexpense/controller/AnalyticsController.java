package com.trackmyexpense.controller;

import com.trackmyexpense.dto.AnalyticsSummary;
import com.trackmyexpense.dto.CategorySlice;
import com.trackmyexpense.dto.MonthlyPoint;
import com.trackmyexpense.service.AnalyticsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService service;

    public AnalyticsController(AnalyticsService service) {
        this.service = service;
    }

    @GetMapping("/monthly")
    public List<MonthlyPoint> monthly() {
        return service.monthly();
    }

    @GetMapping("/categories")
    public List<CategorySlice> categories() {
        return service.categories();
    }

    @GetMapping("/summary")
    public AnalyticsSummary summary() {
        return service.summary();
    }
}
