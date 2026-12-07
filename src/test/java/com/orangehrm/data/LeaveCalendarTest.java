package com.orangehrm.data;

import com.orangehrm.models.LeavePeriod;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertThrows;
import static org.testng.Assert.assertTrue;

@Feature("Framework")
@Story("Test data")
@Test(groups = "framework")
public class LeaveCalendarTest {

    private static final LeavePeriod YEAR_2026 = new LeavePeriod(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
    private static final Set<LocalDate> CHRISTMAS = Set.of(LocalDate.of(2026, 12, 25), LocalDate.of(2027, 1, 1));
    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE;

    private final LeaveCalendar calendar = new LeaveCalendar(YEAR_2026, CHRISTMAS, ISO);

    @Test
    public void shouldSkipWeekendsAndHolidays() {
        assertFalse(calendar.isWorkingDay(LocalDate.of(2026, 12, 12)), "Saturday");
        assertFalse(calendar.isWorkingDay(LocalDate.of(2026, 12, 13)), "Sunday");
        assertFalse(calendar.isWorkingDay(LocalDate.of(2026, 12, 25)), "Holiday");
        assertTrue(calendar.isWorkingDay(LocalDate.of(2026, 12, 14)), "Monday");
    }

    @Test
    public void shouldStartTheDayAfterToday() {
        // Thursday 10 December: Friday, then Monday after the weekend.
        assertEquals(calendar.nextWorkingDays(LocalDate.of(2026, 12, 10), 2),
                List.of(LocalDate.of(2026, 12, 11), LocalDate.of(2026, 12, 14)));
    }

    @Test
    public void shouldSkipHolidayInTheMiddle() {
        assertEquals(calendar.nextWorkingDays(LocalDate.of(2026, 12, 23), 2),
                List.of(LocalDate.of(2026, 12, 24), LocalDate.of(2026, 12, 28)));
    }

    @Test
    public void shouldMoveToTheNextPeriodWhenTheCurrentOneHasTooFewDaysLeft() {
        // 30 December leaves only the 31st in 2026; 1 January 2027 is a holiday.
        List<LocalDate> days = calendar.nextWorkingDays(LocalDate.of(2026, 12, 30), 2);

        assertEquals(days, List.of(LocalDate.of(2027, 1, 4), LocalDate.of(2027, 1, 5)));
        assertEquals(calendar.periodOf(days.get(0)),
                new LeavePeriod(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 12, 31)));
    }

    @Test
    public void shouldFollowAPeriodThatDoesNotStartInJanuary() {
        LeavePeriod fromApril = new LeavePeriod(LocalDate.of(2026, 4, 1), LocalDate.of(2027, 3, 31));

        assertEquals(fromApril.next(), new LeavePeriod(LocalDate.of(2027, 4, 1), LocalDate.of(2028, 3, 31)));
        assertEquals(new LeaveCalendar(fromApril, Set.of(), ISO).nextWorkingDays(LocalDate.of(2027, 3, 31), 1),
                List.of(LocalDate.of(2027, 4, 1)));
    }

    @Test
    public void shouldRejectDateOutsideTheOfferedPeriods() {
        assertThrows(IllegalArgumentException.class, () -> calendar.periodOf(LocalDate.of(2028, 1, 3)));
    }

    @Test
    public void shouldLabelPeriodInTheApplicationDateFormat() {
        LeaveCalendar dayFirst = new LeaveCalendar(YEAR_2026, Set.of(), DateTimeFormatter.ofPattern("dd-MM-yyyy"));

        assertEquals(dayFirst.periodLabel(LocalDate.of(2027, 2, 1)), "01-01-2027 - 31-12-2027");
    }
}
