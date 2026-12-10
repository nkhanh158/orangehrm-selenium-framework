package com.orangehrm.pages.admin;

import com.orangehrm.base.AuthenticatedPage;
import com.orangehrm.components.DataTableComponent;
import com.orangehrm.config.ConfigReader;
import com.orangehrm.models.JobTitleRow;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * Admin > Job > Job Titles: every job title in one table, sorted by title, without filters.
 */
public class JobTitlesPage extends AuthenticatedPage {

    private static final String PATH = "/web/index.php/admin/viewJobTitleList";

    private final By addButton = By.xpath("//button[normalize-space()='Add']");
    // text()[...] matches the header's own text; the hidden sort menu inside it adds "AscendingDescending".
    private final By titleColumnHeader = By.xpath("//div[@role='columnheader'][text()[normalize-space()='Job Titles']]");

    private final DataTableComponent table;

    public JobTitlesPage(WebDriver driver) {
        super(driver);
        this.table = new DataTableComponent(driver);
    }

    /**
     * Opens the page by URL. Used for setup and cleanup.
     */
    @Step("Open Admin > Job > Job Titles")
    public static JobTitlesPage open(WebDriver driver) {
        driver.get(ConfigReader.browserBaseUrl() + PATH);
        return new JobTitlesPage(driver);
    }

    /**
     * True once the browser is on the Job Titles page and its table is shown.
     */
    public boolean isLoaded() {
        return waitForUrlContains(PATH) && isDisplayed(titleColumnHeader);
    }

    public DataTableComponent table() {
        return table;
    }

    @Step("Click Add")
    public JobTitleFormPage clickAdd() {
        click(addButton);
        return new JobTitleFormPage(driver);
    }

    /**
     * The row of the job title, if the current page of the table has one. Other people may add job titles to a
     * shared environment at the same time, so tests look for their own rows rather than compare the whole table.
     */
    public Optional<JobTitleRow> findJobTitle(String title) {
        return getJobTitles().stream().filter(row -> row.title().equals(title)).findFirst();
    }

    /**
     * Rows on the current page of the table.
     */
    public List<JobTitleRow> getJobTitles() {
        table.getRowCount();
        List<String> titles = table.getColumnValues("Job Titles");
        List<String> descriptions = table.getColumnValues("Job Description");
        return IntStream.range(0, titles.size())
                .mapToObj(i -> new JobTitleRow(titles.get(i), descriptions.get(i)))
                .toList();
    }

    @Step("Edit job title '{title}'")
    public JobTitleFormPage editJobTitle(String title) {
        table.clickEditInRow(title);
        return new JobTitleFormPage(driver).waitUntilJobTitleLoaded();
    }

    /**
     * Deletes the job title in the row with the given title and waits for the table to reload.
     *
     * @return the confirmation toast message, read before the toast disappears
     */
    @Step("Delete job title '{title}' from its row")
    public String deleteJobTitle(String title) {
        return table.reloadAfter(() -> {
            table.clickDeleteInRow(title).confirm();
            return toast().getMessage();
        });
    }
}
