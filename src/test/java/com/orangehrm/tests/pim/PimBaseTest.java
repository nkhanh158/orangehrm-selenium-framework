package com.orangehrm.tests.pim;

import com.orangehrm.base.BaseTest;
import com.orangehrm.models.Employee;

public abstract class PimBaseTest extends BaseTest {

    /**
     * Creates the employees through the API as test setup and logs in as Admin in the browser. Each employee is
     * deleted after the test, also when the test fails or setup stops halfway.
     */
    protected void createEmployeesAsAdmin(Employee... employees) {
        for (Employee employee : employees) {
            createEmployee(employee);
        }
        loginAsAdmin();
    }
}
