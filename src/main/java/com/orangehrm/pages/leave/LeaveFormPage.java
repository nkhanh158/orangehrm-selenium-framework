package com.orangehrm.pages.leave;

import com.orangehrm.base.AuthenticatedPage;
import com.orangehrm.components.DatePickerComponent;
import com.orangehrm.components.DropdownComponent;
import com.orangehrm.models.LeaveRequest;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Fields that Apply Leave and Assign Leave share: leave type, dates and comment. Leave of several days is taken in
 * full days, the default of the "Partial Days" field.
 */
abstract class LeaveFormPage extends AuthenticatedPage {

    private final By commentInput = By.xpath(fieldGroup("Comments") + "//textarea");
    private final By submitButton = By.cssSelector("form button[type='submit']");

    private final DropdownComponent leaveType;
    private final DatePickerComponent fromDate;
    private final DatePickerComponent toDate;

    protected LeaveFormPage(WebDriver driver) {
        super(driver);
        this.leaveType = new DropdownComponent(driver, "Leave Type");
        this.fromDate = new DatePickerComponent(driver, "From Date");
        this.toDate = new DatePickerComponent(driver, "To Date");
    }

    /**
     * Fills in the leave. When From Date loses focus, the form copies it into To Date, so To Date is checked after it
     * has been typed.
     */
    protected void enterLeave(LeaveRequest leave) {
        leaveType.select(leave.leaveType());
        fromDate.set(leave.from());
        toDate.set(leave.to());
        type(commentInput, leave.comment());
        wait.until(driver -> leave.from().equals(fromDate.get()) && leave.to().equals(toDate.get()));
    }

    /**
     * Submits the form and returns the message of the toast it shows, e.g. "Successfully Saved".
     */
    protected String submit() {
        click(submitButton);
        return toast().getMessage();
    }
}
