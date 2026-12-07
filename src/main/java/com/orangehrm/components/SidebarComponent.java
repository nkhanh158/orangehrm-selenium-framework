package com.orangehrm.components;

import com.orangehrm.base.BasePage;
import com.orangehrm.pages.pim.EmployeeListPage;
import com.orangehrm.pages.pim.PersonalDetailsPage;
import com.orangehrm.utils.XPathUtils;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.List;

/**
 * Side menu shared by every page after login. All menu locators live here.
 * <p>
 * The menu can be collapsed to a narrow bar that shows only the item icons. The icons are inline SVG elements, which
 * belong to the SVG namespace: XPath {@code //svg} does not match them, {@code //*[local-name()='svg']} does.
 */
public class SidebarComponent extends BasePage {

    private final By panel = By.cssSelector(".oxd-sidepanel");
    private final By toggleButton = By.cssSelector(".oxd-main-menu-button");
    private final By searchInput = By.cssSelector(".oxd-main-menu-search input");
    private final By menuItemNames = By.cssSelector(".oxd-main-menu-item--name");

    public SidebarComponent(WebDriver driver) {
        super(driver);
    }

    public EmployeeListPage goToPim() {
        openMenu("PIM");
        return new EmployeeListPage(driver);
    }

    /**
     * Opens the logged-in user's own Personal Details.
     */
    public PersonalDetailsPage goToMyInfo() {
        openMenu("My Info");
        return new PersonalDetailsPage(driver);
    }

    @Step("Search menu for '{text}'")
    public SidebarComponent search(String text) {
        type(searchInput, text);
        return this;
    }

    public List<String> getMenuItems() {
        waitForVisible(searchInput);
        return getTexts(menuItemNames);
    }

    /**
     * Collapses the menu to its icons and waits until the item names are hidden.
     */
    @Step("Collapse the side menu")
    public SidebarComponent collapse() {
        click(toggleButton);
        wait.until(driver -> isCollapsed());
        return this;
    }

    public boolean isCollapsed() {
        String classes = waitForVisible(panel).getDomAttribute("class");
        return classes != null && List.of(classes.split("\\s+")).contains("toggled")
                && driver.findElements(menuItemNames).stream().noneMatch(name -> name.isDisplayed());
    }

    /**
     * Clicks the icon of a menu item. Works while the menu is collapsed, when the icon is all that is shown. The item
     * is found by its name, which stays in the page while hidden.
     */
    @Step("Click the icon of menu {name}")
    public void clickMenuIcon(String name) {
        click(By.xpath(menuItem(name) + "//*[local-name()='svg']"));
    }

    @Step("Open menu {name}")
    private void openMenu(String name) {
        click(By.xpath(menuItem(name)));
    }

    private static String menuItem(String name) {
        return "//a[contains(@class,'oxd-main-menu-item')][.//span[normalize-space()=" + XPathUtils.literal(name) + "]]";
    }
}
