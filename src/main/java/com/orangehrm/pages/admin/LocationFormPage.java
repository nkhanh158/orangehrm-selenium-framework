package com.orangehrm.pages.admin;

import com.orangehrm.base.AuthenticatedPage;
import com.orangehrm.components.DropdownComponent;
import com.orangehrm.models.Location;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Add Location form in Admin > Organization > Locations.
 */
public class LocationFormPage extends AuthenticatedPage {

    private static final String LIST_URL_FRAGMENT = "/admin/viewLocations";

    private final By nameInput = inputByLabel("Name");
    private final By cityInput = inputByLabel("City");
    private final By saveButton = By.cssSelector("button[type='submit']");

    private final DropdownComponent country;

    public LocationFormPage(WebDriver driver) {
        super(driver);
        this.country = new DropdownComponent(driver, "Country");
    }

    @Step("Enter location '{location.name}' in {location.city}, {location.country}")
    public LocationFormPage enterLocation(Location location) {
        type(nameInput, location.name());
        type(cityInput, location.city());
        country.select(location.country());
        return this;
    }

    /**
     * Saves and waits for the return to the Locations table, which happens only when the location was stored.
     *
     * @throws IllegalStateException if the form shows a validation message instead
     * @throws org.openqa.selenium.TimeoutException if saving does not finish within the timeout
     */
    @Step("Save location")
    public LocationsPage save() {
        click(saveButton);
        waitUntilSaved(LIST_URL_FRAGMENT, "Location");
        return new LocationsPage(driver);
    }
}
