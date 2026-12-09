package com.orangehrm.tests.admin;

import com.orangehrm.api.JobTitleApi;
import com.orangehrm.api.LocationApi;
import com.orangehrm.api.UserApi;
import com.orangehrm.data.TestDataFactory;
import com.orangehrm.flows.JobTitleFlow;
import com.orangehrm.models.Employee;
import com.orangehrm.models.JobTitle;
import com.orangehrm.models.SystemUser;
import com.orangehrm.models.UserRole;
import com.orangehrm.models.UserStatus;
import com.orangehrm.tests.pim.PimBaseTest;

public abstract class AdminBaseTest extends PimBaseTest {

    /**
     * Creates an employee with one user through the API as test setup and logs in as Admin in the browser. Deleting
     * the employee after the test also deletes the user.
     */
    protected SystemUser createUserAsAdmin(UserRole role, UserStatus status) {
        Employee employee = TestDataFactory.randomEmployee();
        SystemUser user = TestDataFactory.randomSystemUser(employee, role, status);
        createUser(user, createEmployee(employee));
        loginAsAdmin();
        return user;
    }

    /**
     * Creates a user of an employee that the test has created, through the API.
     */
    protected void createUser(SystemUser user, int empNumber) {
        new UserApi(adminApi()).create(user, empNumber);
    }

    /**
     * Logs in as Admin and creates the job title as test setup. It is deleted after the test.
     */
    protected JobTitle createJobTitleAsAdmin() {
        JobTitle jobTitle = TestDataFactory.randomJobTitle();
        loginAsAdmin();
        deleteJobTitleAfterTest(jobTitle.title());
        new JobTitleFlow(driver()).createJobTitle(jobTitle);
        return jobTitle;
    }

    /**
     * Deletes the job title with the given title after the test, if it exists then. Registered before the job title
     * is saved, so that it is also removed when the test fails right after saving.
     */
    protected void deleteJobTitleAfterTest(String title) {
        cleanupAfterTest(() -> new JobTitleApi(adminApi()).deleteIfExists(title));
    }

    /**
     * Deletes the location with the given name after the test, if it exists then.
     */
    protected void deleteLocationAfterTest(String name) {
        cleanupAfterTest(() -> new LocationApi(adminApi()).deleteIfExists(name));
    }
}
