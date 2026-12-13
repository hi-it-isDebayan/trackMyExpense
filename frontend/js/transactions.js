/* Transactions: server-side search/filtering, delete confirmation modal. */
(function () {
    "use strict";

    var CATEGORY_COLORS = {
        SALARY: "#059669", FREELANCING: "#10b981", BUSINESS: "#14b8a6",
        INVESTMENTS: "#0ea5e9", OTHER_INCOME: "#22c55e",
        FOOD: "#6366f1", TRANSPORTATION: "#0ea5e9", SHOPPING: "#ec4899",
        EDUCATION: "#8b5cf6", HEALTHCARE: "#10b981", ENTERTAINMENT: "#f59e0b",
        BILLS: "#f97316", OTHER_EXPENSES: "#64748b"
    };

    var els = {};
    var pendingDelete = null;

    document.addEventListener("DOMContentLoaded", init);

    async function init() {
        els.form = document.getElementById("filtersForm");
        els.search = document.getElementById("searchInput");
        els.type = document.getElementById("typeFilter");
        els.category = document.getElementById("categoryFilter");
        els.from = document.getElementById("fromFilter");
        els.to = document.getElementById("toFilter");
        els.body = document.getElementById("transactionsBody");
        els.empty = document.getElementById("transactionsEmpty");
        els.error = document.getElementById("listError");
        els.errorText = document.getElementById("listErrorText");

        els.form.addEventListener("submit", function (event) {
            event.preventDefault();
            loadTransactions();
        });
        els.search.addEventListener("input", App.debounce(loadTransactions, 350));
        els.type.addEventListener("change", loadTransactions);
        els.category.addEventListener("change", loadTransactions);
        els.from.addEventListener("change", loadTransactions);
        els.to.addEventListener("change", loadTransactions);

        document.getElementById("resetFilters").addEventListener("click", function () {
            els.form.reset();
            loadTransactions();
        });

        els.body.addEventListener("click", handleRowClick);
        initDeleteModal();

        await loadCategories();
        loadTransactions();
    }

    async function loadCategories() {
        try {
            var categories = await Api.get("/categories");
            var groups = [
                { label: "Income", items: categories.income },
                { label: "Expenses", items: categories.expense }
            ];
            groups.forEach(function (group) {
                var optgroup = document.createElement("optgroup");
                optgroup.label = group.label;
                group.items.forEach(function (item) {
                    var option = document.createElement("option");
                    option.value = item.value;
                    option.textContent = item.label;
                    optgroup.appendChild(option);
                });
                els.category.appendChild(optgroup);
            });
        } catch (error) {
            App.toast("Categories could not be loaded: " + error.message, "error");
        }
    }

    function buildQuery() {
        var params = new URLSearchParams();
        if (els.search.value.trim()) {
            params.set("q", els.search.value.trim());
        }
        if (els.type.value) {
            params.set("type", els.type.value);
        }
        if (els.category.value) {
            params.set("category", els.category.value);
        }
        if (els.from.value) {
            params.set("from", els.from.value);
        }
        if (els.to.value) {
            params.set("to", els.to.value);
        }
        var query = params.toString();
        return query ? "?" + query : "";
    }

    function showSkeleton() {
        els.body.innerHTML = Array.from({ length: 4 }).map(function () {
            return '<tr><td colspan="6"><div class="skeleton" style="height:40px;"></div></td></tr>';
        }).join("");
        els.empty.classList.add("hidden");
    }

    async function loadTransactions() {
        els.error.classList.add("hidden");
        showSkeleton();

        if (els.from.value && els.to.value && els.from.value > els.to.value) {
            renderError("The start date must be before the end date.");
            return;
        }

        try {
            var transactions = await Api.get("/transactions" + buildQuery());
            renderTable(transactions);
            renderSummary(transactions);
        } catch (error) {
            renderError(error.message);
        }
    }

    function renderError(message) {
        els.body.innerHTML = "";
        els.empty.classList.add("hidden");
        els.errorText.textContent = message;
        els.error.classList.remove("hidden");
    }

    function renderSummary(transactions) {
        var income = 0;
        var expense = 0;
        transactions.forEach(function (tx) {
            if (tx.type === "INCOME") {
                income += Number(tx.amount);
            } else {
                expense += Number(tx.amount);
            }
        });
        document.getElementById("shownCount").textContent = transactions.length;
        document.getElementById("shownIncome").textContent = App.formatMoney(income);
        document.getElementById("shownExpense").textContent = App.formatMoney(expense);
        var net = income - expense;
        var netEl = document.getElementById("shownNet");
        netEl.textContent = App.formatMoney(net);
        netEl.style.color = net >= 0 ? "var(--income)" : "var(--expense)";
    }

    function hasActiveFilters() {
        return Boolean(els.search.value.trim() || els.type.value || els.category.value ||
            els.from.value || els.to.value);
    }

    function renderTable(transactions) {
        if (transactions.length === 0) {
            els.body.innerHTML = "";
            var filtered = hasActiveFilters();
            document.getElementById("emptyTitle").textContent = filtered
                ? "No transactions match your filters"
                : "No transactions yet";
            document.getElementById("emptyText").textContent = filtered
                ? "Try clearing the filters, or add a new transaction to get started."
                : "Add your first income or expense — it will appear here instantly.";
            els.empty.classList.remove("hidden");
            return;
        }
        els.empty.classList.add("hidden");

        els.body.innerHTML = transactions.map(function (tx) {
            var isIncome = tx.type === "INCOME";
            var color = CATEGORY_COLORS[tx.category] || "#64748b";
            return "<tr>" +
                '<td><div class="tx-title">' + App.escapeHtml(tx.title) + "</div>" +
                (tx.description ? '<div class="tx-desc">' + App.escapeHtml(tx.description) + "</div>" : "") +
                "</td>" +
                '<td><span class="category-chip"><span class="category-dot" style="background:' + color + '"></span>' +
                App.escapeHtml(tx.categoryLabel) + "</span></td>" +
                '<td class="date-cell">' + App.escapeHtml(App.formatDate(tx.date)) + "</td>" +
                '<td><span class="badge ' + (isIncome ? "badge-income" : "badge-expense") + '">' +
                '<span class="dot"></span>' + (isIncome ? "Income" : "Expense") + "</span></td>" +
                '<td style="text-align:right;"><span class="amount ' + (isIncome ? "income" : "expense") + '">' +
                (isIncome ? "+" : "−") + App.formatMoney(tx.amount) + "</span></td>" +
                '<td><div class="row-actions">' +
                '<a class="icon-btn" href="/add-transaction.html?id=' + tx.id + '" title="Edit ' +
                App.escapeHtml(tx.title) + '" aria-label="Edit ' + App.escapeHtml(tx.title) + '">' +
                '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z"/></svg></a>' +
                '<button class="icon-btn danger" type="button" data-delete-id="' + tx.id + '" data-delete-title="' +
                App.escapeHtml(tx.title) + '" title="Delete ' + App.escapeHtml(tx.title) +
                '" aria-label="Delete ' + App.escapeHtml(tx.title) + '">' +
                '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M3 6h18M8 6V4h8v2M6 6l1 14h10l1-14"/><path d="M10 11v5M14 11v5"/></svg></button>' +
                "</div></td>" +
                "</tr>";
        }).join("");
    }

    function handleRowClick(event) {
        var button = event.target.closest("[data-delete-id]");
        if (!button) {
            return;
        }
        pendingDelete = {
            id: button.getAttribute("data-delete-id"),
            title: button.getAttribute("data-delete-title")
        };
        document.getElementById("deleteName").textContent = pendingDelete.title;
        document.getElementById("deleteModal").classList.remove("hidden");
        document.getElementById("confirmDelete").focus();
    }

    function initDeleteModal() {
        var modal = document.getElementById("deleteModal");
        var confirmButton = document.getElementById("confirmDelete");

        function close() {
            modal.classList.add("hidden");
            pendingDelete = null;
            confirmButton.disabled = false;
            confirmButton.textContent = "Delete transaction";
        }

        document.getElementById("cancelDelete").addEventListener("click", close);
        modal.addEventListener("click", function (event) {
            if (event.target === modal) {
                close();
            }
        });
        document.addEventListener("keydown", function (event) {
            if (event.key === "Escape" && !modal.classList.contains("hidden")) {
                close();
            }
        });

        confirmButton.addEventListener("click", async function () {
            if (!pendingDelete) {
                return;
            }
            confirmButton.disabled = true;
            confirmButton.textContent = "Deleting…";
            try {
                await Api.remove("/transactions/" + pendingDelete.id);
                close();
                App.toast("Transaction deleted.", "success");
                loadTransactions();
            } catch (error) {
                confirmButton.disabled = false;
                confirmButton.textContent = "Delete transaction";
                App.toast(error.message, "error");
            }
        });
    }
})();
