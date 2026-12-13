package com.trackmyexpense.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Friendly page URLs ("/transactions") that forward to the static HTML files.
 * Keeps the address bar tidy without pulling in a frontend framework.
 */
@Controller
public class PageController {

    @GetMapping({"/", "/dashboard"})
    public String dashboard() {
        return "forward:/index.html";
    }

    @GetMapping("/transactions")
    public String transactions() {
        return "forward:/transactions.html";
    }

    @GetMapping("/transactions/new")
    public String newTransaction() {
        return "forward:/add-transaction.html";
    }

    @GetMapping("/analytics")
    public String analytics() {
        return "forward:/analytics.html";
    }

    @GetMapping("/about")
    public String about() {
        return "forward:/about.html";
    }
}
