package com.orangehrm.flows;

import com.orangehrm.models.SystemUser;
import com.orangehrm.pages.admin.SystemUsersPage;
import io.qameta.allure.Step;
import org.openqa.selenium.WebDriver;

/**
 * System user operations used for test setup, where the individual UI steps are not what the test verifies.
 * Users need no cleanup of their own: deleting an employee also deletes the employee's users.
 */
public class UserFlow {

    private final WebDriver driver;

    public UserFlow(WebDriver driver) {
        this.driver = driver;
    }

    @Step("Create user '{user.login.username}' ({user.role}, {user.status})")
    public SystemUsersPage createUser(SystemUser user) {
        return SystemUsersPage.open(driver)
                .clickAdd()
                .enterUser(user)
                .save();
    }
}
