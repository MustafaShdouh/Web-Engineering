"use strict";

document.addEventListener("DOMContentLoaded", () => {
    const startDate = document.getElementById("m-start-date");
    const startTime = document.getElementById("m-start-time");
    const endDate = document.getElementById("m-end-date");
    const endTime = document.getElementById("m-end-time");
    const reason = document.getElementById("m-reason");
    const reasonCount = document.getElementById("m-reason-count");

    function clearFieldError(input) {
        if (!input) return;
        input.classList.remove("is-invalid");
        const field = input.closest(".field");
        if (!field) return;
        const err = field.querySelector(".field-error");
        if (err) {
            err.remove();
        }
    }

    function updateReasonCount() {
        if (!reason || !reasonCount) return;
        reasonCount.textContent = `${reason.value.trim().length} / 255`;
    }

    if (startDate && endDate) {
        startDate.addEventListener("change", () => {
            if (startDate.value && (!endDate.value || endDate.value < startDate.value)) {
                endDate.value = startDate.value;
            }
        });
    }

    if (reason) {
        reason.addEventListener("input", updateReasonCount);
        updateReasonCount();
    }

    const calendar = document.querySelector(".calendar[data-select='true']");
    if (calendar && startDate && startTime && endDate && endTime) {
        calendar.addEventListener("slot:selected", (e) => {
            const detail = e.detail;
            if (!detail || !detail.date || !detail.start || !detail.end) {
                return;
            }
            startDate.value = detail.date;
            endDate.value = detail.date;
            startTime.value = detail.start;
            endTime.value = detail.end;

            clearFieldError(startDate);
            clearFieldError(startTime);
            clearFieldError(endDate);
            clearFieldError(endTime);

            if (window.App) {
                App.toast(`Filled ${App.formatDate(detail.date)}, ${detail.start}–${detail.end}`, "info");
            }
            if (reason) {
                reason.focus();
            }
        });
    }
});