package com.orangehrm.tests.admin;

import com.orangehrm.data.TestDataFactory;
import com.orangehrm.flows.UserFlow;
import com.orangehrm.models.Employee;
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
}
