package com.orangehrm.pages.admin;

import com.orangehrm.base.AuthenticatedPage;
import com.orangehrm.components.AutocompleteComponent;
import com.orangehrm.components.DataTableComponent;
import com.orangehrm.components.DropdownComponent;
import com.orangehrm.config.ConfigReader;
import com.orangehrm.models.Employee;
import com.orangehrm.models.UserRole;
import com.orangehrm.models.UserRow;
import com.orangehrm.models.UserStatus;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.List;
import java.util.stream.IntStream;

/**
 * Admin > User Management: the users table and its filters.
 */
public class SystemUsersPage extends AuthenticatedPage {

    private static final String PATH = "/web/index.php/admin/viewSystemUsers";

    private final By usernameFilter = inputByLabel("Username");
    private final By searchButton = By.cssSelector(".oxd-table-filter button[type='submit']");
    private final By addButton = By.xpath("//button[normalize-space()='Add']");

    private final DataTableComponent table;
    private final DropdownComponent roleFilter;
    private final DropdownComponent statusFilter;
    private final AutocompleteComponent employeeFilter;

    public SystemUsersPage(WebDriver driver) {
        super(driver);
        this.table = new DataTableComponent(driver);
        this.roleFilter = new DropdownComponent(driver, "User Role");
        this.statusFilter = new DropdownComponent(driver, "Status");
        this.employeeFilter = new AutocompleteComponent(driver, inputByLabel("Employee Name"));
    }

    /**
     * Opens the page by URL. Used for setup and cleanup, and to check that a role may not open it.
     */
    @Step("Open Admin > User Management")
    public static SystemUsersPage open(WebDriver driver) {
        driver.get(ConfigReader.browserBaseUrl() + PATH);
        return new SystemUsersPage(driver);
    }

    public DataTableComponent table() {
        return table;
    }

    @Step("Click Add")
    public UserFormPage clickAdd() {
        click(addButton);
        return new UserFormPage(driver);
    }

    @Step("Search users by username '{username}'")
    public SystemUsersPage searchByUsername(String username) {
        type(usernameFilter, username);
        return clickSearch();
    }

    @Step("Filter by employee {employee.firstName} {employee.lastName}")
    public SystemUsersPage filterByEmployee(Employee employee) {
        employeeFilter.type(employee.lastName()).select(employee.fullName());
        return this;
    }

    @Step("Filter by User Role {role}")
    public SystemUsersPage filterByRole(UserRole role) {
        roleFilter.select(role.label());
        return this;
    }

    @Step("Filter by Status {status}")
    public SystemUsersPage filterByStatus(UserStatus status) {
        statusFilter.select(status.label());
        return this;
    }

    /**
     * Applies the current filters and waits for the table to reload.
     */
    @Step("Search")
    public SystemUsersPage clickSearch() {
        table.reloadAfter(() -> click(searchButton));
        return this;
    }

    /**
     * Rows on the current page of the table.
     */
    public List<UserRow> getUsers() {
        table.getRowCount();
        List<String> usernames = table.getColumnValues("Username");
        List<String> roles = table.getColumnValues("User Role");
        List<String> employees = table.getColumnValues("Employee Name");
        List<String> statuses = table.getColumnValues("Status");
        return IntStream.range(0, usernames.size())
                .mapToObj(i -> new UserRow(usernames.get(i), roles.get(i), employees.get(i), statuses.get(i)))
                .toList();
    }

    @Step("Edit user '{username}'")
    public UserFormPage editUser(String username) {
        table.clickEditInRow(username);
        return new UserFormPage(driver).waitUntilUserLoaded();
    }

    /**
     * Deletes the user in the row with the given username and waits for the table to reload.
     *
     * @return the confirmation toast message, read before the toast disappears
     */
    @Step("Delete user '{username}' from its row")
    public String deleteUser(String username) {
        return table.reloadAfter(() -> {
            table.clickDeleteInRow(username).confirm();
            return toast().getMessage();
        });
    }
}
