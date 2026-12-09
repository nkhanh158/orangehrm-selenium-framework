package com.orangehrm.flows;

import com.orangehrm.models.JobTitle;
import com.orangehrm.pages.admin.JobTitlesPage;
import io.qameta.allure.Step;
import org.openqa.selenium.WebDriver;

/**
 * Job title operations used for test setup, where the individual UI steps are not what the test verifies.
 */
public class JobTitleFlow {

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
}
