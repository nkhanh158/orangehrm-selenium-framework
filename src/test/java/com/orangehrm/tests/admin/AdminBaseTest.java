package com.orangehrm.tests.admin;

import com.orangehrm.data.TestDataFactory;
import com.orangehrm.flows.JobTitleFlow;
import com.orangehrm.flows.UserFlow;
import com.orangehrm.models.Employee;
import com.orangehrm.models.JobTitle;
import com.orangehrm.models.SystemUser;
import com.orangehrm.models.UserRole;
import com.orangehrm.models.UserStatus;
import com.orangehrm.tests.pim.PimBaseTest;

public abstract class AdminBaseTest extends PimBaseTest {

    /**
     * Logs in as Admin and creates an employee with one user as test setup. Deleting the employee after the test
     * also deletes the user.
     */
    protected SystemUser createUserAsAdmin(UserRole role, UserStatus status) {
        Employee employee = TestDataFactory.randomEmployee();
        createEmployeesAsAdmin(employee);
        SystemUser user = TestDataFactory.randomSystemUser(employee, role, status);
        new UserFlow(driver).createUser(user);
        return user;
    }

    /**
     * Logs in as Admin and creates the job title as test setup. It is deleted after the test.
     */
    protected JobTitle createJobTitleAsAdmin() {
        JobTitle jobTitle = TestDataFactory.randomJobTitle();
        loginAsAdmin();
        deleteJobTitleAfterTest(jobTitle.title());
        new JobTitleFlow(driver).createJobTitle(jobTitle);
        return jobTitle;
    }

    /**
     * Deletes the job title with the given title after the test, if it exists then. Registered before the job title
     * is saved, so that it is also removed when the test fails right after saving.
     */
    protected void deleteJobTitleAfterTest(String title) {
        cleanupAfterTest(() -> new JobTitleFlow(driver).deleteJobTitleIfExists(title));
    }
}
