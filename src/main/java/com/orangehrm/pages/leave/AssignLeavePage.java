package com.orangehrm.pages.leave;

import com.orangehrm.components.AutocompleteComponent;
import com.orangehrm.config.ConfigReader;
import com.orangehrm.models.Employee;
import com.orangehrm.models.LeaveRequest;
import io.qameta.allure.Step;
import org.openqa.selenium.WebDriver;

/**
 * Leave > Assign Leave: an Admin records leave for an employee. The leave needs no approval: it is "Scheduled" at
 * once, or "Taken" for days that have passed.
 */
public class AssignLeavePage extends LeaveFormPage {

    private static final String PATH = "/web/index.php/leave/assignLeave";

    private final AutocompleteComponent employeeName;

    public AssignLeavePage(WebDriver driver) {
        super(driver);
        this.employeeName = new AutocompleteComponent(driver, inputByLabel("Employee Name"));
    }

    @Step("Open Leave > Assign Leave")
    public static AssignLeavePage open(WebDriver driver) {
        driver.get(ConfigReader.browserBaseUrl() + PATH);
        return new AssignLeavePage(driver);
    }

    /**
     * Assigns the leave. The employee is found by typing the last name and picking the full name from the
     * suggestions.
     *
     * @return the message of the toast, e.g. "Successfully Saved"
     */
    @Step("Assign {leave.leaveType} from {leave.from} to {leave.to} to {employee.lastName}")
    public String assign(Employee employee, LeaveRequest leave) {
        employeeName.type(employee.lastName()).select(employee.fullName());
        enterLeave(leave);
        return submit();
    }
}
