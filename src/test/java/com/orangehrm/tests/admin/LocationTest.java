package com.orangehrm.tests.admin;

import com.orangehrm.data.TestDataFactory;
import com.orangehrm.flows.LocationFlow;
import com.orangehrm.models.Location;
import com.orangehrm.models.LocationRow;
import com.orangehrm.pages.admin.LocationsPage;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

@Feature("Administration")
@Story("Locations")
public class LocationTest extends AdminBaseTest {

    // Far down the list of about 240 countries, so selecting it needs the list to scroll.
    private static final String COUNTRY = "Viet Nam";
    private static final String OTHER_COUNTRY = "Canada";

    /**
     * Other people may add locations in the same country on the shared demo, so the country filter is checked by
     * the country of every row and the presence of the test's own row, not by the number of rows.
     */
    @Test(groups = "regression", description = "LOC-01: Add a location and filter the locations by country")
    public void shouldListLocationUnderItsCountryOnly() {
        Location location = TestDataFactory.randomLocation(COUNTRY);
        loginAsAdmin();
        cleanupAfterTest(() -> new LocationFlow(driver).deleteLocationIfExists(location.name()));

        LocationsPage locations = LocationsPage.open(driver)
                .clickAdd()
                .enterLocation(location)
                .save();

        List<LocationRow> inCountry = locations.filterByCountry(COUNTRY).clickSearch().getLocations();
        assertTrue(inCountry.contains(location.toRow()), "The new location should be listed: " + inCountry);
        assertTrue(inCountry.stream().allMatch(row -> row.country().equals(COUNTRY)),
                "Every listed location should be in " + COUNTRY + ": " + inCountry);

        locations.filterByName(location.name()).filterByCountry(OTHER_COUNTRY).clickSearch();
        assertEquals(locations.getLocations(), List.of(), "The location should not be listed under " + OTHER_COUNTRY);
    }
}
