/*
 * reservation.js (S4) - the new reservation form (/my/reservations/new).
 * - Fills date and times when the calendar fires "slot:selected".
 * - After any change (debounced 250 ms) asks /api/availability and shows the verdict next to the
 *   submit button. This is only advice: the button stays enabled and the server decides.
 */
(function () {
  'use strict';

  const form = document.getElementById('reservation-form');
  if (!form || !window.App) {
    return;
  }

  const resourceId = form.dataset.resourceId;
  const date = form.elements.namedItem('date');
  const start = form.elements.namedItem('startTime');
  const end = form.elements.namedItem('endTime');
  const verdict = document.getElementById('availability');
  let requestNo = 0;                         // ignore answers that arrive after a newer request

  function show(available, message) {
    verdict.className = '';
    verdict.textContent = '';
    if (available === true) {
      verdict.className = 'badge badge-available';
      verdict.textContent = 'Available';
    } else if (available === false) {
      verdict.className = 'alert alert-error';
      verdict.textContent = message;
    }
  }

  function selectValue(select, value) {
    const exists = Array.prototype.some.call(select.options, function (o) { return o.value === value; });
    select.value = exists ? value : '';
  }

  const check = App.debounce(function () {
    if (!date.value || !start.value || !end.value) {
      show(null);
      return;
    }
    const mine = ++requestNo;
    App.getJson('/api/availability', {
      resourceId: resourceId, date: date.value, start: start.value, end: end.value
    }).then(function (res) {
      if (mine === requestNo) {
        show(res.available, res.message);
      }
    }).catch(function (err) {
      if (mine === requestNo) {
        show(false, err.message);
      }
    });
  }, 250);

  document.addEventListener('slot:selected', function (e) {
    const d = e.detail || {};
    date.value = d.date || '';
    selectValue(start, d.start);
    selectValue(end, d.end);
    check();
  });

  [date, start, end].forEach(function (el) {
    el.addEventListener('change', check);
  });
  date.addEventListener('input', check);

  check();                                   // re-check values kept after a failed submit
})();
