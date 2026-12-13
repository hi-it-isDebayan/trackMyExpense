/* Analytics: 12-month trends, category distribution and derived insights. */
(function () {
    "use strict";

    var PALETTE = ["#6366f1", "#0ea5e9", "#ec4899", "#8b5cf6", "#10b981",
        "#f59e0b", "#f97316", "#14b8a6", "#ef4444", "#a855f7", "#84cc16", "#64748b"];

    var CATEGORY_COLORS = {
        FOOD: "#6366f1",
        TRANSPORTATION: "#0ea5e9",
        SHOPPING: "#ec4899",
        EDUCATION: "#8b5cf6",
        HEALTHCARE: "#10b981",
        ENTERTAINMENT: "#f59e0b",
        BILLS: "#f97316",
        OTHER_EXPENSES: "#64748b"
    };

    document.addEventListener("DOMContentLoaded", init);

    async function init() {
        var results = await Promise.allSettled([
            Api.get("/analytics/summary"),
            Api.get("/analytics/monthly"),
            Api.get("/analytics/categories")
        ]);

        if (results[0].status === "rejected") {
            var error = results[0].reason;
            document.getElementById("analyticsError").classList.remove("hidden");
            document.getElementById("analyticsErrorText").textContent = error.message;
            ["trendLoading", "categoryLoading"].forEach(function (id) {
                document.getElementById(id).classList.add("hidden");
            });
            document.getElementById("monthlyBody").innerHTML =
                '<tr><td colspan="4"><div class="empty"><p>Data could not be loaded.</p></div></td></tr>';
            return;
        }

        var summary = results[0].value;
        var monthly = results[0].value.monthlySeries || [];
        var categories = results[0].value.categoryDistribution || [];

        renderKpis(summary);
        renderInsights(summary);
        renderMonthlyTable(monthly);
        renderBreakdown(categories);
        renderCharts(monthly, categories);

        if (summary.totalTransactions === 0) {
            document.getElementById("analyticsEmpty").classList.remove("hidden");
        }
    }

    function categoryColor(category, index) {
        return CATEGORY_COLORS[category] || PALETTE[index % PALETTE.length];
    }

    function renderKpis(summary) {
        document.getElementById("analyticsIncome").textContent = App.formatMoney(summary.totalIncome);
        document.getElementById("analyticsExpense").textContent = App.formatMoney(summary.totalExpense);
        document.getElementById("analyticsSavings").textContent = App.formatMoney(summary.netSavings);
        document.getElementById("analyticsRate").textContent = summary.savingsRate + "%";

        document.getElementById("analyticsIncomeFoot").textContent =
            "Average " + App.formatMoney(summary.averageMonthlyIncome) + " / month";
        document.getElementById("analyticsExpenseFoot").textContent =
            "Average " + App.formatMoney(summary.averageMonthlyExpense) + " / month";

        var savings = Number(summary.netSavings);
        document.getElementById("analyticsSavingsFoot").innerHTML =
            '<span class="delta ' + (savings >= 0 ? "up" : "down") + '">' +
            (savings >= 0 ? "Positive" : "Negative") + "</span>" +
            "<span>" + App.escapeHtml(summary.totalTransactions) + " transactions</span>";

        var change = summary.expenseChangePercent;
        document.getElementById("analyticsRateFoot").innerHTML =
            '<span class="delta ' + (Number(change) > 0 ? "down" : "up") + '">' +
            (Number(change) > 0 ? "+" : "") + App.escapeHtml(String(change)) + "%</span>" +
            "<span>vs last month</span>";
    }

    function renderInsights(summary) {
        var top = summary.highestSpendingCategory;
        if (top) {
            document.getElementById("topCategory").textContent = top.categoryLabel;
            document.getElementById("topCategorySub").textContent =
                App.formatMoney(top.amount) + " · " + top.percentage + "% of expenses";
        } else {
            document.getElementById("topCategory").textContent = "No expenses yet";
            document.getElementById("topCategorySub").textContent = "Add expenses to see insights";
        }

        document.getElementById("peakMonth").textContent = summary.peakSpendingMonth || "—";
        document.getElementById("peakMonthSub").textContent =
            summary.peakSpendingAmount
                ? "Spent " + App.formatMoney(summary.peakSpendingAmount) + " in that month"
                : "No spending recorded";

        document.getElementById("bestMonth").textContent = summary.bestSavingsMonth || "—";
        document.getElementById("bestMonthSub").textContent =
            summary.bestSavingsAmount
                ? "Saved " + App.formatMoney(summary.bestSavingsAmount)
                : "No savings recorded";
    }

    function renderMonthlyTable(series) {
        var body = document.getElementById("monthlyBody");
        if (!series || series.length === 0) {
            body.innerHTML = '<tr><td colspan="4"><div class="empty"><p>No monthly data yet.</p></div></td></tr>';
            return;
        }
        body.innerHTML = series.slice().reverse().map(function (point) {
            var savings = Number(point.income) - Number(point.expense);
            return "<tr>" +
                '<td class="tx-title">' + App.escapeHtml(point.label) + "</td>" +
                '<td style="text-align:right;" class="amount income">' + App.formatMoney(point.income) + "</td>" +
                '<td style="text-align:right;" class="amount expense">' + App.formatMoney(point.expense) + "</td>" +
                '<td style="text-align:right;" class="amount ' + (savings >= 0 ? "income" : "expense") + '">' +
                App.formatMoney(savings) + "</td>" +
                "</tr>";
        }).join("");
    }

    function renderBreakdown(categories) {
        var list = document.getElementById("breakdownList");
        var empty = document.getElementById("breakdownEmpty");

        document.getElementById("categoryCount").textContent =
            categories.length + (categories.length === 1 ? " category" : " categories");

        if (categories.length === 0) {
            list.innerHTML = "";
            empty.classList.remove("hidden");
            return;
        }

        empty.classList.add("hidden");
        list.innerHTML = categories.map(function (item, index) {
            var color = categoryColor(item.category, index);
            return '<div class="breakdown-row">' +
                '<span class="breakdown-name"><span class="category-dot" style="background:' + color + '"></span>' +
                App.escapeHtml(item.categoryLabel) +
                '<span class="breakdown-percent">' + item.percentage + "%</span></span>" +
                '<span class="breakdown-amount">' + App.formatMoney(item.amount) + "</span>" +
                '<div class="breakdown-bar"><span style="width:' + Math.max(1, Number(item.percentage)) +
                "%;background:" + color + ';"></span></div>' +
                "</div>";
        }).join("");
    }

    function renderCharts(series, categories) {
        Chart.defaults.font.family = getComputedStyle(document.body).fontFamily;
        Chart.defaults.color = "#67768d";
        Chart.defaults.borderColor = "#edf1f7";

        var labels = series.map(function (point) { return point.label; });
        var income = series.map(function (point) { return Number(point.income); });
        var expense = series.map(function (point) { return Number(point.expense); });
        var savings = series.map(function (point) {
            return Number(point.income) - Number(point.expense);
        });

        var currencyTick = {
            callback: function (value) {
                return App.formatMoney(value, true);
            }
        };

        new Chart(document.getElementById("trendChart"), {
            type: "bar",
            data: {
                labels: labels,
                datasets: [
                    {
                        type: "bar",
                        label: "Income",
                        data: income,
                        backgroundColor: "rgba(5, 150, 105, .78)",
                        hoverBackgroundColor: "#059669",
                        borderRadius: 5,
                        maxBarThickness: 14
                    },
                    {
                        type: "bar",
                        label: "Expenses",
                        data: expense,
                        backgroundColor: "rgba(225, 29, 72, .7)",
                        hoverBackgroundColor: "#e11d48",
                        borderRadius: 5,
                        maxBarThickness: 14
                    },
                    {
                        type: "line",
                        label: "Savings",
                        data: savings,
                        borderColor: "#4f46e5",
                        backgroundColor: "transparent",
                        borderWidth: 2.5,
                        tension: .35,
                        pointRadius: 0,
                        pointHoverRadius: 4,
                        pointHoverBackgroundColor: "#4f46e5",
                        pointHoverBorderWidth: 2,
                        pointHoverBorderColor: "#fff"
                    }
                ]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                interaction: { mode: "index", intersect: false },
                plugins: {
                    legend: {
                        position: "top",
                        align: "end",
                        labels: { boxWidth: 9, boxHeight: 9, usePointStyle: true, pointStyle: "circle", padding: 16 }
                    },
                    tooltip: {
                        callbacks: {
                            label: function (context) {
                                return context.dataset.label + ": " + App.formatMoney(context.parsed.y);
                            }
                        }
                    }
                },
                scales: {
                    x: { grid: { display: false }, ticks: { maxRotation: 0, autoSkipPadding: 12 } },
                    y: {
                        beginAtZero: true,
                        grid: { color: "#eef2f7" },
                        border: { display: false },
                        ticks: currencyTick
                    }
                }
            }
        });
        document.getElementById("trendLoading").classList.add("hidden");

        var canvas = document.getElementById("categoryChart");
        if (categories.length === 0) {
            canvas.classList.add("hidden");
            document.getElementById("categoryEmpty").classList.remove("hidden");
        } else {
            new Chart(canvas, {
                type: "doughnut",
                data: {
                    labels: categories.map(function (item) { return item.categoryLabel; }),
                    datasets: [{
                        data: categories.map(function (item) { return Number(item.amount); }),
                        backgroundColor: categories.map(function (item, index) {
                            return categoryColor(item.category, index);
                        }),
                        borderWidth: 0,
                        hoverOffset: 5
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    cutout: "64%",
                    plugins: {
                        legend: {
                            position: "bottom",
                            labels: {
                                boxWidth: 8,
                                boxHeight: 8,
                                usePointStyle: true,
                                pointStyle: "circle",
                                padding: 11,
                                font: { size: 11 }
                            }
                        },
                        tooltip: {
                            callbacks: {
                                label: function (context) {
                                    var item = categories[context.dataIndex];
                                    return " " + item.categoryLabel + ": " + App.formatMoney(item.amount) +
                                        " (" + item.percentage + "%)";
                                }
                            }
                        }
                    }
                }
            });
        }
        document.getElementById("categoryLoading").classList.add("hidden");
    }
})();
