package com.trackmyexpense.dto;

import java.math.BigDecimal;
import java.util.List;

public class AnalyticsSummary {

    private BigDecimal totalIncome;
    private BigDecimal totalExpense;
    private BigDecimal netSavings;
    private BigDecimal savingsRate;
    private BigDecimal averageMonthlyIncome;
    private BigDecimal averageMonthlyExpense;
    private long totalTransactions;
    private BigDecimal currentMonthExpense;
    private BigDecimal previousMonthExpense;
    private BigDecimal expenseChangePercent;
    private CategorySlice highestSpendingCategory;
    private String peakSpendingMonth;
    private BigDecimal peakSpendingAmount;
    private String bestSavingsMonth;
    private BigDecimal bestSavingsAmount;
    private List<MonthlyPoint> monthlySeries;
    private List<CategorySlice> categoryDistribution;

    public BigDecimal getTotalIncome() {
        return totalIncome;
    }

    public void setTotalIncome(BigDecimal totalIncome) {
        this.totalIncome = totalIncome;
    }

    public BigDecimal getTotalExpense() {
        return totalExpense;
    }

    public void setTotalExpense(BigDecimal totalExpense) {
        this.totalExpense = totalExpense;
    }

    public BigDecimal getNetSavings() {
        return netSavings;
    }

    public void setNetSavings(BigDecimal netSavings) {
        this.netSavings = netSavings;
    }

    public BigDecimal getSavingsRate() {
        return savingsRate;
    }

    public void setSavingsRate(BigDecimal savingsRate) {
        this.savingsRate = savingsRate;
    }

    public BigDecimal getAverageMonthlyIncome() {
        return averageMonthlyIncome;
    }

    public void setAverageMonthlyIncome(BigDecimal averageMonthlyIncome) {
        this.averageMonthlyIncome = averageMonthlyIncome;
    }

    public BigDecimal getAverageMonthlyExpense() {
        return averageMonthlyExpense;
    }

    public void setAverageMonthlyExpense(BigDecimal averageMonthlyExpense) {
        this.averageMonthlyExpense = averageMonthlyExpense;
    }

    public long getTotalTransactions() {
        return totalTransactions;
    }

    public void setTotalTransactions(long totalTransactions) {
        this.totalTransactions = totalTransactions;
    }

    public BigDecimal getCurrentMonthExpense() {
        return currentMonthExpense;
    }

    public void setCurrentMonthExpense(BigDecimal currentMonthExpense) {
        this.currentMonthExpense = currentMonthExpense;
    }

    public BigDecimal getPreviousMonthExpense() {
        return previousMonthExpense;
    }

    public void setPreviousMonthExpense(BigDecimal previousMonthExpense) {
        this.previousMonthExpense = previousMonthExpense;
    }

    public BigDecimal getExpenseChangePercent() {
        return expenseChangePercent;
    }

    public void setExpenseChangePercent(BigDecimal expenseChangePercent) {
        this.expenseChangePercent = expenseChangePercent;
    }

    public CategorySlice getHighestSpendingCategory() {
        return highestSpendingCategory;
    }

    public void setHighestSpendingCategory(CategorySlice highestSpendingCategory) {
        this.highestSpendingCategory = highestSpendingCategory;
    }

    public String getPeakSpendingMonth() {
        return peakSpendingMonth;
    }

    public void setPeakSpendingMonth(String peakSpendingMonth) {
        this.peakSpendingMonth = peakSpendingMonth;
    }

    public BigDecimal getPeakSpendingAmount() {
        return peakSpendingAmount;
    }

    public void setPeakSpendingAmount(BigDecimal peakSpendingAmount) {
        this.peakSpendingAmount = peakSpendingAmount;
    }

    public String getBestSavingsMonth() {
        return bestSavingsMonth;
    }

    public void setBestSavingsMonth(String bestSavingsMonth) {
        this.bestSavingsMonth = bestSavingsMonth;
    }

    public BigDecimal getBestSavingsAmount() {
        return bestSavingsAmount;
    }

    public void setBestSavingsAmount(BigDecimal bestSavingsAmount) {
        this.bestSavingsAmount = bestSavingsAmount;
    }

    public List<MonthlyPoint> getMonthlySeries() {
        return monthlySeries;
    }

    public void setMonthlySeries(List<MonthlyPoint> monthlySeries) {
        this.monthlySeries = monthlySeries;
    }

    public List<CategorySlice> getCategoryDistribution() {
        return categoryDistribution;
    }

    public void setCategoryDistribution(List<CategorySlice> categoryDistribution) {
        this.categoryDistribution = categoryDistribution;
    }
}
