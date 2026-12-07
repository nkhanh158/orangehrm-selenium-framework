package com.orangehrm.pages.pim;

import com.orangehrm.base.AuthenticatedPage;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Contact Details tab of an employee, also reached through My Info. The email addresses are checked only when the form
 * is saved; after that, every change is checked as it is typed.
 */
public class ContactDetailsPage extends AuthenticatedPage {

    public static final String WORK_EMAIL = "Work Email";

    private static final String URL_FRAGMENT = "/pim/contactDetails";

    private final By workEmailInput = inputByLabel(WORK_EMAIL);
    private final By saveButton = By.cssSelector("form button[type='submit']");

    public ContactDetailsPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Reloads the page, which discards unsaved input and validation messages, and waits until the stored details are
     * shown.
     */
    @Step("Reload Contact Details")
    public ContactDetailsPage reload() {
        driver.navigate().refresh();
        return waitUntilLoaded();
    }

    ContactDetailsPage waitUntilLoaded() {
        waitForUrlContains(URL_FRAGMENT);
        waitForVisible(workEmailInput);
        waitForSpinnerToDisappear();
        return this;
    }

    @Step("Enter Work Email '{email}'")
    public ContactDetailsPage enterWorkEmail(String email) {
        type(workEmailInput, email);
        return this;
    }

    public String getWorkEmail() {
        return getValue(workEmailInput);
    }

    /**
     * Clicks Save when validation is expected to stop the form from being saved.
     */
    @Step("Save, expecting validation errors")
    public ContactDetailsPage saveExpectingErrors() {
        click(saveButton);
        return this;
    }

    /**
     * Waits until the field with the given label shows {@code expected} and returns the message shown, which is empty
     * if the field shows none.
     */
    public String awaitError(String label, String expected) {
        return awaitFieldError(label, expected);
    }

    public boolean isOpen() {
        return driver.getCurrentUrl().contains(URL_FRAGMENT);
    }
}
