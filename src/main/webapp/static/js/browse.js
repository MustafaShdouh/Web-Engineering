"use strict";

document.addEventListener("DOMContentLoaded", () => {
    const form = document.getElementById("search-form");
    if (!form || !window.App) {
        return;
    }

    const facultySelect = document.getElementById("f-faculty");
    const deptSelect = document.getElementById("f-department");
    const resultsError = document.getElementById("results-error");
    const resultsCount = document.getElementById("results-count");
    const resultsBody = document.getElementById("results-body");
    const resultsPager = document.getElementById("results-pager");

    const FILTER_KEYS = [
        "name", "type", "facultyId", "departmentId", "location",
        "status", "date", "startTime", "endTime", "minCapacity", "specs"
    ];

    const TYPE_INITIALS = {
        LABORATORY: "LB",
        COMPUTER_WORKSTATION: "CW",
        SCIENTIFIC_EQUIPMENT: "SE",
        MEETING_ROOM: "MR"
    };

    let searchSeq = 0;
    let deptSeq = 0;

    function collectParams(page) {
        const params = {};
        for (const key of FILTER_KEYS) {
            const field = form.elements.namedItem(key);
            if (!field) continue;
            const value = String(field.value || "").trim();
            if (value !== "") {
                params[key] = value;
            }
        }
        if (page && page > 1) {
            params.page = String(page);
        }
        return params;
    }

    function syncUrl(params) {
        const qs = new URLSearchParams(params).toString();
        const url = window.location.pathname + (qs ? "?" + qs : "");
        window.history.replaceState(null, "", url);
    }

    function showError(message) {
        if (!resultsError) return;
        resultsError.textContent = message;
        resultsError.hidden = false;
    }

    function clearError() {
        if (!resultsError) return;
        resultsError.textContent = "";
        resultsError.hidden = true;
    }

    function buildCard(item) {
        const link = document.createElement("a");
        link.className = "card card-link stack";
        link.href = (item.url && String(item.url).startsWith("/"))
            ? item.url
            : `${App.ctx}/resources/view?id=${encodeURIComponent(item.id)}`;

        if (item.imageUrl && String(item.imageUrl).startsWith("/")) {
            const img = document.createElement("img");
            img.src = item.imageUrl;
            img.alt = item.name || "";
            link.appendChild(img);
        } else {
            const placeholder = document.createElement("div");
            placeholder.className = "mono muted";
            placeholder.textContent = TYPE_INITIALS[item.type] || "RS";
            link.appendChild(placeholder);
        }

        const info = document.createElement("div");
        info.className = "stack";

        const title = document.createElement("h2");
        title.textContent = item.name || "";
        info.appendChild(title);

        const typeLine = document.createElement("p");
        typeLine.className = "muted";
        typeLine.textContent = item.typeLabel || item.type || "";
        info.appendChild(typeLine);

        const locLine = document.createElement("p");
        locLine.className = "muted";
        locLine.textContent = [item.department, item.location].filter(Boolean).join(" · ");
        info.appendChild(locLine);

        if (item.capacity !== null && item.capacity !== undefined) {
            const cap = document.createElement("p");
            cap.className = "muted mono";
            cap.textContent = `Capacity: ${item.capacity}`;
            info.appendChild(cap);
        }

        link.appendChild(info);

        const badges = document.createElement("div");
        badges.className = "row";

        const statusBadge = document.createElement("span");
        const statusKey = item.status ? String(item.status).toLowerCase() : "";
        statusBadge.className = `badge badge-${statusKey}`;
        statusBadge.textContent = item.statusLabel || item.status || "";
        badges.appendChild(statusBadge);

        if (item.requiresTraining) {
            const trainingBadge = document.createElement("span");
            trainingBadge.className = "badge badge-pending";
            trainingBadge.textContent = "Training required";
            badges.appendChild(trainingBadge);
        }

        link.appendChild(badges);
        return link;
    }

    function renderResults(data) {
        const items = Array.isArray(data.items) ? data.items : [];
        const total = Number.isFinite(data.total) ? data.total : items.length;
        if (resultsCount) {
            resultsCount.textContent = `${total} resource(s) found`;
        }

        resultsBody.replaceChildren();
        if (items.length === 0) {
            const empty = document.createElement("div");
            empty.className = "empty stack";

            const p = document.createElement("p");
            p.textContent = "No resources match your current filters.";

            const clear = document.createElement("a");
            clear.className = "btn btn-ghost";
            clear.href = `${App.ctx}/resources`;
            clear.textContent = "Clear filters";

            empty.append(p, clear);
            resultsBody.appendChild(empty);
            return;
        }

        const grid = document.createElement("div");
        grid.className = "card-grid";
        grid.id = "results-grid";
        for (const item of items) {
            grid.appendChild(buildCard(item));
        }
        resultsBody.appendChild(grid);
    }

    function pageLink(label, targetPage, params, isActive, isDisabled) {
        if (isDisabled) {
            const span = document.createElement("span");
            span.className = isActive ? "tab active mono" : "muted mono";
            span.textContent = label;
            if (isActive) {
                span.setAttribute("aria-current", "page");
            }
            return span;
        }
        const linkParams = { ...params };
        if (targetPage > 1) {
            linkParams.page = String(targetPage);
        } else {
            delete linkParams.page;
        }
        const qs = new URLSearchParams(linkParams).toString();
        const a = document.createElement("a");
        a.className = "btn btn-sm" + (isActive ? " active" : "");
        a.href = `${App.ctx}/resources${qs ? "?" + qs : ""}`;
        a.dataset.page = String(targetPage);
        a.textContent = label;
        if (isActive) {
            a.setAttribute("aria-current", "page");
        }
        return a;
    }

    function renderPager(data, params) {
        if (!resultsPager) return;
        resultsPager.replaceChildren();

        const items = Array.isArray(data.items) ? data.items : [];
        const totalPages = Number(data.totalPages) || 1;
        const current = Number(data.page) || 1;
        if (items.length === 0 || totalPages <= 1) {
            return;
        }

        const nav = document.createElement("nav");
        nav.className = "pagination";
        nav.setAttribute("aria-label", "Pagination");

        nav.appendChild(pageLink("Previous", current - 1, params, false, current <= 1));

        const start = Math.max(1, current - 2);
        const end = Math.min(totalPages, current + 2);
        if (start > 1) {
            nav.appendChild(pageLink("1", 1, params, false, false));
            if (start > 2) {
                const dots = document.createElement("span");
                dots.className = "muted mono";
                dots.textContent = "...";
                nav.appendChild(dots);
            }
        }
        for (let p = start; p <= end; p++) {
            nav.appendChild(pageLink(String(p), p, params, p === current, p === current));
        }
        if (end < totalPages) {
            if (end < totalPages - 1) {
                const dots = document.createElement("span");
                dots.className = "muted mono";
                dots.textContent = "...";
                nav.appendChild(dots);
            }
            nav.appendChild(pageLink(String(totalPages), totalPages, params, false, false));
        }

        nav.appendChild(pageLink("Next", current + 1, params, false, current >= totalPages));
        resultsPager.appendChild(nav);
    }

    async function fetchResources(page) {
        const params = collectParams(page);

        const timeCount = (params.date ? 1 : 0) + (params.startTime ? 1 : 0) + (params.endTime ? 1 : 0);
        if (timeCount > 0 && timeCount < 3) {
            clearError();
            return;
        }

        const mySeq = ++searchSeq;
        clearError();
        syncUrl(params);

        try {
            const data = await App.getJson("/api/resources", params);
            if (mySeq !== searchSeq) return;
            renderResults(data);
            renderPager(data, params);
        } catch (err) {
            if (mySeq !== searchSeq) return;
            showError(err && err.message ? err.message : "Could not load resources.");
        }
    }

    async function refreshDepartments(facultyId) {
        if (!deptSelect) return;
        const mySeq = ++deptSeq;
        deptSelect.value = "";
        try {
            const departments = await App.getJson(
                "/api/departments",
                facultyId ? { facultyId } : {}
            );
            if (mySeq !== deptSeq) return;
            const list = Array.isArray(departments) ? departments : [];
            deptSelect.replaceChildren();

            const allOpt = document.createElement("option");
            allOpt.value = "";
            allOpt.textContent = "All departments";
            deptSelect.appendChild(allOpt);

            for (const dept of list) {
                const opt = document.createElement("option");
                opt.value = String(dept.id);
                opt.textContent = dept.name || "";
                deptSelect.appendChild(opt);
            }
        } catch (err) {
            if (mySeq !== deptSeq) return;
            showError(err && err.message ? err.message : "Could not load departments.");
        }
    }

    const debouncedSearch = App.debounce(() => fetchResources(1), 300);

    for (const key of ["name", "location", "minCapacity", "specs"]) {
        const el = form.elements.namedItem(key);
        if (el) {
            el.addEventListener("input", debouncedSearch);
        }
    }

    for (const key of ["type", "departmentId", "status", "date", "startTime", "endTime"]) {
        const el = form.elements.namedItem(key);
        if (el) {
            el.addEventListener("change", debouncedSearch);
        }
    }

    if (facultySelect) {
        facultySelect.addEventListener("change", async () => {
            await refreshDepartments(facultySelect.value);
            debouncedSearch();
        });
    }

    if (resultsPager) {
        resultsPager.addEventListener("click", (e) => {
            const link = e.target.closest("a[data-page]");
            if (!link) return;
            e.preventDefault();
            const target = parseInt(link.dataset.page, 10);
            if (Number.isFinite(target) && target >= 1) {
                fetchResources(target);
                const region = document.getElementById("results-region");
                if (region) {
                    region.scrollIntoView({ behavior: "smooth", block: "start" });
                }
            }
        });
    }
});