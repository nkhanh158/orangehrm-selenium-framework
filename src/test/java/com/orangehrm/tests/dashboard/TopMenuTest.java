package com.orangehrm.tests.dashboard;

import com.orangehrm.base.BaseTest;
import com.orangehrm.pages.admin.JobTitlesPage;
import com.orangehrm.pages.admin.SystemUsersPage;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

@Feature("Navigation")
@Story("Top menu")
public class TopMenuTest extends BaseTest {

    /**
     * The submenu opens on a click; hovering over the tab does not open it in this version of OrangeHRM.
     */
    @Test(groups = "regression", description = "UI-01: Open a page from a submenu of the Admin top menu")
    public void shouldOpenJobTitlesFromJobSubmenu() {
        loginAsAdmin();
        SystemUsersPage admin = SystemUsersPage.open(driver());

        List<String> jobItems = admin.topMenu().openSubmenu("Job");
        assertEquals(jobItems, List.of("Job Titles", "Pay Grades", "Employment Status", "Job Categories", "Work Shifts"));

        admin.topMenu().selectItem("Job Titles");
        JobTitlesPage jobTitles = new JobTitlesPage(driver());
        assertTrue(jobTitles.isLoaded(), "Job Titles should open");
        assertEquals(jobTitles.header().getBreadcrumb(), List.of("Admin", "Job"));
    }
}
