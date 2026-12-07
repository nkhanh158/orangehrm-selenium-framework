package com.orangehrm.components;

import com.orangehrm.base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.List;

/**
 * Notification shown in the bottom-left corner after an action. It disappears after a few seconds,
 * so it must be read right after the action that triggers it.
 */
public class ToastComponent extends BasePage {

    // Info toasts are left out: a table shows "No Records Found" as one whenever a search finds nothing, e.g. right
    // after the last pending leave was approved, and it would hide the result of the action.
    private final By messages = By.cssSelector(".oxd-toast:not(.oxd-toast--info) .oxd-text--toast-message");

    public ToastComponent(WebDriver driver) {
        super(driver);
    }

    /**
     * Waits for a toast that reports the result of an action (success, warning or error) and returns the text of the
     * most recent one.
     */
    public String getMessage() {
        wait.until(ExpectedConditions.visibilityOfElementLocated(messages));
        List<String> texts = getTexts(messages);
        return texts.isEmpty() ? "" : texts.get(texts.size() - 1);
    }
}
