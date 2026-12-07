package com.orangehrm.flows;

import com.orangehrm.data.LeaveCalendar;
import com.orangehrm.models.Employee;
import com.orangehrm.models.LeavePeriod;
import com.orangehrm.pages.leave.AddEntitlementPage;
import com.orangehrm.pages.leave.HolidaysPage;
import io.qameta.allure.Step;
import org.openqa.selenium.WebDriver;

import java.time.LocalDate;
import java.util.HashSet;

/**
 * Leave setup done as Admin before a test applies for or assigns leave.
 */
public class LeaveFlow {

    private final WebDriver driver;

    public LeaveFlow(WebDriver driver) {
        this.driver = driver;
    }

    /**
     * Reads what decides which days count as leave: the current leave period, the application's date format and the
     * holidays from tomorrow to the end of the next leave period.
     */
    @Step("Read the leave periods and holidays")
    public LeaveCalendar readLeaveCalendar(LocalDate today) {
        HolidaysPage holidays = HolidaysPage.open(driver);
        LeavePeriod current = holidays.getCurrentLeavePeriod();
        return new LeaveCalendar(current,
                new HashSet<>(holidays.getHolidays(today.plusDays(1), current.next().end())),
                holidays.dateFormat());
    }

    /**
     * Gives the employee days of the leave type in the leave period that contains {@code date}.
     */
    @Step("Give {employee.lastName} {days} days of {leaveType}")
    public void addEntitlement(Employee employee, String leaveType, LeaveCalendar calendar, LocalDate date, int days) {
        AddEntitlementPage.open(driver).addEntitlement(employee, leaveType, calendar.periodLabel(date), days);
    }
}
