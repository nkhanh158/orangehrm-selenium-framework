package com.orangehrm.api;

import com.orangehrm.models.Employee;
import com.orangehrm.models.Gender;
import com.orangehrm.models.PersonalDetails;
import io.qameta.allure.Step;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Employees in PIM. An employee is addressed by its {@code empNumber}, a number the application assigns, not by the
 * Employee Id shown in the UI.
 */
public class EmployeeApi {

    public static final String EMPLOYEES = "/pim/employees";

    private static final Logger LOG = LogManager.getLogger(EmployeeApi.class);

    private final ApiClient api;

    public EmployeeApi(ApiClient api) {
        this.api = api;
    }

    /**
     * The fields of the Add Employee form, as the API takes them.
     */
    public static Map<String, Object> body(Employee employee) {
        return Map.of(
                "firstName", employee.firstName(),
                "middleName", employee.middleName(),
                "lastName", employee.lastName(),
                "employeeId", employee.employeeId());
    }

    /**
     * @return the {@code empNumber} of the new employee
     */
    @Step("Create employee {employee.employeeId} through the API")
    public int create(Employee employee) {
        return ApiClient.dataOf(api.post(EMPLOYEES, body(employee)), EmployeeData.class).empNumber();
    }

    @Step("Read employee {empNumber} through the API")
    public Employee get(int empNumber) {
        return ApiClient.dataOf(api.get(EMPLOYEES + "/" + empNumber), EmployeeData.class).toEmployee();
    }

    @Step("Read Personal Details of employee {empNumber} through the API")
    public PersonalDetails getPersonalDetails(int empNumber) {
        PersonalDetailsData data = ApiClient.dataOf(api.get(EMPLOYEES + "/" + empNumber + "/personal-details"),
                PersonalDetailsData.class);
        return new PersonalDetails(
                new Employee(data.firstName(), data.middleName(), data.lastName(), data.employeeId()),
                data.otherId(),
                data.nationality() == null ? null : data.nationality().name(),
                data.maritalStatus(),
                data.birthday() == null ? null : LocalDate.parse(data.birthday()),
                Gender.fromCode(data.gender()));
    }

    /**
     * The job title on the Job tab of the employee, if one is set.
     */
    @Step("Read the job title of employee {empNumber} through the API")
    public Optional<String> getJobTitle(int empNumber) {
        JobDetailsData data = ApiClient.dataOf(api.get(EMPLOYEES + "/" + empNumber + "/job-details"),
                JobDetailsData.class);
        return Optional.ofNullable(data.jobTitle()).map(JobTitle::title);
    }

    /**
     * Finds a current or past employee by the exact Employee Id. The search of the API also matches part of an id or
     * a name, so the results are checked again.
     */
    public Optional<Integer> findEmpNumber(String employeeId) {
        List<EmployeeData> found = ApiClient.listOf(api.get(EMPLOYEES, Map.of(
                "nameOrId", employeeId,
                "includeEmployees", "currentAndPast",
                "limit", 50)), EmployeeData.class);
        return found.stream()
                .filter(employee -> employee.employeeId().equals(employeeId))
                .map(EmployeeData::empNumber)
                .findFirst();
    }

    /**
     * Deletes the employee if it exists, together with its users, leave and other records. Safe to call when the
     * employee was never created or already deleted.
     */
    @Step("Delete employee {employeeId} through the API if it exists")
    public void deleteIfExists(String employeeId) {
        Optional<Integer> empNumber = findEmpNumber(employeeId);
        if (empNumber.isPresent()) {
            ApiClient.requireSuccess(api.delete(EMPLOYEES, Map.of("ids", List.of(empNumber.get()))));
        } else {
            LOG.info("Employee {} not found, nothing to delete", employeeId);
        }
    }

    record EmployeeData(int empNumber, String firstName, String middleName, String lastName, String employeeId) {

        Employee toEmployee() {
            return new Employee(firstName, middleName, lastName, employeeId);
        }
    }

    record PersonalDetailsData(String firstName, String middleName, String lastName, String employeeId,
                               String otherId, Integer gender, String maritalStatus, String birthday,
                               Nationality nationality) {
    }

    record Nationality(Integer id, String name) {
    }

    record JobDetailsData(JobTitle jobTitle) {
    }

    record JobTitle(Integer id, String title) {
    }
}
