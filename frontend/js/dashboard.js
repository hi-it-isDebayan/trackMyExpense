/* Dashboard: loads /api/dashboard/summary and renders the cards + charts. */
(function () {
    "use strict";

    var PALETTE = ["#6366f1", "#8b5cf6", "#ec4899", "#f59e0b", "#10b981",
        "#0ea5e9", "#f97316", "#14b8a6", "#ef4444", "#a855f7", "#84cc16", "#64748b"];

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
        var summary;
        try {
            summary = await Api.get("/dashboard/summary");
        } catch (error) {
            document.getElementById("dashboardError").classList.remove("hidden");
            document.getElementById("dashboardErrorText").textContent = error.message;
            document.querySelectorAll(".chart-loading").forEach(function (element) {
                element.classList.add("hidden");
            });
            document.getElementById("recentBody").innerHTML =
                '<tr><td colspan="5"><div class="empty"><p>Dashboard data could not be loaded.</p></div></td></tr>';
            return;
        }

        renderKpis(summary);
        renderSnapshot(summary);
        renderRecent(summary.recentTransactions);
        renderCharts(summary);

        if (summary.transactionCount === 0) {
            document.getElementById("getStarted").classList.remove("hidden");
        }
    }

    function renderKpis(summary) {
        document.getElementById("kpiBalance").textContent = App.formatMoney(summary.totalBalance);
        document.getElementById("kpiIncome").textContent = App.formatMoney(summary.totalIncome);
        document.getElementById("kpiExpense").textContent = App.formatMoney(summary.totalExpense);
        document.getElementById("kpiSavings").textContent = App.formatMoney(summary.monthlySavings);

        if (summary.transactionCount === 0) {
            document.getElementById("kpiBalanceFoot").innerHTML =
                '<span class="delta">Empty ledger</span><span>Add a transaction to begin</span>';
            document.getElementById("kpiIncomeFoot").innerHTML =
                '<span class="delta">No income yet</span><span>This month</span>';
            document.getElementById("kpiExpenseFoot").innerHTML =
                '<span class="delta">No expenses yet</span><span>This month</span>';
            document.getElementById("kpiSavingsFoot").innerHTML =
                '<span class="delta">Nothing recorded</span><span>This month</span>';
            return;
        }

        var savingsPositive = Number(summary.monthlySavings) >= 0;
        document.getElementById("kpiBalanceFoot").innerHTML =
            '<span class="delta ' + (Number(summary.totalBalance) >= 0 ? "up" : "down") + '">' +
            (Number(summary.totalBalance) >= 0 ? "In profit" : "Overspent") + "</span>" +
            "<span>Income − expenses</span>";

        document.getElementById("kpiIncomeFoot").innerHTML =
            '<span class="delta up">This month</span><span>' +
            App.escapeHtml(App.formatMoney(summary.monthlyIncome)) + "</span>";

        document.getElementById("kpiExpenseFoot").innerHTML =
            '<span class="delta down">This month</span><span>' +
            App.escapeHtml(App.formatMoney(summary.monthlyExpense)) + "</span>";

        document.getElementById("kpiSavingsFoot").innerHTML =
            '<span class="delta ' + (savingsPositive ? "up" : "down") + '">' +
            (savingsPositive ? "On track" : "Negative") + "</span>" +
            "<span>Savings rate " + App.escapeHtml(String(summary.savingsRate)) + "%</span>";
    }

    function renderSnapshot(summary) {
        var income = Number(summary.monthlyIncome);
        var expense = Number(summary.monthlyExpense);
        var savings = Number(summary.monthlySavings);
        var scale = Math.max(income, expense, Math.abs(savings), 1);

        document.getElementById("snapIncome").textContent = App.formatMoney(income);
        document.getElementById("snapExpense").textContent = App.formatMoney(expense);
        document.getElementById("snapSavings").textContent = App.formatMoney(savings);
        document.getElementById("snapTransactionCount").textContent = summary.transactionCount;
        document.getElementById("snapSavingsRate").textContent = summary.savingsRate + "%";
        document.getElementById("snapshotSub").textContent = summary.monthLabel + " snapshot";

        var bars = document.querySelectorAll("#monthlySnapshot .breakdown-bar span");
        var hasData = Number(summary.transactionCount) > 0;
        if (bars.length === 3) {
            bars[0].style.width = hasData ? Math.max(2, (income / scale) * 100) + "%" : "0%";
            bars[1].style.width = hasData ? Math.max(2, (expense / scale) * 100) + "%" : "0%";
            bars[2].style.width = hasData ? Math.max(2, (Math.abs(savings) / scale) * 100) + "%" : "0%";
        }
    }

    function categoryColor(category, index) {
        return CATEGORY_COLORS[category] || PALETTE[index % PALETTE.length];
    }

    function renderRecent(transactions) {
        var body = document.getElementById("recentBody");
        var empty = document.getElementById("recentEmpty");

        if (!transactions || transactions.length === 0) {
            body.innerHTML = "";
            empty.classList.remove("hidden");
            return;
        }

        empty.classList.add("hidden");
        body.innerHTML = transactions.map(function (tx) {
            var isIncome = tx.type === "INCOME";
            var color = isIncome ? "#059669" : categoryColor(tx.category, 0);
            return '<tr>' +
                '<td><div class="tx-title">' + App.escapeHtml(tx.title) + "</div>" +
                (tx.description ? '<div class="tx-desc">' + App.escapeHtml(tx.description) + "</div>" : "") + "</td>" +
                '<td><span class="category-chip"><span class="category-dot" style="background:' + color + '"></span>' +
                App.escapeHtml(tx.categoryLabel) + "</span></td>" +
                '<td class="date-cell">' + App.escapeHtml(App.formatDate(tx.date)) + "</td>" +
                '<td><span class="badge ' + (isIncome ? "badge-income" : "badge-expense") + '">' +
                '<span class="dot"></span>' + (isIncome ? "Income" : "Expense") + "</span></td>" +
                '<td style="text-align:right;"><span class="amount ' + (isIncome ? "income" : "expense") + '">' +
                (isIncome ? "+" : "−") + App.formatMoney(tx.amount) + "</span></td>" +
                "</tr>";
        }).join("");
    }

    function renderCharts(summary) {
        if (summary.transactionCount === 0) {
            ["incomeExpense", "spendingTrend"].forEach(function (id) {
                document.getElementById(id + "Chart").classList.add("hidden");
                document.getElementById(id + "Empty").classList.remove("hidden");
            });
            document.getElementById("categoryChart").classList.add("hidden");
            document.getElementById("categoryChartEmpty").classList.remove("hidden");
            document.querySelectorAll(".chart-loading").forEach(function (element) {
                element.classList.add("hidden");
            });
            return;
        }

        var series = summary.monthlySeries || [];
        var labels = series.map(function (point) { return point.label; });
        var income = series.map(function (point) { return Number(point.income); });
        var expense = series.map(function (point) { return Number(point.expense); });

        Chart.defaults.font.family = getComputedStyle(document.body).fontFamily;
        Chart.defaults.color = "#64748b";
        Chart.defaults.borderColor = "#edf1f7";

        var currencyTick = {
            callback: function (value) {
                return App.formatMoney(value, true);
            }
        };

        new Chart(document.getElementById("incomeExpenseChart"), {
            type: "bar",
            data: {
                labels: labels,
                datasets: [
                    {
                        label: "Income",
                        data: income,
                        backgroundColor: "rgba(5, 150, 105, .82)",
                        hoverBackgroundColor: "#059669",
                        borderRadius: 6,
                        maxBarThickness: 16
                    },
                    {
                        label: "Expenses",
                        data: expense,
                        backgroundColor: "rgba(225, 29, 72, .72)",
                        hoverBackgroundColor: "#e11d48",
                        borderRadius: 6,
                        maxBarThickness: 16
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
        document.getElementById("incomeExpenseLoading").classList.add("hidden");

        var categories = summary.categoryDistribution || [];
        document.getElementById("categoryChartSub").textContent =
            "Expenses in " + summary.monthLabel + " by category";

        if (categories.length === 0) {
            document.getElementById("categoryChart").classList.add("hidden");
            document.getElementById("categoryChartEmpty").classList.remove("hidden");
        } else {
            new Chart(document.getElementById("categoryChart"), {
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
                    cutout: "66%",
                    plugins: {
                        legend: {
                            position: "bottom",
                            labels: {
                                boxWidth: 8,
                                boxHeight: 8,
                                usePointStyle: true,
                                pointStyle: "circle",
                                padding: 12,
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
        document.getElementById("categoryChartLoading").classList.add("hidden");

        var canvas = document.getElementById("spendingTrendChart");
        var context = canvas.getContext("2d");
        var gradient = context.createLinearGradient(0, 0, 0, 280);
        gradient.addColorStop(0, "rgba(79, 70, 229, .26)");
        gradient.addColorStop(1, "rgba(79, 70, 229, .02)");

        new Chart(canvas, {
            type: "line",
            data: {
                labels: labels,
                datasets: [{
                    label: "Spending",
                    data: expense,
                    borderColor: "#4f46e5",
                    backgroundColor: gradient,
                    fill: true,
                    tension: .38,
                    borderWidth: 2.5,
                    pointRadius: 0,
                    pointHoverRadius: 5,
                    pointHoverBackgroundColor: "#4f46e5",
                    pointHoverBorderColor: "#fff",
                    pointHoverBorderWidth: 2
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                interaction: { mode: "index", intersect: false },
                plugins: {
                    legend: { display: false },
                    tooltip: {
                        callbacks: {
                            label: function (context) {
                                return "Spent " + App.formatMoney(context.parsed.y);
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
        document.getElementById("spendingTrendLoading").classList.add("hidden");
    }
})();
