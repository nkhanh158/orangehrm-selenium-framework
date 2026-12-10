package com.orangehrm.tests.e2e;

import com.orangehrm.api.EmployeeApi;
import com.orangehrm.api.LeaveApi;
import com.orangehrm.data.LeaveCalendar;
import com.orangehrm.data.TestDataFactory;
import com.orangehrm.flows.EmployeeFlow;
import com.orangehrm.flows.JobTitleFlow;
import com.orangehrm.flows.LeaveFlow;
import com.orangehrm.models.Employee;
import com.orangehrm.models.JobTitle;
import com.orangehrm.models.LeaveRequest;
import com.orangehrm.models.LeaveRow;
import com.orangehrm.models.LeaveStatus;
import com.orangehrm.models.SystemUser;
import com.orangehrm.models.UserRole;
import com.orangehrm.models.UserStatus;
import com.orangehrm.pages.DashboardPage;
import com.orangehrm.pages.admin.JobTitlesPage;
import com.orangehrm.pages.admin.SystemUsersPage;
import com.orangehrm.pages.leave.ApplyLeavePage;
import com.orangehrm.pages.leave.LeaveListPage;
import com.orangehrm.pages.pim.PersonalDetailsPage;
import com.orangehrm.tests.admin.AdminBaseTest;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Step;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.testng.Assert.assertEquals;

/**
 * The journey of a new hire, every step in the UI as the users take it: Admin creates a job title, adds the employee
 * with that job title, creates the employee's user and gives leave; the employee applies for leave, Admin approves it
 * and the employee sees it scheduled. The stored records are checked through the API at the end.
 * <p>
 * Each step builds on the one before, so the test stops at the first step that fails. The job title and the employee
 * are deleted after the test; deleting the employee also deletes the user, the entitlement and the leave.
 */
@Feature("End to end")
public class HireToLeaveTest extends AdminBaseTest {

    private static final String LEAVE_TYPE = "CAN - Personal";
    private static final int ENTITLED_DAYS = 5;
    private static final String COMMENT = "First day off";

    @Test(groups = "regression",
            description = "E2E-01: A new hire gets a job title and a user, applies for leave and Admin approves it")
    @Severity(SeverityLevel.CRITICAL)
    public void shouldTakeNewHireFromHiringToScheduledLeave() {
        JobTitle jobTitle = TestDataFactory.randomJobTitle();
        Employee employee = TestDataFactory.randomEmployee();
        SystemUser user = TestDataFactory.randomSystemUser(employee, UserRole.ESS, UserStatus.ENABLED);

        loginAsAdmin();
        createJobTitle(jobTitle);
        hire(employee, jobTitle.title());
        createUserAccount(user);
        LocalDate day = giveLeave(employee);

        applyForLeave(user, day);
        approveLeave(employee, day);
        checkLeaveIsScheduledForEmployee(user, day);
        checkStoredRecords(employee, jobTitle.title(), day);
    }

    @Step("Admin creates job title '{jobTitle.title}'")
    private void createJobTitle(JobTitle jobTitle) {
        deleteJobTitleAfterTest(jobTitle.title());
        JobTitlesPage jobTitles = new JobTitleFlow(driver()).createJobTitle(jobTitle);

        assertEquals(jobTitles.findJobTitle(jobTitle.title()), Optional.of(jobTitle.toRow()),
                "The new job title should be listed");
    }

    @Step("Admin adds employee {employee.lastName} as '{jobTitle}'")
    private void hire(Employee employee, String jobTitle) {
        deleteEmployeeAfterTest(employee.employeeId());
        PersonalDetailsPage details = new EmployeeFlow(driver()).createEmployee(employee);
        assertEquals(details.getEmployee(), employee, "Saved employee");

        String message = details.openJobDetails().selectJobTitle(jobTitle).save();

        assertEquals(message, "Successfully Updated", "Toast after saving the job title");
    }

    @Step("Admin creates the ESS user '{user.login.username}'")
    private void createUserAccount(SystemUser user) {
        SystemUsersPage users = SystemUsersPage.open(driver())
                .clickAdd()
                .enterUser(user)
                .save()
                .searchByUsername(user.username());

        assertEquals(users.getUsers(), List.of(user.toRow()), "The new user should be listed");
    }

    /**
     * @return the working day the employee will take off
     */
    @Step("Admin gives {employee.lastName} days of leave")
    private LocalDate giveLeave(Employee employee) {
        LeaveFlow flow = new LeaveFlow(driver());
        LocalDate today = LocalDate.now();
        LeaveCalendar calendar = flow.readLeaveCalendar(today);
        LocalDate day = calendar.nextWorkingDays(today, 1).get(0);
        flow.addEntitlement(employee, LEAVE_TYPE, calendar, day, ENTITLED_DAYS);
        return day;
    }

    @Step("The employee logs in and applies for leave on {day}")
    private void applyForLeave(SystemUser user, LocalDate day) {
        DashboardPage dashboard = switchUser().loginAs(user.username(), user.password());
        assertEquals(dashboard.header().getUserName(), user.employee().fullName(), "Logged in as the new employee");

        String message = ApplyLeavePage.open(driver()).apply(LeaveRequest.oneDay(LEAVE_TYPE, day, COMMENT));

        assertEquals(message, "Successfully Saved", "Toast after applying");
        assertEquals(myLeave(day), List.of(leave(user.employee(), day, LeaveStatus.PENDING_APPROVAL)),
                "My Leave should show the leave waiting for approval");
    }

    @Step("Admin approves the leave of {employee.lastName}")
    private void approveLeave(Employee employee, LocalDate day) {
        startNewAdminSession();
        LeaveListPage leaveList = LeaveListPage.open(driver())
                .filterByDates(day, day)
                .filterByStatus(LeaveStatus.PENDING_APPROVAL)
                .filterByEmployee(employee)
                .clickSearch();
        assertEquals(leaveList.getLeaves(), List.of(leave(employee, day, LeaveStatus.PENDING_APPROVAL)),
                "Leave List should show the leave waiting for approval");

        assertEquals(leaveList.approve(employee), "Successfully Updated", "Toast after approving");
    }

    @Step("The employee sees the leave scheduled")
    private void checkLeaveIsScheduledForEmployee(SystemUser user, LocalDate day) {
        switchUser().loginAs(user.username(), user.password());

        assertEquals(myLeave(day), List.of(leave(user.employee(), day, LeaveStatus.SCHEDULED)),
                "My Leave should show the approved leave as scheduled");
    }

    @Step("The stored employee has the job title and the scheduled leave")
    private void checkStoredRecords(Employee employee, String jobTitle, LocalDate day) {
        EmployeeApi employees = new EmployeeApi(adminApi());
        int empNumber = employees.findEmpNumber(employee.employeeId())
                .orElseThrow(() -> new AssertionError("Employee " + employee.employeeId() + " should be stored"));

        assertEquals(employees.getJobTitle(empNumber), Optional.of(jobTitle), "Stored job title");
        assertEquals(new LeaveApi(adminApi()).leaveOf(empNumber, day, day),
                List.of(leave(employee, day, LeaveStatus.SCHEDULED)), "Stored leave");
    }

    private List<LeaveRow> myLeave(LocalDate day) {
        return LeaveListPage.openMyLeave(driver())
                .filterByDates(day, day)
                .clickSearch()
                .getLeaves();
    }

    private static LeaveRow leave(Employee employee, LocalDate day, LeaveStatus status) {
        return new LeaveRow(day, day, employee.fullName(), LEAVE_TYPE, "1.00", status.withDays("1.00"), COMMENT);
    }
}
