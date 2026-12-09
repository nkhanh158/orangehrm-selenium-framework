package com.orangehrm.base;

import com.orangehrm.config.ConfigReader;
import com.orangehrm.driver.DownloadDirectory;
import com.orangehrm.driver.DriverFactory;
import com.orangehrm.pages.DashboardPage;
import com.orangehrm.pages.LoginPage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;
import org.testng.annotations.BeforeMethod;

/**
 * Base of every UI test: a browser of its own for each test, closed after the test data has been removed.
 */
public abstract class BaseTest extends ApiBaseTest {

    private static final Logger LOG = LogManager.getLogger(BaseTest.class);
    private static final String LOGOUT_PATH = "/web/index.php/auth/logout";

    protected WebDriver driver;
    protected DownloadDirectory downloads;

    @BeforeMethod(alwaysRun = true)
    public void setUp() {
        downloads = DownloadDirectory.createUnique();
        driver = DriverFactory.createDriver(ConfigReader.browser(), ConfigReader.headless(), downloads.path());
        driver.get(ConfigReader.baseUrl());
    }

    @Override
    protected void releaseResources() {
        if (driver != null) {
            driver.quit();
            driver = null;
        }
        if (downloads != null) {
            downloads.deleteIfEmpty();
            downloads = null;
        }
    }

    public WebDriver getDriver() {
        return driver;
    }

    protected DashboardPage loginAsAdmin() {
        return new LoginPage(driver).loginAs(ConfigReader.adminUsername(), ConfigReader.adminPassword());
    }

    /**
     * Ends the current session, whoever is logged in, and logs in as Admin, e.g. to check as Admin what another
     * user has done.
     * <p>
     * The session is ended through the logout URL rather than by deleting cookies: after deleting them,
     * every second login failed with "CSRF token validation failed".
     */
    protected DashboardPage startNewAdminSession() {
        LOG.info("End the current session and log in as Admin");
        driver.get(ConfigReader.baseUrl() + LOGOUT_PATH);
        return loginAsAdmin();
    }

    /**
     * Ends the session of the browser so that the test can log in as another user.
     */
    protected LoginPage switchUser() {
        driver.get(ConfigReader.baseUrl() + LOGOUT_PATH);
        return new LoginPage(driver);
    }
}
