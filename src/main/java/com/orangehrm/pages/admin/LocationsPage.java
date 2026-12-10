package com.orangehrm.pages.admin;

import com.orangehrm.base.AuthenticatedPage;
import com.orangehrm.components.DataTableComponent;
import com.orangehrm.components.DropdownComponent;
import com.orangehrm.config.ConfigReader;
import com.orangehrm.models.LocationRow;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.List;
import java.util.stream.IntStream;

/**
 * Admin > Organization > Locations: the locations table and its filters.
 */
public class LocationsPage extends AuthenticatedPage {

    private static final String PATH = "/web/index.php/admin/viewLocations";

    private final By nameFilter = inputByLabel("Name");
    private final By searchButton = By.cssSelector(".oxd-table-filter button[type='submit']");
    private final By addButton = By.xpath("//button[normalize-space()='Add']");

    private final DataTableComponent table;
    private final DropdownComponent countryFilter;

    public LocationsPage(WebDriver driver) {
        super(driver);
        this.table = new DataTableComponent(driver);
        this.countryFilter = new DropdownComponent(driver, "Country");
    }

    /**
     * Opens the page by URL. Used for setup and cleanup.
     */
    @Step("Open Admin > Organization > Locations")
    public static LocationsPage open(WebDriver driver) {
        driver.get(ConfigReader.browserBaseUrl() + PATH);
        return new LocationsPage(driver);
    }

    public DataTableComponent table() {
        return table;
    }

    @Step("Click Add")
    public LocationFormPage clickAdd() {
        click(addButton);
        return new LocationFormPage(driver);
    }

    @Step("Filter by name '{name}'")
    public LocationsPage filterByName(String name) {
        type(nameFilter, name);
        return this;
    }

    /**
     * Selects the country in a list of about 240 options. The option is clicked where it is, far below the visible
     * part of the list for most countries: WebDriver scrolls an element into view before clicking it.
     */
    @Step("Filter by country {country}")
    public LocationsPage filterByCountry(String country) {
        countryFilter.select(country);
        return this;
    }

    /**
     * Applies the current filters and waits for the table to reload.
     */
    @Step("Search")
    public LocationsPage clickSearch() {
        table.reloadAfter(() -> click(searchButton));
        return this;
    }

    /**
     * Rows on the current page of the table.
     */
    public List<LocationRow> getLocations() {
        table.getRowCount();
        List<String> names = table.getColumnValues("Name");
        List<String> cities = table.getColumnValues("City");
        List<String> countries = table.getColumnValues("Country");
        List<String> phones = table.getColumnValues("Phone");
        List<String> employees = table.getColumnValues("Number of Employees");
        return IntStream.range(0, names.size())
                .mapToObj(i -> new LocationRow(names.get(i), cities.get(i), countries.get(i), phones.get(i),
                        employees.get(i)))
                .toList();
    }

    /**
     * Deletes the location in the row with the given name and waits for the table to reload.
     *
     * @return the confirmation toast message, read before the toast disappears
     */
    @Step("Delete location '{name}' from its row")
    public String deleteLocation(String name) {
        return table.reloadAfter(() -> {
            table.clickDeleteInRow(name).confirm();
            return toast().getMessage();
        });
    }
}
