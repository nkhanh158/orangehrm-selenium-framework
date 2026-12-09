package com.orangehrm.tests.api;

import com.orangehrm.api.ApiClient;
import com.orangehrm.api.EmployeeApi;
import com.orangehrm.base.ApiBaseTest;
import com.orangehrm.data.TestDataFactory;
import com.orangehrm.models.Employee;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.nullValue;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * The employee endpoints of the API, called without a browser.
 */
@Feature("API")
@Story("Employees")
public class EmployeeApiTest extends ApiBaseTest {

    private static final String INVALID_PARAMETER = "Invalid Parameter";

    @Test(groups = {"api", "regression"}, description = "API-03: Create an employee and read it back")
    public void shouldReadBackTheEmployeeThatWasCreated() {
        Employee employee = TestDataFactory.randomEmployeeWithMiddleName();
        deleteEmployeeAfterTest(employee.employeeId());

        int empNumber = adminApi().post(EmployeeApi.EMPLOYEES, EmployeeApi.body(employee))
                .then()
                .statusCode(200)
                .body("data.empNumber", greaterThan(0))
                .body("data.firstName", equalTo(employee.firstName()))
                .body("data.middleName", equalTo(employee.middleName()))
                .body("data.lastName", equalTo(employee.lastName()))
                .body("data.employeeId", equalTo(employee.employeeId()))
                .extract().path("data.empNumber");

        assertEquals(new EmployeeApi(adminApi()).get(empNumber), employee, "The employee read by its empNumber");
    }

    @DataProvider
    public Object[][] requiredFields() {
        return new Object[][]{{"firstName"}, {"lastName"}};
    }

    @Test(groups = {"api", "regression"}, dataProvider = "requiredFields",
            description = "API-04: Create an employee without a required field")
    public void shouldRejectEmployeeWithoutRequiredField(String field) {
        Employee employee = TestDataFactory.randomEmployee();
        deleteEmployeeAfterTest(employee.employeeId());
        Map<String, Object> body = new HashMap<>(EmployeeApi.body(employee));
        body.remove(field);

        adminApi().post(EmployeeApi.EMPLOYEES, body)
                .then()
                .statusCode(422)
                .body("error.message", equalTo(INVALID_PARAMETER))
                .body("error.data.invalidParamKeys", contains(field));

        assertTrue(new EmployeeApi(adminApi()).findEmpNumber(employee.employeeId()).isEmpty(),
                "No employee should be saved");
    }

    @Test(groups = {"api", "regression"}, description = "API-05: Create an employee with an Employee Id in use")
    public void shouldRejectEmployeeIdInUse() {
        Employee existing = TestDataFactory.randomEmployee();
        Employee duplicate = TestDataFactory.randomEmployee(existing.lastName()).withEmployeeId(existing.employeeId());
        createEmployee(existing);

        adminApi().post(EmployeeApi.EMPLOYEES, EmployeeApi.body(duplicate))
                .then()
                .statusCode(422)
                .body("error.message", equalTo(INVALID_PARAMETER))
                .body("error.data.invalidParamKeys", contains("employeeId"));

        List<String> firstNames = adminApi().get(EmployeeApi.EMPLOYEES, Map.of("nameOrId", existing.lastName()))
                .then().statusCode(200)
                .extract().path("data.firstName");
        assertEquals(firstNames, List.of(existing.firstName()), "Only the first employee should be saved");
    }

    @Test(groups = {"api", "regression"}, description = "API-06: Call the API without logging in")
    public void shouldRefuseCallerWithoutSession() {
        ApiClient.withoutSession().get(EmployeeApi.EMPLOYEES)
                .then()
                .statusCode(401)
                .body("error.message", equalTo("Session expired"))
                .body("data", nullValue());
    }
}
