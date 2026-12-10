package com.orangehrm.pages.leave;

import com.orangehrm.config.ConfigReader;
import com.orangehrm.models.LeaveRequest;
import io.qameta.allure.Step;
import org.openqa.selenium.WebDriver;

/**
 * Leave > Apply: the logged-in employee applies for leave, which waits for approval as "Pending Approval". The form
 * offers only leave types that the employee has an entitlement for.
 */
public class ApplyLeavePage extends LeaveFormPage {

    private static final String PATH = "/web/index.php/leave/applyLeave";

    public ApplyLeavePage(WebDriver driver) {
        super(driver);
    }

    @Step("Open Leave > Apply")
    public static ApplyLeavePage open(WebDriver driver) {
        driver.get(ConfigReader.browserBaseUrl() + PATH);
        return new ApplyLeavePage(driver);
    }

    /**
     * @return the message of the toast, e.g. "Successfully Saved"
     */
    @Step("Apply for {leave.leaveType} from {leave.from} to {leave.to}")
    public String apply(LeaveRequest leave) {
        enterLeave(leave);
        return submit();
    }
}
