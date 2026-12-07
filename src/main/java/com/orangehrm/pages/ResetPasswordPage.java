package com.orangehrm.pages;

import com.orangehrm.base.BasePage;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * The page a reset link opens, where the user sets a new password.
 */
public class ResetPasswordPage extends BasePage {

    private static final String URL_FRAGMENT = "/auth/resetPassword/resetCode/";

    private final By title = By.cssSelector(".orangehrm-card-container h6");
    private final By usernameInput = By.name("username");

    public ResetPasswordPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Opens a reset link. The link is not part of the step name: it allows anyone to set a new password.
     */
    @Step("Open the reset link from the email")
    public static ResetPasswordPage open(WebDriver driver, String resetLink) {
        driver.get(resetLink);
        return new ResetPasswordPage(driver);
    }

    public boolean isLoaded() {
        return waitForUrlContains(URL_FRAGMENT) && isDisplayed(usernameInput);
    }

    public String getTitle() {
        return getText(title);
    }

    /**
     * The read-only username, filled in by the page from the reset code.
     */
    public String getUsername() {
        wait.until(driver -> !getValue(usernameInput).isEmpty());
        return getValue(usernameInput);
    }
}
