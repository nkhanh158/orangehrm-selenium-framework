package com.orangehrm.base;

import com.orangehrm.config.ConfigReader;
import com.orangehrm.utils.WaitUtils;
import com.orangehrm.utils.XPathUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.function.Function;

/**
 * Common UI actions. Every action waits explicitly for the element state it needs;
 * implicit waits are never used.
 */
public abstract class BasePage {

    private static final By LOADERS = By.cssSelector(".oxd-loading-spinner, .oxd-form-loader");
    private static final By VALIDATION_ERRORS = By.cssSelector(".oxd-input-field-error-message");
    // OrangeHRM checks some fields, such as email addresses, half a second after their last change.
    private static final Duration RECHECK_INTERVAL = Duration.ofSeconds(1);

    // Named after the concrete page or component, e.g. "LoginPage".
    protected final Logger log = LogManager.getLogger(getClass());
    protected final WebDriver driver;
    protected final WebDriverWait wait;

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(ConfigReader.timeoutSeconds()));
    }

    protected WebElement waitForVisible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected void click(By locator) {
        log.debug("Click {}", locator);
        waitForSpinnerToDisappear();
        wait.until(WaitUtils.clickSucceeds(locator));
    }

    /**
     * Replaces the field value. Select-all + delete is used instead of {@link WebElement#clear()}
     * because clear() does not trigger the input events Vue listens to.
     * The value is not logged because it may be a password.
     */
    protected void type(By locator, String text) {
        log.debug("Type into {}", locator);
        waitForSpinnerToDisappear();
        WebElement element = waitForVisible(locator);
        element.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.DELETE);
        element.sendKeys(text);
    }

    protected String getText(By locator) {
        return wait.until(driver -> {
            try {
                WebElement element = driver.findElement(locator);
                return element.isDisplayed() ? element.getText().trim() : null;
            } catch (StaleElementReferenceException e) {
                return null;
            }
        });
    }

    protected List<String> getTexts(By locator) {
        return wait.until(WaitUtils.textsOf(locator));
    }

    protected String getAttribute(By locator, String attribute) {
        return waitForVisible(locator).getDomAttribute(attribute);
    }

    /**
     * Current value of an input. Uses the DOM property because the HTML attribute does not change when the user types.
     */
    protected String getValue(By locator) {
        return waitForVisible(locator).getDomProperty("value");
    }

    /**
     * Selects an option of an OrangeHRM dropdown, which is built from divs rather than a native {@code <select>}.
     */
    protected void selectCustomDropdown(By dropdown, String option) {
        click(dropdown);
        click(By.xpath("//div[@role='listbox']//div[@role='option'][normalize-space()="
                + XPathUtils.literal(option) + "]"));
    }

    /**
     * XPath of the input group (label, control and validation message) of the form field with the given label.
     * The label sits inside {@code oxd-input-group__label-wrapper}, so the class is matched as a whole token,
     * and {@code [1]} picks the closest group because groups can be nested.
     */
    protected static String fieldGroup(String label) {
        return "//label[normalize-space()=" + XPathUtils.literal(label)
                + "]/ancestor::div[" + XPathUtils.hasClass("oxd-input-group") + "][1]";
    }

    /**
     * Input that belongs to the form field with the given label, e.g. "Employee Id".
     */
    protected static By inputByLabel(String label) {
        return By.xpath(fieldGroup(label) + "//input");
    }

    /**
     * Validation message of the form field with the given label.
     */
    protected static By errorByLabel(String label) {
        return By.xpath(fieldGroup(label) + "//span[contains(@class,'oxd-input-field-error-message')]");
    }

    /**
     * Waits until the field shows {@code expected}, then returns the message shown, so that an assertion reports
     * a wrong message as it is. Needed for a message from the server, such as "Already exists": while the server
     * is being asked, the field shows no message or the message of an earlier keystroke.
     */
    protected String awaitFieldError(String label, String expected) {
        By error = errorByLabel(label);
        try {
            wait.until(driver -> expected.equals(currentText(error)));
        } catch (TimeoutException e) {
            log.debug("'{}' did not show '{}'", label, expected);
        }
        return currentText(error);
    }

    /**
     * Clicks {@code button} until the field shows {@code expected}, then returns the message shown, which is empty if
     * the field never shows it. A form ignores the click while a field is still being checked, and a check that ends
     * late can clear a message that a later keystroke showed. Each check of the message waits
     * {@link #RECHECK_INTERVAL} after a click, which is longer than the form takes to check a field.
     */
    protected String clickUntilFieldError(By button, String label, String expected) {
        By error = errorByLabel(label);
        try {
            new WebDriverWait(driver, Duration.ofSeconds(ConfigReader.timeoutSeconds()), RECHECK_INTERVAL)
                    .until(new Function<WebDriver, Boolean>() {
                        private boolean clicked;

                        @Override
                        public Boolean apply(WebDriver driver) {
                            if (clicked && expected.equals(currentText(error))) {
                                return true;
                            }
                            click(button);
                            clicked = true;
                            return false;
                        }
                    });
        } catch (TimeoutException e) {
            log.debug("'{}' did not show '{}'", label, expected);
        }
        return currentText(error);
    }

    /**
     * Text of the first matching element right now, or an empty string if there is none. Does not wait.
     */
    private String currentText(By locator) {
        try {
            return driver.findElements(locator).stream()
                    .findFirst()
                    .map(element -> element.getText().trim())
                    .orElse("");
        } catch (StaleElementReferenceException e) {
            return "";
        }
    }

    protected boolean isDisplayed(By locator) {
        try {
            waitForVisible(locator);
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    protected boolean isNotDisplayed(By locator) {
        try {
            return wait.until(WaitUtils.noVisibleElements(locator));
        } catch (TimeoutException e) {
            return false;
        }
    }

    protected boolean waitForUrlContains(String fragment) {
        try {
            return wait.until(ExpectedConditions.urlContains(fragment));
        } catch (TimeoutException e) {
            return false;
        }
    }

    /**
     * Waits until saving a form has led to the page with {@code urlFragment}, which happens only when the record was
     * stored. A validation message seen while waiting proves nothing: a form keeps the message of an earlier keystroke
     * while the server checks the value, e.g. whether a username is taken. So the reason is decided at the timeout.
     *
     * @param record what is saved, for the error message, e.g. "Location"
     * @throws IllegalStateException if the form still shows a validation message at the timeout, e.g. because of wrong
     *                               test data
     * @throws TimeoutException      if saving did not finish within the timeout without a validation message, e.g.
     *                               because the server is slow. That counts as a failure of the environment, so the
     *                               test is retried.
     */
    protected void waitUntilSaved(String urlFragment, String record) {
        if (waitForUrlContains(urlFragment)) {
            return;
        }
        List<String> errors = driver.findElements(VALIDATION_ERRORS).stream()
                .filter(WebElement::isDisplayed)
                .map(element -> element.getText().trim())
                .toList();
        if (!errors.isEmpty()) {
            throw new IllegalStateException(record + " was not saved: " + errors);
        }
        throw new TimeoutException(record + " was not saved within " + ConfigReader.timeoutSeconds()
                + " s; the browser is still at " + driver.getCurrentUrl());
    }

    protected void waitForSpinnerToDisappear() {
        wait.until(WaitUtils.noVisibleElements(LOADERS));
    }

    protected void scrollIntoView(By locator) {
        WebElement element = wait.until(ExpectedConditions.presenceOfElementLocated(locator));
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});", element);
    }
}
