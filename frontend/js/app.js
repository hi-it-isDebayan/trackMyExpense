/* Shared helpers used by every page: money/date formatting, toasts,
   the mobile drawer and the "active" sidebar link. */
(function () {
    "use strict";

    var CURRENCY = "INR";
    var LOCALE = "en-IN";

    var money = new Intl.NumberFormat(LOCALE, {
        style: "currency",
        currency: CURRENCY,
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    });

    var moneyCompact = new Intl.NumberFormat(LOCALE, {
        style: "currency",
        currency: CURRENCY,
        notation: "compact",
        maximumFractionDigits: 1
    });

    var App = {
        currency: CURRENCY,

        formatMoney: function (value, compact) {
            if (value === null || value === undefined || isNaN(Number(value))) {
                return "—";
            }
            return (compact ? moneyCompact : money).format(Number(value));
        },

        formatDate: function (isoDate, withWeekday) {
            if (!isoDate) {
                return "—";
            }
            var date = new Date(isoDate + "T00:00:00");
            if (isNaN(date.getTime())) {
                return isoDate;
            }
            return date.toLocaleDateString(LOCALE, withWeekday
                ? { weekday: "long", day: "numeric", month: "short", year: "numeric" }
                : { day: "2-digit", month: "short", year: "numeric" });
        },

        todayISO: function () {
            var now = new Date();
            var local = new Date(now.getTime() - now.getTimezoneOffset() * 60000);
            return local.toISOString().slice(0, 10);
        },

        escapeHtml: function (value) {
            return String(value === null || value === undefined ? "" : value)
                .replace(/&/g, "&amp;")
                .replace(/</g, "&lt;")
                .replace(/>/g, "&gt;")
                .replace(/"/g, "&quot;")
                .replace(/'/g, "&#39;");
        },

        debounce: function (fn, wait) {
            var timer;
            return function () {
                var args = arguments;
                var context = this;
                clearTimeout(timer);
                timer = setTimeout(function () {
                    fn.apply(context, args);
                }, wait);
            };
        },

        toast: function (message, type) {
            var stack = document.getElementById("toastStack");
            if (!stack) {
                return;
            }
            type = type || "success";
            var icons = {
                success: '<svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><path d="M20 6 9 17l-5-5"/></svg>',
                error: '<svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round"><path d="M18 6 6 18M6 6l12 12"/></svg>',
                info: '<svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round"><path d="M12 8h.01M12 12v5"/></svg>'
            };
            var toast = document.createElement("div");
            toast.className = "toast " + type;
            toast.setAttribute("role", type === "error" ? "alert" : "status");
            toast.innerHTML =
                '<span class="toast-icon">' + (icons[type] || icons.info) + "</span>" +
                "<span>" + App.escapeHtml(message) + "</span>" +
                '<button type="button" aria-label="Dismiss notification">&times;</button>';
            stack.appendChild(toast);

            var remove = function () {
                if (!toast.parentNode) {
                    return;
                }
                toast.classList.add("leaving");
                setTimeout(function () {
                    if (toast.parentNode) {
                        toast.parentNode.removeChild(toast);
                    }
                }, 220);
            };
            toast.querySelector("button").addEventListener("click", remove);
            setTimeout(remove, type === "error" ? 6000 : 4200);
        },

        showFlash: function () {
            try {
                var raw = sessionStorage.getItem("flash");
                if (!raw) {
                    return;
                }
                sessionStorage.removeItem("flash");
                var flash = JSON.parse(raw);
                App.toast(flash.message, flash.type || "success");
            } catch (ignored) {
                /* private mode / corrupted value */
            }
        },

        setFlash: function (message, type) {
            try {
                sessionStorage.setItem("flash", JSON.stringify({ message: message, type: type || "success" }));
            } catch (ignored) {
                App.toast(message, type);
            }
        }
    };

    function initSidebar() {
        var menuBtn = document.getElementById("menuBtn");
        var sidebar = document.getElementById("sidebar");
        var backdrop = document.getElementById("sidebarBackdrop");
        if (!menuBtn || !sidebar) {
            return;
        }

        function close() {
            sidebar.classList.remove("open");
            document.body.classList.remove("drawer-open");
            menuBtn.setAttribute("aria-expanded", "false");
        }

        menuBtn.setAttribute("aria-controls", "sidebar");
        menuBtn.setAttribute("aria-expanded", "false");

        menuBtn.addEventListener("click", function () {
            var isOpen = sidebar.classList.toggle("open");
            document.body.classList.toggle("drawer-open", isOpen);
            menuBtn.setAttribute("aria-expanded", String(isOpen));
        });

        if (backdrop) {
            backdrop.addEventListener("click", close);
        }

        document.addEventListener("keydown", function (event) {
            if (event.key === "Escape") {
                close();
            }
        });

        sidebar.querySelectorAll(".nav-link").forEach(function (link) {
            link.addEventListener("click", close);
        });
    }

    function setActiveNav() {
        var path = window.location.pathname.replace(/\/+$/, "") || "/";
        var page = "dashboard";

        if (path === "/transactions" || path.indexOf("/transactions") === 0) {
            page = path === "/transactions/new" ? "add" : "transactions";
        } else if (path === "/analytics" || path === "/analytics.html") {
            page = "analytics";
        } else if (path === "/about" || path === "/about.html") {
            page = "about";
        } else if (path === "/add-transaction.html" || path === "/add-transaction") {
            page = window.location.search.indexOf("id=") >= 0 ? "transactions" : "add";
        }

        document.querySelectorAll(".nav-link[data-page]").forEach(function (link) {
            if (link.getAttribute("data-page") === page) {
                link.classList.add("active");
                link.setAttribute("aria-current", "page");
            }
        });
    }

    function showToday() {
        var label = document.getElementById("todayLabel");
        if (label) {
            label.textContent = new Date().toLocaleDateString(LOCALE, {
                weekday: "short",
                day: "numeric",
                month: "short",
                year: "numeric"
            });
        }
    }

    document.addEventListener("DOMContentLoaded", function () {
        initSidebar();
        setActiveNav();
        showToday();
        App.showFlash();
    });

    window.App = App;
})();
