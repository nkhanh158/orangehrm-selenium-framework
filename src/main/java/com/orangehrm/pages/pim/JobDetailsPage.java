package com.orangehrm.pages.pim;

import com.orangehrm.base.AuthenticatedPage;
import com.orangehrm.components.DropdownComponent;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Job tab of an employee: job title, employment status and the other details of the employee's job.
 */
public class JobDetailsPage extends AuthenticatedPage {

    private static final String URL_FRAGMENT = "/pim/viewJobDetails";

    private final By saveButton = By.cssSelector("form button[type='submit']");

    private final DropdownComponent jobTitle;

    public JobDetailsPage(WebDriver driver) {
        super(driver);
        this.jobTitle = new DropdownComponent(driver, "Job Title");
    }

    /**
     * Waits until the stored details are shown. A value selected earlier would be overwritten when they arrive from
     * the server.
     */
    JobDetailsPage waitUntilLoaded() {
        waitForUrlContains(URL_FRAGMENT);
        waitForVisible(saveButton);
        waitForSpinnerToDisappear();
        return this;
    }

    @Step("Select Job Title '{title}'")
    public JobDetailsPage selectJobTitle(String title) {
        jobTitle.select(title);
        return this;
    }

    /**
     * Job title shown in the form, or an empty string when none is selected.
     */
    public String getJobTitle() {
        return jobTitle.getSelected();
    }

    /**
     * @return the message of the toast, e.g. "Successfully Updated"
     */
    @Step("Save job details")
    public String save() {
        click(saveButton);
        return toast().getMessage();
    }
}
