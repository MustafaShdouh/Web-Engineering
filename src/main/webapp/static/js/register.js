"use strict";
/* Register and profile pages (owner S1): the department list follows the faculty, and the two
   passwords are compared before submitting. The server checks everything again. */
(function () {
    const faculty = document.getElementById("facultyId");
    const department = document.getElementById("departmentId");
    let lastRequest = 0;

    function fill(placeholder, items) {
        department.replaceChildren(new Option(placeholder, ""));
        for (const d of items) {
            department.add(new Option(d.name, d.id));
        }
    }

    if (faculty && department) {
        faculty.addEventListener("change", async () => {
            const request = ++lastRequest;
            if (!faculty.value) {
                fill("Choose a faculty first", []);
                return;
            }
            fill("Loading…", []);
            try {
                const items = await App.getJson("/api/departments", { facultyId: faculty.value });
                if (request === lastRequest) {          // ignore an old answer that arrives late
                    fill("Choose…", items);
                }
            } catch (e) {
                if (request === lastRequest) {
                    fill("Choose…", []);
                    App.toast(e.message, "error");
                }
            }
        });
    }

    const confirm = document.getElementById("confirmPassword");
    const password = document.getElementById("password") || document.getElementById("newPassword");
    if (confirm && password) {
        const check = () => confirm.setCustomValidity(
            confirm.value === password.value ? "" : "The passwords do not match.");
        password.addEventListener("input", check);
        confirm.addEventListener("input", check);
    }
})();
