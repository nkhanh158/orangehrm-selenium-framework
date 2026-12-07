package com.orangehrm.flows;

import com.orangehrm.pages.admin.LocationsPage;
import io.qameta.allure.Step;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;

/**
 * Location operations used for test cleanup, where the individual UI steps are not what the test verifies.
 */
public class LocationFlow {

    private static final Logger LOG = LogManager.getLogger(LocationFlow.class);

    private final WebDriver driver;

    public LocationFlow(WebDriver driver) {
        this.driver = driver;
    }

    /**
     * Deletes the location if it exists. Safe to call when the location was never created or already deleted.
     */
    @Step("Delete location '{name}' if it exists")
    public void deleteLocationIfExists(String name) {
        LocationsPage page = LocationsPage.open(driver).filterByName(name).clickSearch();
        if (page.table().hasRowWithCell(name)) {
            page.deleteLocation(name);
        } else {
            LOG.info("Location '{}' not found, nothing to delete", name);
        }
    }
}
