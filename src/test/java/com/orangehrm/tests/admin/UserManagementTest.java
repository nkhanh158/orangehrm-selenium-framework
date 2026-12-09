package com.orangehrm.tests.admin;

import com.orangehrm.config.ConfigReader;
import com.orangehrm.data.TestDataFactory;
import com.orangehrm.models.Employee;
import com.orangehrm.models.PasswordPolicy;
import com.orangehrm.models.PasswordPolicy.CharacterClass;
import com.orangehrm.models.SystemUser;
import com.orangehrm.models.UserRole;
import com.orangehrm.models.UserRow;
import com.orangehrm.models.UserStatus;
import com.orangehrm.pages.DashboardPage;
import com.orangehrm.pages.admin.SystemUsersPage;
import com.orangehrm.pages.admin.UserFormPage;
import com.orangehrm.pages.admin.UserFormPage.Field;
import com.orangehrm.pages.pim.EmployeeListPage;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.util.ArrayList;
import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

@Feature("Administration")
@Story("User management")
public class UserManagementTest extends AdminBaseTest {

    @Test(groups = {"smoke", "regression"}, description = "ADM-01: Create an ESS user for a new employee")
    @Severity(SeverityLevel.CRITICAL)
    public void shouldCreateUserWhoCanLogIn() {
        Employee employee = TestDataFactory.randomEmployee();
        createEmployeesAsAdmin(employee);
        SystemUser user = TestDataFactory.randomSystemUser(employee, UserRole.ESS, UserStatus.ENABLED);

        SystemUsersPage users = SystemUsersPage.open(driver())
                .clickAdd()
                .enterUser(user)
                .save()
                .searchByUsername(user.username());

        assertEquals(users.getUsers(), List.of(user.toRow()), "The new user should be listed with its details");

        DashboardPage dashboard = switchUser().loginAs(user.username(), user.password());

        assertEquals(dashboard.header().getUserName(), employee.fullName(), "Logged in as the linked employee");
    }

    /**
     * The three messages are independent of each other, so all of them are checked even when one is wrong.
     */
    @Test(groups = "regression", description = "ADM-02: Username already taken and passwords that do not match")
    public void shouldRejectTakenUsernameAndMismatchingPasswords() {
        loginAsAdmin();
        UserFormPage form = SystemUsersPage.open(driver()).clickAdd()
                .enterUsername(ConfigReader.adminUsername())
                .enterPasswords("Valid#Pass9", "Other#Pass9")
                .saveExpectingErrors();

        SoftAssert softly = new SoftAssert();
        softly.assertEquals(form.awaitError(Field.USERNAME, "Already exists"), "Already exists", "Username");
        softly.assertEquals(form.getError(Field.CONFIRM_PASSWORD), "Passwords do not match", "Confirm Password");
        softly.assertEquals(form.getError(Field.USER_ROLE), "Required", "User Role");
        softly.assertEquals(form.getError(Field.EMPLOYEE_NAME), "Required", "Employee Name");
        softly.assertEquals(form.getError(Field.STATUS), "Required", "Status");
        softly.assertTrue(form.isOpen(), "Form should stay open");
        softly.assertAll();
    }

    /**
     * One password per rule of the environment's password policy, each breaking only that rule. The rules are
     * configurable in OrangeHRM, so a rule the environment does not enforce gives no test case.
     */
    @DataProvider
    public Object[][] weakPasswords() {
        PasswordPolicy policy = ConfigReader.passwordPolicy();
        List<Object[]> cases = new ArrayList<>();
        cases.add(new Object[]{policy.tooShortPassword(),
                "Should have at least " + policy.minLength() + " characters"});
        for (CharacterClass required : policy.required()) {
            cases.add(new Object[]{policy.passwordWithout(required),
                    "Your password must contain minimum 1 " + required.label()});
        }
        return cases.toArray(Object[][]::new);
    }

    @Test(groups = "regression", dataProvider = "weakPasswords",
            description = "ADM-02: Password that breaks one strength rule")
    public void shouldExplainWhichPasswordRuleIsBroken(String password, String expectedMessage) {
        loginAsAdmin();
        UserFormPage form = SystemUsersPage.open(driver()).clickAdd()
                .enterPasswords(password, password);

        assertEquals(form.awaitError(Field.PASSWORD, expectedMessage), expectedMessage);
    }

    /**
     * Both users belong to one employee created by the test, so the filtered table contains test data only,
     * also on the shared demo where other people create users at the same time.
     */
    @Test(groups = "regression", description = "ADM-03: Filter users by employee, role and status")
    public void shouldListOnlyUsersMatchingTheFilters() {
        Employee employee = TestDataFactory.randomEmployee();
        int empNumber = createEmployee(employee);
        SystemUser enabled = TestDataFactory.randomSystemUser(employee, UserRole.ESS, UserStatus.ENABLED);
        SystemUser disabled = TestDataFactory.randomSystemUser(employee, UserRole.ESS, UserStatus.DISABLED);
        createUser(enabled, empNumber);
        createUser(disabled, empNumber);
        loginAsAdmin();
        SystemUsersPage page = SystemUsersPage.open(driver());

        page.filterByEmployee(employee).filterByRole(UserRole.ESS).filterByStatus(UserStatus.DISABLED).clickSearch();
        assertEquals(page.getUsers(), List.of(disabled.toRow()), "Disabled ESS users of the employee");

        page.filterByStatus(UserStatus.ENABLED).clickSearch();
        assertEquals(page.getUsers(), List.of(enabled.toRow()), "Enabled ESS users of the employee");

        page.filterByRole(UserRole.ADMIN).clickSearch();
        assertEquals(page.getUsers(), List.of(), "The employee has no Admin users");
    }

    @Test(groups = "regression", description = "ADM-06: Edit the role and username of a user")
    public void shouldSaveChangedRoleAndUsername() {
        SystemUser user = createUserAsAdmin(UserRole.ESS, UserStatus.ENABLED);
        String newUsername = TestDataFactory.randomLoginDetails().username();

        SystemUsersPage users = SystemUsersPage.open(driver())
                .searchByUsername(user.username())
                .editUser(user.username())
                .selectRole(UserRole.ADMIN)
                .enterUsername(newUsername)
                .save();

        users.searchByUsername(newUsername);
        assertEquals(users.getUsers(),
                List.of(new UserRow(newUsername, "Admin", user.employee().fullName(), "Enabled")),
                "The user should be listed with the new role and username");

        users.searchByUsername(user.username());
        assertEquals(users.getUsers(), List.of(), "The old username should no longer exist");
    }

    @Test(groups = "regression", description = "ADM-06: Delete a user and keep its employee")
    public void shouldDeleteUserButNotItsEmployee() {
        SystemUser user = createUserAsAdmin(UserRole.ESS, UserStatus.ENABLED);
        SystemUsersPage users = SystemUsersPage.open(driver()).searchByUsername(user.username());

        String message = users.deleteUser(user.username());

        assertEquals(message, "Successfully Deleted");
        assertEquals(users.searchByUsername(user.username()).getUsers(), List.of(), "Deleted user is not listed");
        String employeeId = user.employee().employeeId();
        assertTrue(EmployeeListPage.open(driver()).searchByEmployeeId(employeeId).table().hasRowWithCell(employeeId),
                "The employee of a deleted user should still exist");
    }
}
