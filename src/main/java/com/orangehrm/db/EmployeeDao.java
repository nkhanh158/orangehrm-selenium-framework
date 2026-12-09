package com.orangehrm.db;

import com.orangehrm.config.DatabaseConfig;
import com.orangehrm.models.Employee;
import com.orangehrm.models.Gender;
import com.orangehrm.models.PersonalDetails;
import io.qameta.allure.Step;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Employees as stored in the table {@code hs_hr_employee}. Deleting an employee in OrangeHRM removes its row; the
 * table has no column that marks a row as deleted.
 */
public class EmployeeDao {

    private static final String PERSONAL_DETAILS = """
            SELECT e.employee_id, e.emp_firstname, e.emp_middle_name, e.emp_lastname, e.emp_other_id,
                   n.name AS nationality, e.emp_marital_status, e.emp_birthday, e.emp_gender
            FROM hs_hr_employee e
            LEFT JOIN ohrm_nationality n ON n.id = e.nation_code
            WHERE e.employee_id = ?""";
    private static final String COUNT_BY_LAST_NAME = "SELECT COUNT(*) FROM hs_hr_employee WHERE emp_lastname = ?";

    private final DbConnection db;

    public EmployeeDao(DatabaseConfig config) {
        this.db = new DbConnection(config);
    }

    /**
     * @return the employee, or empty when no row has the Employee Id
     */
    @Step("Read employee {employeeId} from the database")
    public Optional<Employee> findByEmployeeId(String employeeId) {
        return findPersonalDetails(employeeId).map(PersonalDetails::employee);
    }

    /**
     * @return the Personal Details of the employee, or empty when no row has the Employee Id
     * @throws IllegalStateException if several employees have the Employee Id, which the application prevents
     */
    @Step("Read Personal Details of employee {employeeId} from the database")
    public Optional<PersonalDetails> findPersonalDetails(String employeeId) {
        List<PersonalDetails> found = db.query(PERSONAL_DETAILS, EmployeeDao::toPersonalDetails, employeeId);
        if (found.size() > 1) {
            throw new IllegalStateException(found.size() + " employees have the Employee Id " + employeeId);
        }
        return found.stream().findFirst();
    }

    /**
     * Counts the employees with exactly this last name, current and past ones.
     */
    @Step("Count employees with last name '{lastName}' in the database")
    public int countByLastName(String lastName) {
        return db.query(COUNT_BY_LAST_NAME, row -> row.getInt(1), lastName).get(0);
    }

    private static PersonalDetails toPersonalDetails(ResultSet row) throws SQLException {
        return new PersonalDetails(
                new Employee(row.getString("emp_firstname"), row.getString("emp_middle_name"),
                        row.getString("emp_lastname"), row.getString("employee_id")),
                row.getString("emp_other_id"),
                row.getString("nationality"),
                row.getString("emp_marital_status"),
                row.getObject("emp_birthday", LocalDate.class),
                Gender.fromCode(row.getObject("emp_gender", Integer.class)));
    }
}
