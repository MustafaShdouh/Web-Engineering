package edu.se432.lrs.web.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Backs the EL functions of /WEB-INF/lrs.tld (prefix lrs):
 * ${lrs:date(x)} "Tue 05 Jan 2027", ${lrs:time(x)} "14:30", ${lrs:dateTime(x)} "05 Jan 2027, 14:30",
 * ${lrs:hours(d)} "3.5 h". A null value prints as an empty string.
 */
public final class TimeFormat {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEE dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);

    private TimeFormat() {
    }

    /** x may be a LocalDate or a LocalDateTime. */
    public static String date(Object x) {
        if (x instanceof LocalDateTime dt) {
            return DATE.format(dt);
        }
        if (x instanceof LocalDate d) {
            return DATE.format(d);
        }
        return "";
    }

    /** x may be a LocalTime or a LocalDateTime. */
    public static String time(Object x) {
        if (x instanceof LocalDateTime dt) {
            return TIME.format(dt);
        }
        if (x instanceof LocalTime t) {
            return TIME.format(t);
        }
        return "";
    }

    /** x may be a LocalDateTime or a LocalDate (then the time is left out). */
    public static String dateTime(Object x) {
        if (x instanceof LocalDateTime dt) {
            return DATE_TIME.format(dt);
        }
        if (x instanceof LocalDate d) {
            return DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH).format(d);
        }
        return "";
    }

    /** One decimal and " h", e.g. 3.5 h. */
    public static String hours(Object d) {
        if (!(d instanceof Number n)) {
            return "";
        }
        return String.format(Locale.ROOT, "%.1f h", n.doubleValue());
    }
}
