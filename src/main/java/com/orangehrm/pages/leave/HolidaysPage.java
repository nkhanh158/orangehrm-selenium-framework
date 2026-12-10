package com.orangehrm.pages.leave;

import com.orangehrm.base.AuthenticatedPage;
import com.orangehrm.components.DataTableComponent;
import com.orangehrm.components.DatePickerComponent;
import com.orangehrm.config.ConfigReader;
import com.orangehrm.models.LeavePeriod;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Leave > Configure > Holidays. Only an Admin may open it. The date filter starts at the current leave period.
 */
public class HolidaysPage extends AuthenticatedPage {

    private static final String PATH = "/web/index.php/leave/viewHolidayList";

    private final By searchButton = By.cssSelector(".oxd-table-filter button[type='submit']");

    private final DatePickerComponent fromDate;
    private final DatePickerComponent toDate;
    private final DataTableComponent table;

    public HolidaysPage(WebDriver driver) {
        super(driver);
        this.fromDate = new DatePickerComponent(driver, "From");
        this.toDate = new DatePickerComponent(driver, "To");
        this.table = new DataTableComponent(driver);
    }

    @Step("Open Leave > Configure > Holidays")
    public static HolidaysPage open(WebDriver driver) {
        driver.get(ConfigReader.browserBaseUrl() + PATH);
        return new HolidaysPage(driver);
    }

    /**
     * The current leave period, which the date filter shows until it is changed. The filter is filled in after the
     * page has asked the server for the period, so this waits until both dates are there.
     */
    public LeavePeriod getCurrentLeavePeriod() {
        wait.until(driver -> fromDate.get() != null && toDate.get() != null);
        return new LeavePeriod(fromDate.get(), toDate.get());
    }

    public DateTimeFormatter dateFormat() {
        return fromDate.dateFormat();
    }

    /**
     * Dates of the holidays from {@code from} to {@code to}, both included. A recurring holiday is listed once for
     * every year in the range.
     *
     * @throws IllegalStateException if the holidays do not fit on one page of the table
     */
    @Step("Search holidays from {from} to {to}")
    public List<LocalDate> getHolidays(LocalDate from, LocalDate to) {
        getCurrentLeavePeriod();
        fromDate.set(from);
        toDate.set(to);
        table.reloadAfter(() -> click(searchButton));
        if (table.getRowCount() < table.getTotalRecords()) {
            throw new IllegalStateException("More holidays than one page shows: " + table.getTotalRecords());
        }
        DateTimeFormatter format = dateFormat();
        return table.getColumnValues("Date").stream().map(date -> LocalDate.parse(date, format)).toList();
    }
}
