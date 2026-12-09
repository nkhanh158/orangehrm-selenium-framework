package com.orangehrm.flows;

import com.orangehrm.models.Employee;
import com.orangehrm.pages.pim.EmployeeListPage;
import com.orangehrm.pages.pim.PersonalDetailsPage;
import io.qameta.allure.Step;
import org.openqa.selenium.WebDriver;

/**
 * Business-level employee operations composed of several page steps, for tests where creating the employee through
 * the UI is part of what they verify. Other tests create their employees through the API.
 */
public class EmployeeFlow {

    private final WebDriver driver;

    public EmployeeFlow(WebDriver driver) {
        this.driver = driver;
    }

    @Step("Create employee {employee.employeeId}")
    public PersonalDetailsPage createEmployee(Employee employee) {
        PersonalDetailsPage details = EmployeeListPage.open(driver)
                .clickAdd()
                .addEmployee(employee);
        details.getEmployee();
        return details;
    }
}
