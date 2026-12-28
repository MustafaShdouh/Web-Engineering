"use strict";
/* Resource form (owner S2): preview the chosen image and warn before submit if it is over 5 MB.
   The server checks again; this only saves the user a slow, failing upload. */
(function () {
    const MAX = 5 * 1024 * 1024;
    const form = document.getElementById("resource-form");
    if (!form) {
        return;
    }
    const input = form.querySelector('input[type="file"][name="image"]');
    const preview = document.getElementById("image-preview");
    let objectUrl = null;

    function tooBig() {
        return input && input.files.length > 0 && input.files[0].size > MAX;
    }

    if (input && preview) {
        input.addEventListener("change", () => {
            if (objectUrl) {
                URL.revokeObjectURL(objectUrl);
                objectUrl = null;
            }
            const file = input.files[0];
            if (!file) {
                return;
            }
            if (file.size > MAX) {
                App.toast("Image must be 5 MB or smaller.", "error");
                return;
            }
            objectUrl = URL.createObjectURL(file);
            preview.src = objectUrl;
            preview.hidden = false;
        });
    }

    form.addEventListener("submit", (event) => {
        if (tooBig()) {
            event.preventDefault();
            App.toast("Image must be 5 MB or smaller. Choose a smaller file.", "error");
            input.focus();
        }
    });
})();
