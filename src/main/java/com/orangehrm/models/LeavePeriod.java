package com.orangehrm.models;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Leave year to which entitlements belong, e.g. 2026-01-01 to 2026-12-31. OrangeHRM generates every period one year
 * long from the configured start day.
 */
public record LeavePeriod(LocalDate start, LocalDate end) {

    public LeavePeriod {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("Leave period ends before it starts: " + start + " to " + end);
        }
    }

    public boolean contains(LocalDate date) {
        return !date.isBefore(start) && !date.isAfter(end);
    }

    /**
     * The period right after this one.
     */
    public LeavePeriod next() {
        LocalDate nextStart = end.plusDays(1);
        return new LeavePeriod(nextStart, nextStart.plusYears(1).minusDays(1));
    }

    /**
     * Period as the Leave Period dropdown lists it, e.g. "2026-01-01 - 2026-12-31" for the format yyyy-MM-dd.
     */
    public String label(DateTimeFormatter format) {
        return format.format(start) + " - " + format.format(end);
    }
}
