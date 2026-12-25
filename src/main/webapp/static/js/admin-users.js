"use strict";
/* User page (owner S1): the department select is shown only for a laboratory administrator. */
(function () {
    const role = document.getElementById("role");
    const managed = document.getElementById("managed-department");
    if (!role || !managed) {
        return;
    }
    const update = () => {
        managed.hidden = role.value !== "LAB_ADMIN";
    };
    role.addEventListener("change", update);
    update();
})();
