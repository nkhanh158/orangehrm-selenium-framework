package com.orangehrm.api;

import com.orangehrm.models.Employee;
import com.orangehrm.models.LeaveRow;
import io.qameta.allure.Step;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Leave of employees, as Admin and supervisors see it in Leave > Leave List.
 */
public class LeaveApi {

    private static final String LEAVE_REQUESTS = "/leave/employees/leave-requests";
    // Rejected, Cancelled, Pending Approval, Scheduled and Taken, as the API numbers them.
    private static final List<Integer> ALL_STATUSES = List.of(-1, 0, 1, 2, 3);

    private final ApiClient api;

    public LeaveApi(ApiClient api) {
        this.api = api;
    }

    /**
     * Leave of the employee, in any status, that overlaps the dates, in the form of the rows of the Leave List.
     */
    @Step("Read the leave of employee {empNumber} from {from} to {to} through the API")
    public List<LeaveRow> leaveOf(int empNumber, LocalDate from, LocalDate to) {
        return ApiClient.listOf(api.get(LEAVE_REQUESTS, Map.of(
                "empNumber", empNumber,
                "fromDate", from.toString(),
                "toDate", to.toString(),
                "statuses[]", ALL_STATUSES,
                "includeEmployees", "currentAndPast")), LeaveRequestData.class).stream()
                .map(LeaveRequestData::toRow)
                .toList();
    }

    private static String days(double days) {
        return String.format(Locale.ROOT, "%.2f", days);
    }

    record LeaveRequestData(Dates dates, double noOfDays, List<StatusPart> leaveBreakdown, EmployeeData employee,
                            LeaveType leaveType, Comment lastComment) {

        /**
         * The Status column shows each status with its days, e.g. "Scheduled (1.00)".
         */
        LeaveRow toRow() {
            LocalDate from = LocalDate.parse(dates.fromDate());
            LocalDate to = dates.toDate() == null ? from : LocalDate.parse(dates.toDate());
            String status = leaveBreakdown.stream()
                    .map(part -> part.name() + " (" + days(part.lengthDays()) + ")")
                    .collect(Collectors.joining(", "));
            return new LeaveRow(from, to, employee.toEmployee().fullName(), leaveType.name(), days(noOfDays), status,
                    lastComment == null ? "" : lastComment.comment());
        }
    }

    record Dates(String fromDate, String toDate) {
    }

    record StatusPart(String name, double lengthDays) {
    }

    record EmployeeData(String firstName, String middleName, String lastName, String employeeId) {

        Employee toEmployee() {
            return new Employee(firstName, middleName, lastName, employeeId);
        }
    }

    record LeaveType(String name) {
    }

    record Comment(String comment) {
    }
}
