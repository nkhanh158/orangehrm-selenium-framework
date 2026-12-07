package com.orangehrm.data;

import com.orangehrm.models.LeavePeriod;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Picks leave dates that count as working days, so that every day of a test's leave is one day of leave.
 * <p>
 * Saturday and Sunday are days off, as in the default work week of every environment, and so are the holidays
 * given. Leave can be taken in the current leave period and the next one, the last that OrangeHRM offers.
 */
public final class LeaveCalendar {

    private static final Set<DayOfWeek> WEEKEND = Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY);

    private final LeavePeriod currentPeriod;
    private final Set<LocalDate> holidays;
    private final DateTimeFormatter dateFormat;

    /**
     * @param dateFormat date format of the application, to name leave periods as the application does
     */
    public LeaveCalendar(LeavePeriod currentPeriod, Set<LocalDate> holidays, DateTimeFormatter dateFormat) {
        this.currentPeriod = Objects.requireNonNull(currentPeriod, "currentPeriod");
        this.holidays = Set.copyOf(holidays);
        this.dateFormat = Objects.requireNonNull(dateFormat, "dateFormat");
    }

    public boolean isWorkingDay(LocalDate date) {
        return !WEEKEND.contains(date.getDayOfWeek()) && !holidays.contains(date);
    }

    /**
     * The first {@code count} working days after {@code today}, all in one leave period, so that one entitlement
     * covers them. Days after today are used because leave on them is still to come: once approved, it is
     * "Scheduled", not "Taken". When the current period has too few such days left, the days come from the next one.
     *
     * @throws IllegalStateException if not even the next period has enough working days
     */
    public List<LocalDate> nextWorkingDays(LocalDate today, int count) {
        if (count < 1) {
            throw new IllegalArgumentException("count must be at least 1: " + count);
        }
        List<LocalDate> inCurrentPeriod = workingDays(today.plusDays(1), currentPeriod.end(), count);
        if (inCurrentPeriod.size() == count) {
            return inCurrentPeriod;
        }
        LeavePeriod next = currentPeriod.next();
        List<LocalDate> inNextPeriod = workingDays(next.start(), next.end(), count);
        if (inNextPeriod.size() == count) {
            return inNextPeriod;
        }
        throw new IllegalStateException("No " + count + " working days left in " + currentPeriod + " or " + next);
    }

    /**
     * The leave period that contains the date, the current or the next one.
     */
    public LeavePeriod periodOf(LocalDate date) {
        if (currentPeriod.contains(date)) {
            return currentPeriod;
        }
        LeavePeriod next = currentPeriod.next();
        if (next.contains(date)) {
            return next;
        }
        throw new IllegalArgumentException(date + " is neither in " + currentPeriod + " nor in " + next);
    }

    /**
     * Label of the leave period that contains the date, as the Leave Period dropdown lists it.
     */
    public String periodLabel(LocalDate date) {
        return periodOf(date).label(dateFormat);
    }

    private List<LocalDate> workingDays(LocalDate first, LocalDate last, int count) {
        List<LocalDate> days = new ArrayList<>();
        for (LocalDate date = first; !date.isAfter(last) && days.size() < count; date = date.plusDays(1)) {
            if (isWorkingDay(date)) {
                days.add(date);
            }
        }
        return days;
    }
}
