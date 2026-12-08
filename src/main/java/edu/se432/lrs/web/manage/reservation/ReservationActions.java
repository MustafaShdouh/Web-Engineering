package edu.se432.lrs.web.manage.reservation;

import edu.se432.lrs.model.Reservation;
import edu.se432.lrs.model.ReservationStatus;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Which manager actions the detail page offers, following the state machine of Shared Contract A.8.
 * Only decides what is shown; the service enforces the same rules again on every POST.
 */
final class ReservationActions {

    private ReservationActions() {
    }

    /** Keys approve, reject, complete, cancel mapped to true/false (read in the JSP as actions.approve, ...). */
    static Map<String, Boolean> allowed(Reservation r) {
        LocalDateTime now = LocalDateTime.now();
        boolean pending = r.getStatus() == ReservationStatus.PENDING;
        boolean approved = r.getStatus() == ReservationStatus.APPROVED;
        Map<String, Boolean> a = new LinkedHashMap<>();
        a.put("approve", pending && r.getStartAt().isAfter(now));
        a.put("reject", pending);
        a.put("complete", approved && !r.getEndAt().isAfter(now));
        a.put("cancel", (pending || approved) && now.isBefore(r.getEndAt()));
        return a;
    }
}
