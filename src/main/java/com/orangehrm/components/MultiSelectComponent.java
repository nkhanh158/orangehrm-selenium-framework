package com.orangehrm.components;

import com.orangehrm.base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.List;

/**
 * OrangeHRM select box that takes several options, identified by its field label, e.g. "Show Leave with Status".
 * Each selected option is shown as a chip with a clear icon below the box.
 */
public class MultiSelectComponent extends BasePage {

    private final By box;
    private final By chips;
    private final By clearIcons;

    public MultiSelectComponent(WebDriver driver, String label) {
        super(driver);
        String group = fieldGroup(label);
        this.box = By.xpath(group + "//div[contains(@class,'oxd-select-text-input')]");
        this.chips = By.xpath(group + "//span[contains(@class,'oxd-chip')]");
        this.clearIcons = By.xpath(group + "//span[contains(@class,'oxd-chip')]//i[contains(@class,'--clear')]");
    }

    /**
     * Replaces the selection with the given options: clears every chip, then selects the options in order.
     */
    public void selectOnly(List<String> options) {
        log.debug("Select only {}", options);
        waitForVisible(box);
        while (!driver.findElements(clearIcons).isEmpty()) {
            int before = driver.findElements(chips).size();
            click(clearIcons);
            wait.until(driver -> driver.findElements(chips).size() < before);
        }
        for (String option : options) {
            selectCustomDropdown(box, option);
        }
    }

    public List<String> getSelected() {
        waitForVisible(box);
        return driver.findElements(chips).stream().map(chip -> chip.getText().trim()).toList();
    }
}
