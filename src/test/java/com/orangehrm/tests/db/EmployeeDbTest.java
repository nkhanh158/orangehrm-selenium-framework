package com.orangehrm.tests.db;

import com.orangehrm.data.TestDataFactory;
import com.orangehrm.db.EmployeeDao;
import com.orangehrm.models.Employee;
import com.orangehrm.pages.pim.EmployeeListPage;
import com.orangehrm.pages.pim.PersonalDetailsPage;
import com.orangehrm.tests.pim.PimBaseTest;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

import java.util.Optional;

import static org.testng.Assert.assertEquals;

/**
 * What the UI saves or deletes is what the database holds. Skipped where the tests have no access to the database.
 */
@Feature("Database")
@Story("Employees")
public class EmployeeDbTest extends PimBaseTest {

    @Test(groups = {"db", "regression"}, description = "DB-01: An employee added in the UI is stored in the database")
    public void shouldStoreEmployeeAddedInTheUi() {
        EmployeeDao database = employeeDatabase();
        Employee employee = TestDataFactory.randomEmployeeWithMiddleName();
        deleteEmployeeAfterTest(employee.employeeId());

        PersonalDetailsPage details = loginAsAdmin().sidebar().goToPim().clickAdd().addEmployee(employee);
        assertEquals(details.getEmployee(), employee, "Personal Details after saving");

        assertEquals(database.findByEmployeeId(employee.employeeId()), Optional.of(employee),
                "The row of the employee in hs_hr_employee");
        assertEquals(database.countByLastName(employee.lastName()), 1, "Rows with the unique last name");
    }

    /**
     * OrangeHRM removes the row of a deleted employee; the table has no column that marks a row as deleted.
     */
    @Test(groups = {"db", "regression"}, description = "DB-02: An employee deleted in the UI is removed from the database")
    public void shouldRemoveEmployeeDeletedInTheUi() {
        EmployeeDao database = employeeDatabase();
        String marker = TestDataFactory.uniqueSuffix();
        Employee deleted = TestDataFactory.randomEmployee(marker);
        Employee kept = TestDataFactory.randomEmployee(marker);
        createEmployeesAsAdmin(deleted, kept);
        assertEquals(database.countByLastName(marker), 2, "Rows of both employees before deleting");

        String message = EmployeeListPage.open(driver()).searchByName(marker).deleteEmployee(deleted.employeeId());
        assertEquals(message, "Successfully Deleted");

        assertEquals(database.findByEmployeeId(deleted.employeeId()), Optional.empty(),
                "The row of the deleted employee should be gone");
        assertEquals(database.findByEmployeeId(kept.employeeId()), Optional.of(kept),
                "The other employee should keep its row");
        assertEquals(database.countByLastName(marker), 1, "Rows with the marker after deleting");
    }
}
