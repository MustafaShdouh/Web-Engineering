/*
 * reservations.js (S4) - reservation lists (/my/reservations and /manage/reservations).
 * Filter forms marked data-autosubmit reload the list as soon as a select or date changes.
 * Without JavaScript the "Filter" button does the same.
 */
(function () {
  'use strict';

  document.querySelectorAll('form[data-autosubmit]').forEach(function (form) {
    form.addEventListener('change', function (e) {
      const t = e.target;
      if (t.tagName === 'SELECT' || t.type === 'date') {
        // A filter change starts again from page 1 (the pager adds page; the form never sends it).
        if (typeof form.requestSubmit === 'function') {
          form.requestSubmit();
        } else {
          form.submit();
        }
      }
    });
  });
})();
