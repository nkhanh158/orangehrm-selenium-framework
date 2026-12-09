package com.orangehrm.tests.leave;

import com.orangehrm.data.LeaveCalendar;
import com.orangehrm.data.TestDataFactory;
import com.orangehrm.flows.LeaveFlow;
import com.orangehrm.models.Employee;
import com.orangehrm.models.LeaveRequest;
import com.orangehrm.models.LeaveRow;
import com.orangehrm.models.LeaveStatus;
import com.orangehrm.models.SystemUser;
import com.orangehrm.models.UserRole;
import com.orangehrm.models.UserStatus;
import com.orangehrm.pages.leave.ApplyLeavePage;
import com.orangehrm.pages.leave.AssignLeavePage;
import com.orangehrm.pages.leave.LeaveListPage;
import com.orangehrm.tests.admin.AdminBaseTest;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.util.List;

import static org.testng.Assert.assertEquals;

/**
 * Each test gives leave to an employee that it creates, on working days after today, so that its leave never meets
 * the leave of other users of a shared environment. Deleting the employee after the test also deletes the leave and
 * the entitlement.
 */
@Feature("Leave")
public class LeaveTest extends AdminBaseTest {

    private static final String LEAVE_TYPE = "CAN - Personal";
    private static final int ENTITLED_DAYS = 5;
    private static final String SAVED = "Successfully Saved";

    @Test(groups = "regression", description = "LEAVE-01: Admin assigns leave to an employee")
    @Story("Assign leave")
    public void shouldScheduleLeaveThatAdminAssigns() {
        Employee employee = TestDataFactory.randomEmployee();
        createEmployeesAsAdmin(employee);
        LocalDate day = prepareLeave(employee, 1).get(0);

        String message = AssignLeavePage.open(driver())
                .assign(employee, LeaveRequest.oneDay(LEAVE_TYPE, day, "Family event"));

        assertEquals(message, SAVED, "Toast after assigning");
        assertEquals(leaveOf(employee, day, day, LeaveStatus.SCHEDULED),
                List.of(new LeaveRow(day, day, employee.fullName(), LEAVE_TYPE, "1.00",
                        LeaveStatus.SCHEDULED.withDays("1.00"), "Family event")),
                "Leave List should show the assigned leave as scheduled");
    }

    @Test(groups = "regression", description = "LEAVE-02: An employee applies for leave and Admin approves it")
    @Story("Apply and approve")
    public void shouldScheduleLeaveWhenAdminApprovesIt() {
        SystemUser user = createUserAsAdmin(UserRole.ESS, UserStatus.ENABLED);
        Employee employee = user.employee();
        LocalDate day = prepareLeave(employee, 1).get(0);

        switchUser().loginAs(user.username(), user.password());
        String message = ApplyLeavePage.open(driver()).apply(LeaveRequest.oneDay(LEAVE_TYPE, day, "Medical appointment"));
        assertEquals(message, SAVED, "Toast after applying");

        startNewAdminSession();
        LeaveListPage leaveList = LeaveListPage.open(driver())
                .filterByDates(day, day)
                .filterByStatus(LeaveStatus.PENDING_APPROVAL)
                .filterByEmployee(employee)
                .clickSearch();
        assertEquals(leaveList.getLeaves(),
                List.of(new LeaveRow(day, day, employee.fullName(), LEAVE_TYPE, "1.00",
                        LeaveStatus.PENDING_APPROVAL.withDays("1.00"), "Medical appointment")),
                "The leave should wait for approval");

        assertEquals(leaveList.approve(employee), "Successfully Updated", "Toast after approving");
        assertEquals(leaveOf(employee, day, day, LeaveStatus.SCHEDULED).stream().map(LeaveRow::status).toList(),
                List.of(LeaveStatus.SCHEDULED.withDays("1.00")), "The approved leave should be scheduled");
    }

    /**
     * Two leaves on consecutive working days. The range ends the day before the second one, which may be a weekend
     * day, so the second leave is just outside it.
     */
    @Test(groups = "regression", description = "LEAVE-03: Leave List filters leave by date range")
    @Story("Leave list")
    public void shouldListOnlyLeaveInTheDateRange() {
        Employee employee = TestDataFactory.randomEmployee();
        createEmployeesAsAdmin(employee);
        List<LocalDate> days = prepareLeave(employee, 2);
        LocalDate inside = days.get(0);
        LocalDate outside = days.get(1);
        for (LocalDate day : days) {
            assertEquals(AssignLeavePage.open(driver()).assign(employee, LeaveRequest.oneDay(LEAVE_TYPE, day, "Day off")),
                    SAVED, "Toast after assigning leave on " + day);
        }

        List<LeaveRow> inRange = leaveOf(employee, inside, outside.minusDays(1), LeaveStatus.SCHEDULED);
        List<LeaveRow> bothDays = leaveOf(employee, inside, outside, LeaveStatus.SCHEDULED);

        assertEquals(inRange.stream().map(LeaveRow::from).toList(), List.of(inside),
                "Only the leave from " + inside + " to " + outside.minusDays(1) + " should be listed");
        assertEquals(bothDays.stream().map(LeaveRow::from).sorted().toList(), List.of(inside, outside),
                "A range that ends on " + outside + " should include the second leave");
    }

    /**
     * Picks {@code count} working days after today and gives the employee enough days of leave for them, as Admin.
     */
    private List<LocalDate> prepareLeave(Employee employee, int count) {
        LeaveFlow flow = new LeaveFlow(driver());
        LocalDate today = LocalDate.now();
        LeaveCalendar calendar = flow.readLeaveCalendar(today);
        List<LocalDate> days = calendar.nextWorkingDays(today, count);
        flow.addEntitlement(employee, LEAVE_TYPE, calendar, days.get(0), ENTITLED_DAYS);
        return days;
    }

    private List<LeaveRow> leaveOf(Employee employee, LocalDate from, LocalDate to, LeaveStatus status) {
        return LeaveListPage.open(driver())
                .filterByDates(from, to)
                .filterByStatus(status)
                .filterByEmployee(employee)
                .clickSearch()
                .getLeaves();
    }
}
