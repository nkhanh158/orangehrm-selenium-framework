package com.orangehrm.pages.pim;

import com.orangehrm.base.AuthenticatedPage;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Contact Details tab of an employee, also reached through My Info. The email addresses are checked as they are typed
 * and when the form is saved. Right after the page loads, it checks the stored addresses for about half a second: Save
 * does nothing in that time, and the result of that check clears a message shown while typing.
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
     * Clicks Save until the field with the given label shows {@code expected}, and returns the message shown, which is
     * empty if the field never shows it. The form is not saved while the message is shown.
     */
    @Step("Save, expecting '{expected}' under {label}")
    public String saveExpectingError(String label, String expected) {
        return clickUntilFieldError(saveButton, label, expected);
    }

    public boolean isOpen() {
        return driver.getCurrentUrl().contains(URL_FRAGMENT);
    }
}
