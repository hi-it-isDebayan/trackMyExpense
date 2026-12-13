/* Tiny wrapper around fetch: JSON in, JSON out, consistent error objects. */
(function () {
    "use strict";

    var BASE = "/api";

    async function request(path, options) {
        options = options || {};
        var config = {
            method: options.method || "GET",
            headers: { "Accept": "application/json" }
        };

        if (options.body !== undefined) {
            config.headers["Content-Type"] = "application/json";
            config.body = JSON.stringify(options.body);
        }

        var response;
        try {
            response = await fetch(BASE + path, config);
        } catch (networkError) {
            var offline = new Error("Cannot reach the server. Is the Spring Boot application running?");
            offline.cause = networkError;
            throw offline;
        }

        if (response.status === 204) {
            return null;
        }

        var text = await response.text();
        var data = null;
        if (text) {
            try {
                data = JSON.parse(text);
            } catch (ignored) {
                data = null;
            }
        }

        if (!response.ok) {
            var error = new Error((data && data.message) || "Request failed (" + response.status + ")");
            error.status = response.status;
            error.fieldErrors = (data && data.fieldErrors) || null;
            throw error;
        }

        return data;
    }

    window.Api = {
        get: function (path) {
            return request(path);
        },
        post: function (path, body) {
            return request(path, { method: "POST", body: body });
        },
        put: function (path, body) {
            return request(path, { method: "PUT", body: body });
        },
        remove: function (path) {
            return request(path, { method: "DELETE" });
        }
    };
})();
