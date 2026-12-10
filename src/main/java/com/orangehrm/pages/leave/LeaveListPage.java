package com.orangehrm.pages.leave;

import com.orangehrm.base.AuthenticatedPage;
import com.orangehrm.components.AutocompleteComponent;
import com.orangehrm.components.DataTableComponent;
import com.orangehrm.components.DatePickerComponent;
import com.orangehrm.components.MultiSelectComponent;
import com.orangehrm.config.ConfigReader;
import com.orangehrm.models.Employee;
import com.orangehrm.models.LeaveRow;
import com.orangehrm.models.LeaveStatus;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Leave > Leave List: leave of all employees that the user may see, filtered by dates, status and employee. The filter
 * starts with the current leave period and "Pending Approval".
 * <p>
 * Leave > My Leave shows the same table for the leave of the logged-in employee, without the employee filter; its
 * filter starts with every status.
 */
public class LeaveListPage extends AuthenticatedPage {

    private static final String PATH = "/web/index.php/leave/viewLeaveList";
    private static final String MY_LEAVE_PATH = "/web/index.php/leave/viewMyLeaveList";
    // Leave of several days is shown as "2026-12-09 to 2026-12-10", leave of one day as its date.
    private static final String DATE_SEPARATOR = " to ";

    private final By searchButton = By.cssSelector(".oxd-table-filter button[type='submit']");

    private final DatePickerComponent fromDate;
    private final DatePickerComponent toDate;
    private final MultiSelectComponent statuses;
    private final AutocompleteComponent employeeName;
    private final DataTableComponent table;

    public LeaveListPage(WebDriver driver) {
        super(driver);
        this.fromDate = new DatePickerComponent(driver, "From Date");
        this.toDate = new DatePickerComponent(driver, "To Date");
        this.statuses = new MultiSelectComponent(driver, "Show Leave with Status");
        this.employeeName = new AutocompleteComponent(driver, inputByLabel("Employee Name"));
        this.table = new DataTableComponent(driver, By.cssSelector(".orangehrm-header-container .oxd-text--span"),
                By.cssSelector(".oxd-table-body"));
    }

    @Step("Open Leave > Leave List")
    public static LeaveListPage open(WebDriver driver) {
        return openAt(driver, PATH);
    }

    @Step("Open Leave > My Leave")
    public static LeaveListPage openMyLeave(WebDriver driver) {
        return openAt(driver, MY_LEAVE_PATH);
    }

    /**
     * Opens the page by URL and waits until the filter shows the current leave period, which the page asks the
     * server for after it has loaded. A date typed before that would be overwritten.
     */
    private static LeaveListPage openAt(WebDriver driver, String path) {
        driver.get(ConfigReader.browserBaseUrl() + path);
        LeaveListPage page = new LeaveListPage(driver);
        page.wait.until(d -> page.fromDate.get() != null && page.toDate.get() != null);
        return page;
    }

    @Step("Filter by dates from {from} to {to}")
    public LeaveListPage filterByDates(LocalDate from, LocalDate to) {
        fromDate.set(from);
        toDate.set(to);
        return this;
    }

    @Step("Filter by status {wanted}")
    public LeaveListPage filterByStatus(LeaveStatus... wanted) {
        statuses.selectOnly(Arrays.stream(wanted).map(LeaveStatus::label).toList());
        return this;
    }

    @Step("Filter by employee {employee.lastName}")
    public LeaveListPage filterByEmployee(Employee employee) {
        employeeName.type(employee.lastName()).select(employee.fullName());
        return this;
    }

    /**
     * Applies the current filters and waits for the table to reload.
     */
    @Step("Search")
    public LeaveListPage clickSearch() {
        table.reloadAfter(() -> click(searchButton));
        return this;
    }

    /**
     * Rows on the current page of the table. Dates are read in the date format of the application.
     */
    public List<LeaveRow> getLeaves() {
        table.getRowCount();
        DateTimeFormatter format = fromDate.dateFormat();
        List<String> dates = table.getColumnValues("Date");
        List<String> names = table.getColumnValues("Employee Name");
        List<String> types = table.getColumnValues("Leave Type");
        List<String> days = table.getColumnValues("Number of Days");
        List<String> statusTexts = table.getColumnValues("Status");
        List<String> comments = table.getColumnValues("Comments");
        return IntStream.range(0, dates.size())
                .mapToObj(i -> {
                    String[] range = dates.get(i).split(DATE_SEPARATOR);
                    LocalDate from = LocalDate.parse(range[0].trim(), format);
                    LocalDate to = range.length > 1 ? LocalDate.parse(range[1].trim(), format) : from;
                    return new LeaveRow(from, to, names.get(i), types.get(i), days.get(i), statusTexts.get(i),
                            comments.get(i));
                })
                .toList();
    }

    /**
     * Approves the leave in the row of the employee and waits for the table to reload.
     *
     * @return the message of the toast, read before the toast disappears
     */
    @Step("Approve the leave of {employee.lastName}")
    public String approve(Employee employee) {
        return table.reloadAfter(() -> {
            table.clickButtonInRow(employee.fullName(), "Approve");
            return toast().getMessage();
        });
    }
}
