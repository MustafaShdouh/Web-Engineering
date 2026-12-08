"use strict";

const App = {
    get ctx() {
        return document.body ? (document.body.dataset.ctx || "") : "";
    },

    async getJson(path, params) {
        const qs = new URLSearchParams();
        if (params) {
            for (const [k, v] of Object.entries(params)) {
                if (v !== null && v !== undefined && v !== "") {
                    qs.append(k, String(v));
                }
            }
        }
        const query = qs.toString();
        const url = this.ctx + path + (query ? "?" + query : "");
        const res = await fetch(url, {
            headers: { "Accept": "application/json" }
        });
        let data = null;
        try {
            data = await res.json();
        } catch (_) {
            // non-JSON error body
        }
        if (!res.ok || (data && data.ok === false)) {
            throw new Error((data && data.message) || `Request failed (${res.status})`);
        }
        return data;
    },

    debounce(fn, ms) {
        let timer = null;
        return (...args) => {
            clearTimeout(timer);
            timer = setTimeout(() => fn(...args), ms);
        };
    },
    toast(message, type = "info") {
        let host = document.getElementById("toast-container");
        if (!host) {
            host = document.createElement("div");
            host.id = "toast-container";
            host.style.cssText = "position:fixed;right:20px;bottom:20px;z-index:2000;display:flex;flex-direction:column;gap:8px;max-width:360px;";
            document.body.appendChild(host);
        }
        const el = document.createElement("div");
        el.className = `toast alert alert-${type}`;
        el.textContent = message;
        host.appendChild(el);
        setTimeout(() => el.remove(), 4000);
    },

    formatDate(iso) {
        if (!iso) return "";
        const datePart = String(iso).split("T")[0];
        const [y, m, d] = datePart.split("-").map(Number);
        if (!y || !m || !d) return String(iso);
        const dt = new Date(y, m - 1, d);
        const days = ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"];
        const months = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
        const dd = String(d).padStart(2, "0");
        return `${days[dt.getDay()]} ${dd} ${months[m - 1]} ${y}`;
    },

    formatTime(iso) {
        if (!iso) return "";
        const str = String(iso);
        const timePart = str.includes("T") ? str.split("T")[1] : str;
        return timePart.slice(0, 5);
    },

    confirm(message) {
        return new Promise((resolve) => {
            const trigger = document.activeElement;
            const backdrop = document.createElement("div");
            backdrop.className = "modal-backdrop";

            const modal = document.createElement("div");
            modal.className = "modal";
            modal.setAttribute("role", "dialog");
            modal.setAttribute("aria-modal", "true");

            const p = document.createElement("p");
            p.textContent = message;

            const actions = document.createElement("div");
            actions.className = "row";

            const cancelBtn = document.createElement("button");
            cancelBtn.type = "button";
            cancelBtn.className = "btn btn-ghost";
            cancelBtn.textContent = "Cancel";

            const okBtn = document.createElement("button");
            okBtn.type = "button";
            okBtn.className = "btn btn-primary";
            okBtn.textContent = "Confirm";

            actions.append(cancelBtn, okBtn);
            modal.append(p, actions);
            backdrop.appendChild(modal);
            document.body.appendChild(backdrop);

            let settled = false;
            const close = (result) => {
                if (settled) return;
                settled = true;
                document.removeEventListener("keydown", onKey);
                backdrop.remove();
                if (trigger && typeof trigger.focus === "function") {
                    trigger.focus();
                }
                resolve(result);
            };

            const onKey = (e) => {
                if (e.key === "Escape") {
                    e.preventDefault();
                    close(false);
                }
            };

            document.addEventListener("keydown", onKey);
            backdrop.addEventListener("click", (e) => {
                if (e.target === backdrop) close(false);
            });
            cancelBtn.addEventListener("click", () => close(false));
            okBtn.addEventListener("click", () => close(true));

            okBtn.focus();
        });
    }
};

window.App = App;

document.addEventListener("DOMContentLoaded", () => {
    document.addEventListener("submit", async (e) => {
        const form = e.target;
        if (!(form instanceof HTMLFormElement) || !form.hasAttribute("data-confirm")) {
            return;
        }
        e.preventDefault();
        const msg = form.getAttribute("data-confirm") || "Are you sure?";
        if (await App.confirm(msg)) {
            form.submit();
        }
    });
});
