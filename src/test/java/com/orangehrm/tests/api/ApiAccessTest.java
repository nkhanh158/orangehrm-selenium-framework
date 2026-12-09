package com.orangehrm.tests.api;

import com.orangehrm.api.ApiClient;
import com.orangehrm.api.AuthApi;
import com.orangehrm.api.EmployeeApi;
import com.orangehrm.api.UserApi;
import com.orangehrm.base.ApiBaseTest;
import com.orangehrm.data.TestDataFactory;
import com.orangehrm.models.Employee;
import com.orangehrm.models.SystemUser;
import com.orangehrm.models.UserRole;
import com.orangehrm.models.UserStatus;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;

@Feature("API")
@Story("Access")
public class ApiAccessTest extends ApiBaseTest {

    /**
     * For an employee it may not see, the API answers as for one that does not exist, so it does not tell which
     * employees exist.
     */
    @Test(groups = {"api", "regression"}, description = "API-07: An ESS user reads only its own employee record")
    public void shouldLetEssUserReadOnlyOwnRecord() {
        Employee employee = TestDataFactory.randomEmployee();
        SystemUser user = TestDataFactory.randomSystemUser(employee, UserRole.ESS, UserStatus.ENABLED);
        int own = createEmployee(employee);
        int other = createEmployee(TestDataFactory.randomEmployee());
        new UserApi(adminApi()).create(user, own);

        ApiClient ess = AuthApi.login(user.username(), user.password());

        ess.get(EmployeeApi.EMPLOYEES + "/" + own + "/personal-details")
                .then()
                .statusCode(200)
                .body("data.employeeId", equalTo(employee.employeeId()));
        ess.get(EmployeeApi.EMPLOYEES + "/" + other + "/personal-details")
                .then()
                .statusCode(422)
                .body("error.data.invalidParamKeys", contains("empNumber"));
        ess.get(UserApi.USERS)
                .then()
                .statusCode(403)
                .body("error.message", equalTo("Unauthorized"));
    }
}
