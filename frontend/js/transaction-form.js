/* Add / edit transaction form. The same page powers both modes. */
(function () {
    "use strict";

    var state = {
        editingId: null,
        categories: null
    };

    var els = {};

    document.addEventListener("DOMContentLoaded", init);

    async function init() {
        els.form = document.getElementById("transactionForm");
        els.typeRadios = document.querySelectorAll('input[name="type"]');
        els.title = document.getElementById("title");
        els.amount = document.getElementById("amount");
        els.date = document.getElementById("date");
        els.category = document.getElementById("category");
        els.description = document.getElementById("description");
        els.submit = document.getElementById("submitBtn");
        els.submitLabel = document.getElementById("submitLabel");
        els.error = document.getElementById("formError");
        els.errorText = document.getElementById("formErrorText");

        els.date.max = App.todayISO();
        els.date.value = App.todayISO();

        els.typeRadios.forEach(function (radio) {
            radio.addEventListener("change", function () {
                fillCategories(radio.value, null);
                clearError("type");
                clearError("category");
            });
        });

        els.form.addEventListener("submit", onSubmit);

        try {
            state.categories = await Api.get("/categories");
        } catch (error) {
            els.errorText.textContent = "Categories could not be loaded: " + error.message;
            els.error.classList.remove("hidden");
            return;
        }

        fillCategories(currentType(), null);

        var params = new URLSearchParams(window.location.search);
        var id = params.get("id");
        if (id) {
            await loadForEdit(id);
        }
    }

    function currentType() {
        var checked = document.querySelector('input[name="type"]:checked');
        return checked ? checked.value : "EXPENSE";
    }

    function fillCategories(type, selectedValue) {
        if (!state.categories) {
            return;
        }
        var list = type === "INCOME" ? state.categories.income : state.categories.expense;
        var options = ['<option value="">Select a category</option>'];
        list.forEach(function (item) {
            options.push('<option value="' + App.escapeHtml(item.value) + '"' +
                (selectedValue === item.value ? " selected" : "") + ">" +
                App.escapeHtml(item.label) + "</option>");
        });
        els.category.innerHTML = options.join("");
        document.getElementById("categoryHint").textContent = type === "INCOME"
            ? "Income categories: salary, freelancing, business, investments and more."
            : "Expense categories: food, transportation, shopping, bills and more.";
    }

    async function loadForEdit(id) {
        try {
            var transaction = await Api.get("/transactions/" + encodeURIComponent(id));
            state.editingId = transaction.id;

            document.getElementById("pageTitle").textContent = "Edit transaction";
            document.getElementById("pageSubtitle").textContent = "Update transaction #" + transaction.id;
            document.getElementById("formCardTitle").textContent = "Edit transaction";
            document.getElementById("formCardSub").textContent =
                "Changes are saved to the database and all totals are recalculated.";
            document.getElementById("submitLabel").textContent = "Save changes";
            document.getElementById("formModeHint").textContent =
                "Editing an existing transaction from " + App.formatDate(transaction.date) + ".";

            var radio = document.querySelector('input[name="type"][value="' + transaction.type + '"]');
            if (radio) {
                radio.checked = true;
            }
            fillCategories(transaction.type, transaction.category);

            els.title.value = transaction.title;
            els.amount.value = Number(transaction.amount).toFixed(2);
            els.date.value = transaction.date;
            els.description.value = transaction.description || "";
        } catch (error) {
            els.errorText.textContent = error.message;
            els.error.classList.remove("hidden");
            els.submit.disabled = true;
        }
    }

    function buildPayload() {
        return {
            title: els.title.value.trim(),
            amount: els.amount.value.trim(),
            type: currentType(),
            category: els.category.value,
            date: els.date.value,
            description: els.description.value.trim()
        };
    }

    function validate(payload) {
        clearAllErrors();
        var valid = true;

        if (!payload.title) {
            setError("title", "Title is required.");
            valid = false;
        }
        var amount = Number(payload.amount);
        if (!payload.amount) {
            setError("amount", "Amount is required.");
            valid = false;
        } else if (isNaN(amount) || amount <= 0) {
            setError("amount", "Amount must be greater than zero.");
            valid = false;
        } else if (!/^\d+(\.\d{1,2})?$/.test(payload.amount)) {
            setError("amount", "Use a number with at most 2 decimal places.");
            valid = false;
        }
        if (!payload.date) {
            setError("date", "Date is required.");
            valid = false;
        } else if (payload.date > App.todayISO()) {
            setError("date", "Date cannot be in the future.");
            valid = false;
        }
        if (!payload.category) {
            setError("category", "Choose a category.");
            valid = false;
        }
        return valid;
    }

    function setError(field, message) {
        var holder = document.querySelector('[data-error-for="' + field + '"]');
        if (holder) {
            holder.textContent = message;
        }
        var input = document.getElementById(field);
        if (input) {
            input.classList.add("invalid");
        }
    }

    function clearError(field) {
        var holder = document.querySelector('[data-error-for="' + field + '"]');
        if (holder) {
            holder.textContent = "";
        }
        var input = document.getElementById(field);
        if (input) {
            input.classList.remove("invalid");
        }
    }

    function clearAllErrors() {
        document.querySelectorAll("[data-error-for]").forEach(function (element) {
            element.textContent = "";
        });
        document.querySelectorAll(".input.invalid").forEach(function (element) {
            element.classList.remove("invalid");
        });
        els.error.classList.add("hidden");
    }

    async function onSubmit(event) {
        event.preventDefault();
        var payload = buildPayload();

        if (!validate(payload)) {
            return;
        }

        els.submit.disabled = true;
        var originalLabel = els.submitLabel.textContent;
        els.submitLabel.textContent = state.editingId ? "Saving changes…" : "Saving…";

        try {
            if (state.editingId) {
                await Api.put("/transactions/" + state.editingId, payload);
                App.setFlash("Transaction updated successfully.", "success");
            } else {
                await Api.post("/transactions", payload);
                App.setFlash("Transaction added successfully.", "success");
            }
            window.location.href = "/transactions";
        } catch (error) {
            els.submit.disabled = false;
            els.submitLabel.textContent = originalLabel;

            if (error.fieldErrors) {
                Object.keys(error.fieldErrors).forEach(function (field) {
                    setError(field, error.fieldErrors[field]);
                });
            }
            els.errorText.textContent = error.message;
            els.error.classList.remove("hidden");
            App.toast(error.message, "error");
        }
    }
})();
