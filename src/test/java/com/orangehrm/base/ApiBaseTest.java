package com.orangehrm.base;

import com.orangehrm.api.ApiClient;
import com.orangehrm.api.AuthApi;
import com.orangehrm.api.EmployeeApi;
import com.orangehrm.config.ConfigReader;
import com.orangehrm.db.EmployeeDao;
import com.orangehrm.listeners.AllureResultsListener;
import com.orangehrm.listeners.TestListener;
import com.orangehrm.models.Employee;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Listeners;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Base of every test of the application: cleanup of test data, an API session as Admin and access to the database
 * where the environment gives it. Tests of the API extend
 * it directly; {@link BaseTest} adds a browser.
 * <p>
 * Test data is created and removed through the API where the UI is not under test. Cleanup therefore does not depend
 * on the browser: it works after the test has logged in as another user, and after the browser has crashed.
 * <p>
 * TestNG creates one instance per test class, and in a parallel run methods of the same class run at the same time on
 * that instance. The state of a test is therefore kept per thread, not in fields: a test runs its setup, its body and
 * its teardown on one thread.
 */
@Listeners({TestListener.class, AllureResultsListener.class})
public abstract class ApiBaseTest {

    private static final Logger LOG = LogManager.getLogger(ApiBaseTest.class);

    private static final ThreadLocal<Deque<Runnable>> CLEANUP_ACTIONS = ThreadLocal.withInitial(ArrayDeque::new);
    private static final ThreadLocal<ApiClient> ADMIN_API = new ThreadLocal<>();

    @BeforeMethod(alwaysRun = true)
    public void startTest() {
        CLEANUP_ACTIONS.remove();
        ADMIN_API.remove();
    }

    @AfterMethod(alwaysRun = true)
    public void endTest() {
        try {
            runCleanupActions();
        } finally {
            CLEANUP_ACTIONS.remove();
            ADMIN_API.remove();
            releaseResources();
        }
    }

    /**
     * Releases what a subclass has opened for the test. Runs after the test data has been removed.
     */
    protected void releaseResources() {
    }

    /**
     * An API session as Admin, started on first use in a test. It is separate from the session of the browser.
     */
    protected ApiClient adminApi() {
        ApiClient api = ADMIN_API.get();
        if (api == null) {
            api = AuthApi.login(ConfigReader.adminUsername(), ConfigReader.adminPassword());
            ADMIN_API.set(api);
        }
        return api;
    }

    /**
     * The employees in the database of the environment. Call it before creating test data: it skips the test, with the
     * reason in the report, where the tests have no access to the database, such as on the demo.
     */
    protected EmployeeDao employeeDatabase() {
        return new EmployeeDao(ConfigReader.database().orElseThrow(() -> new SkipException(
                "Needs database access: environment " + ConfigReader.environment() + " has no dbUrl")));
    }

    /**
     * Creates the employee through the API as test setup. It is deleted after the test, together with its users and
     * leave, also when the test fails.
     *
     * @return the {@code empNumber} of the employee
     */
    protected int createEmployee(Employee employee) {
        deleteEmployeeAfterTest(employee.employeeId());
        return new EmployeeApi(adminApi()).create(employee);
    }

    /**
     * Deletes the employee with the given Employee Id after the test, if it exists then. Registered before the
     * employee is saved, so that it is also removed when the test fails right after saving.
     */
    protected void deleteEmployeeAfterTest(String employeeId) {
        cleanupAfterTest(() -> new EmployeeApi(adminApi()).deleteIfExists(employeeId));
    }

    /**
     * Registers an action that removes data created by the test. Actions run after the test, in reverse order,
     * even when the test fails. A failing cleanup is reported but never hides the test result.
     */
    protected void cleanupAfterTest(Runnable action) {
        CLEANUP_ACTIONS.get().push(action);
    }

    private static void runCleanupActions() {
        Deque<Runnable> cleanupActions = CLEANUP_ACTIONS.get();
        if (!cleanupActions.isEmpty()) {
            LOG.info("Cleanup: {} action(s)", cleanupActions.size());
        }
        while (!cleanupActions.isEmpty()) {
            try {
                cleanupActions.pop().run();
            } catch (RuntimeException e) {
                LOG.warn("Cleanup failed", e);
            }
        }
    }
}
