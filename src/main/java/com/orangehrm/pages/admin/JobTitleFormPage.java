package com.orangehrm.pages.admin;

import com.orangehrm.base.AuthenticatedPage;
import com.orangehrm.models.JobTitle;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.nio.file.Path;

/**
 * Add Job Title and Edit Job Title form. When a job specification is stored, the edit form shows its file name with a
 * download link, and options to keep, delete or replace it instead of the file input.
 */
public class JobTitleFormPage extends AuthenticatedPage {

    private static final String URL_FRAGMENT = "/admin/saveJobTitle";
    private static final String LIST_URL_FRAGMENT = "/admin/viewJobTitleList";
    private static final String TITLE_LABEL = "Job Title";

    private final By titleInput = inputByLabel(TITLE_LABEL);
    private final By descriptionInput = By.xpath(fieldGroup("Job Description") + "//textarea");
    private final By specificationInput = By.xpath(fieldGroup("Job Specification") + "//input[@type='file']");
    private final By noteInput = By.xpath(fieldGroup("Note") + "//textarea");
    private final By currentSpecification = By.cssSelector(".orangehrm-file-current .orangehrm-file-name");
    private final By saveButton = By.cssSelector("button[type='submit']");

    public JobTitleFormPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Waits until the edit form shows the stored job title. Values typed earlier would be overwritten when the
     * job title arrives from the server.
     */
    JobTitleFormPage waitUntilJobTitleLoaded() {
        waitForUrlContains(URL_FRAGMENT + "/");
        wait.until(driver -> !getValue(titleInput).isEmpty());
        return this;
    }

    @Step("Enter job title '{jobTitle.title}' with description, specification and note")
    public JobTitleFormPage enterJobTitle(JobTitle jobTitle) {
        enterTitle(jobTitle.title());
        enterDescription(jobTitle.description());
        attachSpecification(jobTitle.specification());
        type(noteInput, jobTitle.note());
        return this;
    }

    @Step("Enter title '{title}'")
    public JobTitleFormPage enterTitle(String title) {
        type(titleInput, title);
        return this;
    }

    @Step("Enter description '{description}'")
    public JobTitleFormPage enterDescription(String description) {
        type(descriptionInput, description);
        return this;
    }

    /**
     * The file input is hidden behind a styled button, so the path is sent to the input without waiting for it to be
     * visible.
     */
    @Step("Attach job specification {file}")
    public JobTitleFormPage attachSpecification(Path file) {
        driver.findElement(specificationInput).sendKeys(file.toString());
        return this;
    }

    /**
     * Saves and waits for the return to the Job Titles table, which happens only when the job title was stored.
     *
     * @throws IllegalStateException if the form stays open, e.g. because of a validation message
     */
    @Step("Save job title")
    public JobTitlesPage save() {
        click(saveButton);
        if (!waitForUrlContains(LIST_URL_FRAGMENT)) {
            throw new IllegalStateException(
                    "Job title was not saved; the form is still open at " + driver.getCurrentUrl());
        }
        return new JobTitlesPage(driver);
    }

    /**
     * Clicks Save when validation is expected to keep the form open.
     */
    @Step("Save, expecting validation errors")
    public JobTitleFormPage saveExpectingErrors() {
        click(saveButton);
        return this;
    }

    /**
     * Waits until the Job Title field shows {@code expected} and returns the message shown. The server checks whether
     * the title exists while the user types, so "Already exists" appears with a delay.
     */
    public String awaitTitleError(String expected) {
        return awaitFieldError(TITLE_LABEL, expected);
    }

    public String getDescription() {
        return getValue(descriptionInput);
    }

    public String getNote() {
        return getValue(noteInput);
    }

    /**
     * File name of the stored job specification, shown in the edit form.
     */
    public String getCurrentSpecificationName() {
        return getText(currentSpecification);
    }

    /**
     * Clicks the stored file's name, which makes the browser download it.
     */
    @Step("Download the current job specification")
    public JobTitleFormPage downloadCurrentSpecification() {
        click(currentSpecification);
        return this;
    }

    public boolean isOpen() {
        return driver.getCurrentUrl().contains(URL_FRAGMENT);
    }
}
