package com.orangehrm.components;

import com.orangehrm.base.BasePage;
import com.orangehrm.utils.XPathUtils;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.List;

/**
 * Menu bar below the header of a module, e.g. "User Management", "Job" and "Organization" in Admin. A tab with a
 * chevron opens a submenu when it is clicked; hovering over it does nothing, and the submenu is added to the page only
 * when it opens.
 */
public class TopMenuComponent extends BasePage {

    private static final String OPEN_SUBMENU = "//li[" + XPathUtils.hasClass("oxd-topbar-body-nav-tab") + " and "
            + XPathUtils.hasClass("--active") + "]//ul[" + XPathUtils.hasClass("oxd-dropdown-menu") + "]";

    private final By openSubmenuItems = By.xpath(OPEN_SUBMENU + "//a");

    public TopMenuComponent(WebDriver driver) {
        super(driver);
    }

    /**
     * Opens the submenu of the tab and returns its items.
     */
    @Step("Open top menu '{tab}'")
    public List<String> openSubmenu(String tab) {
        click(By.xpath("//li[" + XPathUtils.hasClass("oxd-topbar-body-nav-tab") + "]/span[normalize-space()="
                + XPathUtils.literal(tab) + "]"));
        waitForVisible(openSubmenuItems);
        return getTexts(openSubmenuItems);
    }

    /**
     * Clicks an item of the submenu that is open.
     */
    @Step("Select '{item}'")
    public void selectItem(String item) {
        click(By.xpath(OPEN_SUBMENU + "//a[normalize-space()=" + XPathUtils.literal(item) + "]"));
    }
}
