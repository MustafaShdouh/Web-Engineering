"use strict";
/* Statistics page (owner S2): click a column header of the utilization table to sort by it.
   Numeric columns sort by their data-value; a second click reverses the order. */
(function () {
    const table = document.getElementById("utilization");
    if (!table) {
        return;
    }
    const headers = Array.from(table.querySelectorAll("th[data-sort]"));
    const body = table.tBodies[0];

    function cellValue(row, index, numeric) {
        const cell = row.cells[index];
        if (numeric) {
            return parseFloat(cell.dataset.value || cell.textContent) || 0;
        }
        return cell.textContent.trim().toLowerCase();
    }

    headers.forEach((th, index) => {
        th.setAttribute("tabindex", "0");
        const sort = () => {
            const numeric = th.dataset.sort === "number";
            const dir = th.dataset.dir === "asc" ? "desc" : "asc";
            headers.forEach((h) => delete h.dataset.dir);
            th.dataset.dir = dir;
            const rows = Array.from(body.rows);
            rows.sort((a, b) => {
                const x = cellValue(a, index, numeric);
                const y = cellValue(b, index, numeric);
                const cmp = x < y ? -1 : x > y ? 1 : 0;
                return dir === "asc" ? cmp : -cmp;
            });
            rows.forEach((r) => body.appendChild(r));
        };
        th.addEventListener("click", sort);
        th.addEventListener("keydown", (e) => {
            if (e.key === "Enter" || e.key === " ") {
                e.preventDefault();
                sort();
            }
        });
    });
})();
