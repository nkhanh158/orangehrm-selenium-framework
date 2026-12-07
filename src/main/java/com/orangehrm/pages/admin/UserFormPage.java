package com.orangehrm.pages.admin;

import com.orangehrm.base.AuthenticatedPage;
import com.orangehrm.components.AutocompleteComponent;
import com.orangehrm.components.DropdownComponent;
import com.orangehrm.models.SystemUser;
import com.orangehrm.models.UserRole;
import com.orangehrm.models.UserStatus;
import io.qameta.allure.Allure;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;

/**
 * Add User and Edit User form in Admin > User Management. Both use the same fields; editing shows a
 * "Change Password ?" checkbox instead of the password fields.
 */
public class UserFormPage extends AuthenticatedPage {

    private static final String URL_FRAGMENT = "/admin/saveSystemUser";
    private static final String LIST_URL_FRAGMENT = "/admin/viewSystemUsers";

    /**
     * Fields that show their own validation message, by label.
     */
    public enum Field {
        USER_ROLE("User Role"),
        EMPLOYEE_NAME("Employee Name"),
        STATUS("Status"),
        USERNAME("Username"),
        PASSWORD("Password"),
        CONFIRM_PASSWORD("Confirm Password");

        private final String label;

        Field(String label) {
            this.label = label;
        }

        private By error() {
            return By.xpath(fieldGroup(label) + "//span[contains(@class,'oxd-input-field-error-message')]");
        }
    }

    private final By usernameInput = inputByLabel("Username");
    private final By passwordInput = inputByLabel("Password");
    private final By confirmPasswordInput = inputByLabel("Confirm Password");
    private final By saveButton = By.cssSelector("button[type='submit']");

    private final DropdownComponent role;
    private final DropdownComponent status;
    private final AutocompleteComponent employeeName;

    public UserFormPage(WebDriver driver) {
        super(driver);
        this.role = new DropdownComponent(driver, "User Role");
        this.status = new DropdownComponent(driver, "Status");
        this.employeeName = new AutocompleteComponent(driver, inputByLabel("Employee Name"));
    }

    /**
     * Waits until the edit form shows the stored user. Values typed earlier would be overwritten when the
     * user's data arrives from the server.
     */
    UserFormPage waitUntilUserLoaded() {
        waitForUrlContains(URL_FRAGMENT + "/");
        wait.until(driver -> !getValue(usernameInput).isEmpty());
        return this;
    }

    @Step("Enter user '{user.login.username}': {user.role}, {user.status}, employee {user.employee.lastName}")
    public UserFormPage enterUser(SystemUser user) {
        selectRole(user.role());
        employeeName.type(user.employee().lastName()).select(user.employee().fullName());
        selectStatus(user.status());
        enterUsername(user.username());
        enterPasswords(user.password(), user.password());
        return this;
    }

    @Step("Select User Role {userRole}")
    public UserFormPage selectRole(UserRole userRole) {
        role.select(userRole.label());
        return this;
    }

    @Step("Select Status {userStatus}")
    public UserFormPage selectStatus(UserStatus userStatus) {
        status.select(userStatus.label());
        return this;
    }

    @Step("Enter username '{username}'")
    public UserFormPage enterUsername(String username) {
        type(usernameInput, username);
        return this;
    }

    /**
     * Reported with {@link Allure#step} rather than {@code @Step}, which would store the passwords in the results.
     */
    public UserFormPage enterPasswords(String password, String confirmation) {
        Allure.step("Enter password and confirmation", () -> {
            type(passwordInput, password);
            type(confirmPasswordInput, confirmation);
        });
        return this;
    }

    /**
     * Saves and waits for the return to the users table, which happens only when the user was stored.
     *
     * @throws IllegalStateException if the form stays open, e.g. because of a validation message
     */
    @Step("Save user")
    public SystemUsersPage save() {
        click(saveButton);
        if (!waitForUrlContains(LIST_URL_FRAGMENT)) {
            throw new IllegalStateException("User was not saved; the form is still open at " + driver.getCurrentUrl());
        }
        return new SystemUsersPage(driver);
    }

    /**
     * Clicks Save when validation is expected to keep the form open.
     */
    @Step("Save, expecting validation errors")
    public UserFormPage saveExpectingErrors() {
        click(saveButton);
        return this;
    }

    /**
     * Waits for a validation message of the field and returns it. For a message checked by the client only.
     */
    public String getError(Field field) {
        return getText(field.error());
    }

    /**
     * Waits until the field shows {@code expected}, then returns the message shown, so that an assertion reports
     * a wrong message as it is. Needed for a message from the server, such as "Already exists" for a username:
     * while the server is being asked, the field keeps the message of an earlier keystroke, e.g.
     * "Should be at least 5 characters".
     */
    public String awaitError(Field field, String expected) {
        try {
            wait.until(driver -> expected.equals(currentError(field)));
        } catch (TimeoutException e) {
            log.debug("'{}' did not show '{}'", field.label, expected);
        }
        return currentError(field);
    }

    private String currentError(Field field) {
        return driver.findElements(field.error()).stream()
                .findFirst()
                .map(element -> element.getText().trim())
                .orElse("");
    }

    public boolean isOpen() {
        return driver.getCurrentUrl().contains(URL_FRAGMENT);
    }
}
