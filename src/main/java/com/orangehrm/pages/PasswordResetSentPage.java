package com.orangehrm.pages;

import com.orangehrm.base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Confirmation shown after a password reset was requested.
 */
public class PasswordResetSentPage extends BasePage {

    private static final String URL_FRAGMENT = "/auth/sendPasswordReset";

    private final By title = By.cssSelector(".orangehrm-forgot-password-title");

    public PasswordResetSentPage(WebDriver driver) {
        super(driver);
    }

    public boolean isLoaded() {
        return waitForUrlContains(URL_FRAGMENT) && isDisplayed(title);
    }

    public String getTitle() {
        return getText(title);
    }
}
