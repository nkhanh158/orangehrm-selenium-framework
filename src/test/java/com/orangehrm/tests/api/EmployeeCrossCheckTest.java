package com.orangehrm.tests.api;

import com.orangehrm.api.ApiClient;
import com.orangehrm.api.EmployeeApi;
import com.orangehrm.data.TestDataFactory;
import com.orangehrm.models.Employee;
import com.orangehrm.models.Gender;
import com.orangehrm.models.PersonalDetails;
import com.orangehrm.pages.pim.EmployeeListPage;
import com.orangehrm.pages.pim.PersonalDetailsPage;
import com.orangehrm.tests.pim.PimBaseTest;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.util.List;

import static org.testng.Assert.assertEquals;

/**
 * What is saved on one side, the UI or the API, is what the other side shows.
 */
@Feature("API")
@Story("UI and API")
public class EmployeeCrossCheckTest extends PimBaseTest {

    private static final String NEW_MIDDLE_NAME = "Checked";
    private static final LocalDate NEW_DATE_OF_BIRTH = LocalDate.of(1985, 3, 14);
    private static final Gender NEW_GENDER = Gender.MALE;

    @Test(groups = "regression", description = "API-01: An employee created through the API is listed in the UI")
    public void shouldListEmployeeCreatedThroughTheApi() {
        Employee employee = TestDataFactory.randomEmployeeWithMiddleName();
        createEmployeesAsAdmin(employee);

        EmployeeListPage list = EmployeeListPage.open(driver()).searchByEmployeeId(employee.employeeId());

        assertEquals(list.table().getColumnValues("Id"), List.of(employee.employeeId()), "Id");
        assertEquals(list.table().getColumnValues("First (& Middle) Name"),
                List.of(employee.firstName() + " " + employee.middleName()), "First (& Middle) Name");
        assertEquals(list.table().getColumnValues("Last Name"), List.of(employee.lastName()), "Last Name");
    }

    /**
     * The API is called with the session of the browser, so it reads the data as the user who edited it.
     */
    @Test(groups = "regression", description = "API-02: Personal Details edited in the UI are returned by the API")
    public void shouldReturnPersonalDetailsEditedInTheUi() {
        int empNumber = createEmployee(TestDataFactory.randomEmployee());
        loginAsAdmin();
        PersonalDetailsPage details = PersonalDetailsPage.open(driver(), empNumber);
        PersonalDetails expected = details.getPersonalDetails()
                .withMiddleName(NEW_MIDDLE_NAME)
                .withDateOfBirth(NEW_DATE_OF_BIRTH)
                .withGender(NEW_GENDER);

        String message = details
                .enterMiddleName(NEW_MIDDLE_NAME)
                .enterDateOfBirth(NEW_DATE_OF_BIRTH)
                .selectGender(NEW_GENDER)
                .save();
        assertEquals(message, "Successfully Updated");

        assertEquals(new EmployeeApi(ApiClient.sessionOf(driver())).getPersonalDetails(empNumber), expected,
                "The API should return the edited fields and keep the others");
    }
}
