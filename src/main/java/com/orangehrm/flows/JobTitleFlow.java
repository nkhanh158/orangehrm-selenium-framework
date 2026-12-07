package com.orangehrm.flows;

import com.orangehrm.models.JobTitle;
import com.orangehrm.pages.admin.JobTitlesPage;
import io.qameta.allure.Step;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;

/**
 * Job title operations used for test setup and cleanup, where the individual UI steps are not what the test verifies.
 */
public class JobTitleFlow {

    private static final Logger LOG = LogManager.getLogger(JobTitleFlow.class);

    private final WebDriver driver;

    public JobTitleFlow(WebDriver driver) {
        this.driver = driver;
    }

    @Step("Create job title '{jobTitle.title}'")
    public JobTitlesPage createJobTitle(JobTitle jobTitle) {
        return JobTitlesPage.open(driver)
                .clickAdd()
                .enterJobTitle(jobTitle)
                .save();
    }

    /**
     * Deletes the job title if it exists. Safe to call when the job title was never created or already deleted.
     */
    @Step("Delete job title '{title}' if it exists")
    public void deleteJobTitleIfExists(String title) {
        JobTitlesPage page = JobTitlesPage.open(driver);
        if (page.findJobTitle(title).isPresent()) {
            page.deleteJobTitle(title);
        } else {
            LOG.info("Job title '{}' not found, nothing to delete", title);
        }
    }
}
