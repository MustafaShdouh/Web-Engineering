"use strict";

(function () {
    const ROW_MINUTES = 15;
    const ROW_HEIGHT = 22;

    function pad2(n) {
        return String(n).padStart(2, "0");
    }

    function formatIsoDate(date) {
        return `${date.getFullYear()}-${pad2(date.getMonth() + 1)}-${pad2(date.getDate())}`;
    }

    function parseIsoDate(iso) {
        const [y, m, d] = String(iso).split("-").map(Number);
        return new Date(y, (m || 1) - 1, d || 1);
    }

    function addDays(iso, delta) {
        const dt = parseIsoDate(iso);
        dt.setDate(dt.getDate() + delta);
        return formatIsoDate(dt);
    }

    function formatNowIso() {
        const now = new Date();
        return `${formatIsoDate(now)}T${pad2(now.getHours())}:${pad2(now.getMinutes())}`;
    }

    function timeToMinutes(hhmm) {
        const [h, m] = String(hhmm).slice(0, 5).split(":").map(Number);
        return h * 60 + m;
    }

    function minutesToTime(total) {
        return `${pad2(Math.floor(total / 60))}:${pad2(total % 60)}`;
    }

    function mountCalendar(root) {
        if (root.dataset.mounted === "true" || !window.App) {
            return;
        }
        const resourceId = root.dataset.resourceId;
        if (!resourceId) {
            return;
        }
        root.dataset.mounted = "true";

        const rawDays = parseInt(root.dataset.days || "7", 10);
        const days = Math.min(14, Math.max(1, Number.isFinite(rawDays) ? rawDays : 7));
        const selectMode = root.dataset.select === "true";
        const todayIso = formatIsoDate(new Date());
        const requestedFrom = root.dataset.from;

        const state = {
            from: (requestedFrom && requestedFrom >= todayIso) ? requestedFrom : todayIso,
            days,
            maxDate: null,
            open: "08:00",
            close: "20:00",
            slots: [],
            loadSeq: 0,
            kbSelecting: false,
            selection: null
        };

        // Shell elements
        const toolbar = document.createElement("div");
        toolbar.className = "cal-toolbar row";

        const navGroup = document.createElement("div");
        navGroup.className = "row";

        const prevBtn = document.createElement("button");
        prevBtn.type = "button";
        prevBtn.className = "btn btn-sm";
        prevBtn.textContent = "Prev week";

        const rangeLabel = document.createElement("span");
        rangeLabel.className = "cal-range mono muted";

        const nextBtn = document.createElement("button");
        nextBtn.type = "button";
        nextBtn.className = "btn btn-sm";
        nextBtn.textContent = "Next week";

        navGroup.append(prevBtn, rangeLabel, nextBtn);

        const legend = document.createElement("div");
        legend.className = "cal-legend row";
        for (const [kind, text] of [
            ["mine", "Mine"],
            ["booked", "Booked"],
            ["pending", "Requested"],
            ["maintenance", "Maintenance"]
        ]) {
            const item = document.createElement("span");
            item.className = `cal-legend-item cal-kind-${kind}`;
            const swatch = document.createElement("span");
            swatch.className = "cal-swatch";
            const label = document.createElement("span");
            label.textContent = text;
            item.append(swatch, label);
            legend.appendChild(item);
        }

        toolbar.append(navGroup, legend);

        const statusBar = document.createElement("p");
        statusBar.className = "cal-status help";
        statusBar.setAttribute("aria-live", "polite");

        const scrollWrap = document.createElement("div");
        scrollWrap.className = "cal-scroll";

        root.replaceChildren(toolbar, statusBar, scrollWrap);

        let dayCols = [];
        let activeDrag = null;
        let focusPos = { dayIdx: 0, rowIdx: 0 };

        function defaultStatusText() {
            return selectMode
                ? "Drag across free cells, or use Arrow keys + Enter twice to pick a slot."
                : "";
        }

        function setStatus(text, isError) {
            statusBar.textContent = text || "";
            statusBar.classList.toggle("cal-status-error", Boolean(isError));
        }

        function updateNavButtons(loading) {
            prevBtn.disabled = loading || state.from <= todayIso;
            const nextFrom = addDays(state.from, state.days);
            nextBtn.disabled = loading || !state.maxDate || nextFrom > state.maxDate;
            const lastDay = addDays(state.from, state.days - 1);
            rangeLabel.textContent = `${App.formatDate(state.from)} — ${App.formatDate(lastDay)}`;
        }

        function clearSelectionVisuals() {
            for (const col of dayCols) {
                for (const cell of col.cells) {
                    cell.classList.remove("is-selected");
                }
            }
        }

        function applySelectionVisuals(dayIdx, startRow, endRow) {
            clearSelectionVisuals();
            const minR = Math.min(startRow, endRow);
            const maxR = Math.max(startRow, endRow);
            const col = dayCols[dayIdx];
            if (!col) return;
            for (let r = minR; r <= maxR; r++) {
                if (col.cells[r]) {
                    col.cells[r].classList.add("is-selected");
                }
            }
        }

        function clampRowIndex(col, anchorRow, targetRow) {
            if (!col) return anchorRow;
            const step = targetRow >= anchorRow ? 1 : -1;
            let best = anchorRow;
            for (let r = anchorRow + step; step > 0 ? r <= targetRow : r >= targetRow; r += step) {
                const cell = col.cells[r];
                if (!cell || cell.dataset.selectable !== "true") {
                    break;
                }
                best = r;
            }
            return best;
        }

        function commitSelection(dayIdx, startRow, endRow) {
            const col = dayCols[dayIdx];
            if (!col) return;
            const minR = Math.min(startRow, endRow);
            const maxR = Math.max(startRow, endRow);
            const firstCell = col.cells[minR];
            const lastCell = col.cells[maxR];
            if (!firstCell || !lastCell) return;

            const detail = {
                date: col.date,
                start: firstCell.dataset.start,
                end: lastCell.dataset.end
            };
            state.selection = { dayIdx, startRow: minR, endRow: maxR };
            applySelectionVisuals(dayIdx, minR, maxR);
            setStatus(`Selected: ${App.formatDate(detail.date)}, ${detail.start}–${detail.end}`, false);

            root.dispatchEvent(new CustomEvent("slot:selected", {
                detail,
                bubbles: true
            }));
        }

        function setRovingFocus(dayIdx, rowIdx) {
            const prevCol = dayCols[focusPos.dayIdx];
            if (prevCol && prevCol.cells[focusPos.rowIdx]) {
                prevCol.cells[focusPos.rowIdx].setAttribute("tabindex", "-1");
            }
            focusPos = { dayIdx, rowIdx };
            const nextCol = dayCols[dayIdx];
            if (nextCol && nextCol.cells[rowIdx]) {
                nextCol.cells[rowIdx].setAttribute("tabindex", "0");
            }
        }

        function renderGrid() {
            dayCols = [];
            state.kbSelecting = false;
            state.selection = null;
            activeDrag = null;

            const openMin = timeToMinutes(state.open);
            const closeMin = timeToMinutes(state.close);
            const rowCount = Math.max(0, Math.floor((closeMin - openMin) / ROW_MINUTES));
            const nowIso = formatNowIso();

            const grid = document.createElement("div");
            grid.className = "cal-grid";
            grid.setAttribute("role", "grid");
            grid.style.setProperty("--cal-days", String(state.days));
            grid.style.setProperty("--cal-rows", String(rowCount));
            grid.style.setProperty("--cal-row-h", `${ROW_HEIGHT}px`);
            grid.addEventListener("dragstart", (e) => e.preventDefault());

            // Header row
            const corner = document.createElement("div");
            corner.className = "cal-corner mono muted";
            corner.textContent = "Time";
            grid.appendChild(corner);

            const dates = [];
            for (let d = 0; d < state.days; d++) {
                const dateStr = addDays(state.from, d);
                dates.push(dateStr);
                const head = document.createElement("div");
                head.className = "cal-day-head mono";
                if (dateStr === todayIso) {
                    head.classList.add("is-today");
                }
                if (state.maxDate && dateStr > state.maxDate) {
                    head.classList.add("is-beyond");
                }
                head.textContent = App.formatDate(dateStr);
                grid.appendChild(head);
            }

            // Time axis column
            const timeCol = document.createElement("div");
            timeCol.className = "cal-time-col";
            for (let r = 0; r < rowCount; r++) {
                const mins = openMin + r * ROW_MINUTES;
                const tick = document.createElement("div");
                tick.className = "cal-time mono muted";
                if (mins % 60 === 0) {
                    tick.classList.add("is-hour");
                    tick.textContent = minutesToTime(mins);
                } else if (r === 0) {
                    tick.textContent = minutesToTime(mins);
                }
                timeCol.appendChild(tick);
            }
            grid.appendChild(timeCol);

            // Day columns
            let firstFocusable = null;
            for (let d = 0; d < state.days; d++) {
                const dateStr = dates[d];
                const dayOpenIso = `${dateStr}T${minutesToTime(openMin)}`;
                const dayCloseIso = `${dateStr}T${minutesToTime(openMin + rowCount * ROW_MINUTES)}`;

                const colEl = document.createElement("div");
                colEl.className = "cal-day-col";
                colEl.dataset.date = dateStr;

                const busy = new Array(rowCount).fill(false);
                const daySlots = state.slots.filter((s) => s.start < dayCloseIso && s.end > dayOpenIso);
                for (const s of daySlots) {
                    for (let r = 0; r < rowCount; r++) {
                        const startStr = minutesToTime(openMin + r * ROW_MINUTES);
                        const endStr = minutesToTime(openMin + (r + 1) * ROW_MINUTES);
                        if (s.start < `${dateStr}T${endStr}` && s.end > `${dateStr}T${startStr}`) {
                            busy[r] = true;
                        }
                    }
                }

                const cells = [];
                for (let r = 0; r < rowCount; r++) {
                    const startMin = openMin + r * ROW_MINUTES;
                    const endMin = startMin + ROW_MINUTES;
                    const startStr = minutesToTime(startMin);
                    const endStr = minutesToTime(endMin);
                    const cellStartIso = `${dateStr}T${startStr}`;

                    const isPast = cellStartIso <= nowIso;
                    const isBeyond = Boolean(state.maxDate && dateStr > state.maxDate);
                    const isBusy = busy[r];
                    const selectable = selectMode && !isPast && !isBeyond && !isBusy;

                    const cell = document.createElement("div");
                    cell.className = "cal-cell";
                    if (startMin % 60 === 0) {
                        cell.classList.add("is-hour-start");
                    }
                    if (isPast) cell.classList.add("is-past");
                    if (isBeyond) cell.classList.add("is-beyond");
                    if (isBusy) cell.classList.add("is-busy");
                    if (selectable) cell.classList.add("is-selectable");

                    cell.dataset.date = dateStr;
                    cell.dataset.start = startStr;
                    cell.dataset.end = endStr;
                    cell.dataset.dayIdx = String(d);
                    cell.dataset.rowIdx = String(r);
                    cell.dataset.selectable = String(selectable);
                    cell.setAttribute("role", "gridcell");
                    cell.setAttribute("tabindex", "-1");
                    cell.setAttribute("aria-disabled", String(!selectable));
                    cell.setAttribute(
                        "aria-label",
                        `${App.formatDate(dateStr)} ${startStr} to ${endStr}`
                            + (isBusy ? " busy" : isPast ? " past" : isBeyond ? " unavailable" : " free")
                    );

                    if (selectMode && !firstFocusable && selectable) {
                        firstFocusable = { dayIdx: d, rowIdx: r };
                    }

                    cells.push(cell);
                    colEl.appendChild(cell);
                }

                // Slot overlay blocks clipped to this day
                const slotLayer = document.createElement("div");
                slotLayer.className = "cal-slot-layer";
                for (const s of daySlots) {
                    const segStartIso = s.start > dayOpenIso ? s.start : dayOpenIso;
                    const segEndIso = s.end < dayCloseIso ? s.end : dayCloseIso;
                    const segStartMin = timeToMinutes(segStartIso.slice(11, 16));
                    const segEndMin = timeToMinutes(segEndIso.slice(11, 16));
                    if (segEndMin <= segStartMin) continue;

                    const kind = s.kind ? String(s.kind).toLowerCase() : "booked";
                    const block = document.createElement("div");
                    block.className = `cal-slot cal-kind-${kind}`;
                    block.style.top = `${((segStartMin - openMin) / ROW_MINUTES) * ROW_HEIGHT}px`;
                    block.style.height = `${Math.max(((segEndMin - segStartMin) / ROW_MINUTES) * ROW_HEIGHT, 12)}px`;

                    const labelText = s.label || s.kind || "Busy";
                    const timeRange = `${segStartIso.slice(11, 16)}–${segEndIso.slice(11, 16)}`;
                    block.title = `${labelText} (${timeRange})`;
                    block.textContent = labelText;
                    slotLayer.appendChild(block);
                }

                colEl.appendChild(slotLayer);
                grid.appendChild(colEl);
                dayCols.push({ date: dateStr, cells });
            }

            scrollWrap.replaceChildren(grid);

            if (selectMode) {
                if (firstFocusable) {
                    setRovingFocus(firstFocusable.dayIdx, firstFocusable.rowIdx);
                } else if (dayCols[0] && dayCols[0].cells[0]) {
                    setRovingFocus(0, 0);
                }

                grid.addEventListener("mousedown", onMouseDown);
                grid.addEventListener("mouseover", onMouseOver);
                grid.addEventListener("keydown", onKeyDown);
            }

            setStatus(defaultStatusText(), false);
        }

        function onMouseDown(e) {
            if (e.button !== 0) return;
            const cell = e.target.closest(".cal-cell");
            if (!cell || cell.dataset.selectable !== "true") return;
            e.preventDefault();

            const dayIdx = Number(cell.dataset.dayIdx);
            const rowIdx = Number(cell.dataset.rowIdx);
            state.kbSelecting = false;
            setRovingFocus(dayIdx, rowIdx);
            cell.focus();

            activeDrag = { dayIdx, anchorRow: rowIdx, endRow: rowIdx };
            applySelectionVisuals(dayIdx, rowIdx, rowIdx);

            const finish = () => {
                if (!activeDrag) return;
                const { dayIdx: d, anchorRow: a, endRow: end } = activeDrag;
                activeDrag = null;
                commitSelection(d, a, end);
            };
            document.addEventListener("mouseup", finish, { once: true });
        }

        function onMouseOver(e) {
            if (!activeDrag) return;
            const cell = e.target.closest(".cal-cell");
            if (!cell) return;
            const dayIdx = Number(cell.dataset.dayIdx);
            if (dayIdx !== activeDrag.dayIdx) return;

            const targetRow = Number(cell.dataset.rowIdx);
            const clamped = clampRowIndex(dayCols[dayIdx], activeDrag.anchorRow, targetRow);
            activeDrag.endRow = clamped;
            applySelectionVisuals(dayIdx, activeDrag.anchorRow, clamped);
        }

        function onKeyDown(e) {
            const cell = e.target.closest(".cal-cell");
            if (!cell) return;
            const dayIdx = Number(cell.dataset.dayIdx);
            const rowIdx = Number(cell.dataset.rowIdx);
            const col = dayCols[dayIdx];
            if (!col) return;

            if (e.key === "ArrowDown" || e.key === "ArrowUp") {
                e.preventDefault();
                const delta = e.key === "ArrowDown" ? 1 : -1;
                const targetRow = rowIdx + delta;
                if (targetRow < 0 || targetRow >= col.cells.length) return;

                if (state.kbSelecting || e.shiftKey) {
                    if (!state.kbSelecting) {
                        if (cell.dataset.selectable !== "true") return;
                        state.kbSelecting = true;
                        state.selection = { dayIdx, startRow: rowIdx, endRow: rowIdx };
                    }
                    const anchor = state.selection.startRow;
                    const clamped = clampRowIndex(col, anchor, targetRow);
                    state.selection.endRow = clamped;
                    applySelectionVisuals(dayIdx, anchor, clamped);
                    setRovingFocus(dayIdx, clamped);
                    col.cells[clamped].focus();
                    const minR = Math.min(anchor, clamped);
                    const maxR = Math.max(anchor, clamped);
                    setStatus(
                        `Selecting: ${App.formatDate(col.date)}, ${col.cells[minR].dataset.start}–${col.cells[maxR].dataset.end} (Enter to confirm, Esc to cancel)`,
                        false
                    );
                } else {
                    setRovingFocus(dayIdx, targetRow);
                    col.cells[targetRow].focus();
                }
                return;
            }

            if (e.key === "ArrowLeft" || e.key === "ArrowRight") {
                e.preventDefault();
                if (state.kbSelecting) return;
                const targetDay = dayIdx + (e.key === "ArrowRight" ? 1 : -1);
                if (targetDay < 0 || targetDay >= dayCols.length) return;
                setRovingFocus(targetDay, rowIdx);
                dayCols[targetDay].cells[rowIdx].focus();
                return;
            }

            if (e.key === "Enter" || e.key === " ") {
                e.preventDefault();
                if (state.kbSelecting && state.selection && state.selection.dayIdx === dayIdx) {
                    const { startRow, endRow } = state.selection;
                    state.kbSelecting = false;
                    commitSelection(dayIdx, startRow, endRow);
                } else if (cell.dataset.selectable === "true") {
                    state.kbSelecting = true;
                    state.selection = { dayIdx, startRow: rowIdx, endRow: rowIdx };
                    applySelectionVisuals(dayIdx, rowIdx, rowIdx);
                    setStatus(
                        `Selecting: ${App.formatDate(col.date)}, ${cell.dataset.start}–${cell.dataset.end} (Arrow keys to extend, Enter to confirm, Esc to cancel)`,
                        false
                    );
                }
                return;
            }

            if (e.key === "Escape" && state.kbSelecting) {
                e.preventDefault();
                state.kbSelecting = false;
                state.selection = null;
                clearSelectionVisuals();
                setStatus(defaultStatusText(), false);
            }
        }

        async function load() {
            const mySeq = ++state.loadSeq;
            updateNavButtons(true);
            setStatus("Loading availability...", false);

            try {
                const data = await App.getJson("/api/slots", {
                    resourceId,
                    from: state.from,
                    days: state.days
                });
                if (mySeq !== state.loadSeq) return;

                state.open = data.open || "08:00";
                state.close = data.close || "20:00";
                state.from = data.from || state.from;
                state.days = Number(data.days) || state.days;
                state.maxDate = data.maxDate || null;
                state.slots = Array.isArray(data.slots) ? data.slots : [];

                renderGrid();
                updateNavButtons(false);
            } catch (err) {
                if (mySeq !== state.loadSeq) return;
                updateNavButtons(false);
                scrollWrap.replaceChildren();
                const errBox = document.createElement("div");
                errBox.className = "alert alert-error row";
                const msg = document.createElement("span");
                msg.textContent = (err && err.message) ? err.message : "Could not load availability.";
                const retry = document.createElement("button");
                retry.type = "button";
                retry.className = "btn btn-sm";
                retry.textContent = "Retry";
                retry.addEventListener("click", load);
                errBox.append(msg, retry);
                scrollWrap.appendChild(errBox);
                setStatus("", false);
            }
        }

        prevBtn.addEventListener("click", () => {
            const candidate = addDays(state.from, -state.days);
            state.from = candidate < todayIso ? todayIso : candidate;
            load();
        });

        nextBtn.addEventListener("click", () => {
            const candidate = addDays(state.from, state.days);
            if (!state.maxDate || candidate <= state.maxDate) {
                state.from = candidate;
                load();
            }
        });

        load();
    }

    function autoMount() {
        document.querySelectorAll(".calendar[data-resource-id]").forEach(mountCalendar);
    }

    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", autoMount);
    } else {
        autoMount();
    }
})();