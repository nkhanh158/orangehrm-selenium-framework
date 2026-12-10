package com.orangehrm.pages.leave;

import com.orangehrm.base.AuthenticatedPage;
import com.orangehrm.components.AutocompleteComponent;
import com.orangehrm.components.DropdownComponent;
import com.orangehrm.config.ConfigReader;
import com.orangehrm.models.Employee;
import com.orangehrm.utils.WaitUtils;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;

/**
 * Leave > Entitlements > Add Entitlements: the number of days of a leave type that an employee may take in a leave
 * period. Without an entitlement an employee cannot apply for leave.
 */
public class AddEntitlementPage extends AuthenticatedPage {

    private static final String PATH = "/web/index.php/leave/addLeaveEntitlement";
    private static final String LIST_URL_FRAGMENT = "/leave/viewLeaveEntitlements";

    private final By entitlementInput = inputByLabel("Entitlement");
    private final By saveButton = By.cssSelector("button[type='submit']");
    private final By confirmButton = By.xpath("//div[contains(@class,'orangehrm-modal-footer')]"
            + "//button[normalize-space()='Confirm']");
    private final By listRecordCount = By.cssSelector(".orangehrm-horizontal-padding .oxd-text--span");

    private final AutocompleteComponent employeeName;
    private final DropdownComponent leaveType;
    private final DropdownComponent leavePeriod;

    public AddEntitlementPage(WebDriver driver) {
        super(driver);
        this.employeeName = new AutocompleteComponent(driver, inputByLabel("Employee Name"));
        this.leaveType = new DropdownComponent(driver, "Leave Type");
        this.leavePeriod = new DropdownComponent(driver, "Leave Period");
    }

    @Step("Open Leave > Entitlements > Add Entitlements")
    public static AddEntitlementPage open(WebDriver driver) {
        driver.get(ConfigReader.browserBaseUrl() + PATH);
        return new AddEntitlementPage(driver);
    }

    /**
     * Gives the employee {@code days} days of the leave type and saves. Saving always asks to confirm the new value,
     * e.g. "Existing Entitlement value 0.00 will be updated to 5.00".
     * <p>
     * Returns once the employee's entitlements are shown. The address of that page changes before the page has been
     * loaded; logging out at that moment ended the session before the page's request reached the server, which then
     * kept the page as the one to show after the next login, and so sent the next user there instead of to the
     * Dashboard.
     *
     * @param period the leave period as the dropdown lists it, e.g. "2026-01-01 - 2026-12-31"
     * @throws IllegalStateException if the form shows a validation message instead
     * @throws org.openqa.selenium.TimeoutException if saving does not finish within the timeout
     */
    @Step("Add {days} days of {type} in {period} for {employee.lastName}")
    public void addEntitlement(Employee employee, String type, String period, int days) {
        employeeName.type(employee.lastName()).select(employee.fullName());
        leaveType.select(type);
        leavePeriod.select(period);
        type(entitlementInput, String.valueOf(days));
        click(saveButton);
        try {
            // The form behind the dialog shows a loader until the dialog is answered, so click() would wait for it.
            wait.until(WaitUtils.clickSucceeds(confirmButton));
        } catch (TimeoutException e) {
            // No confirmation when validation kept the form open; waitUntilSaved reports the messages.
            log.debug("No confirmation was asked");
        }
        waitUntilSaved(LIST_URL_FRAGMENT, "Leave entitlement");
        waitForVisible(listRecordCount);
    }
}
