package com.orangehrm.base;

import com.orangehrm.config.ConfigReader;
import com.orangehrm.driver.DownloadDirectory;
import com.orangehrm.driver.DriverFactory;
import com.orangehrm.driver.DriverManager;
import com.orangehrm.driver.RunMode;
import com.orangehrm.pages.DashboardPage;
import com.orangehrm.pages.LoginPage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.HasDownloads;
import org.openqa.selenium.WebDriver;
import org.testng.annotations.BeforeMethod;

/**
 * Base of every UI test: a browser of its own for each test, closed after the test data has been removed. The browser
 * and its download folder belong to the thread of the test, see {@link DriverManager}.
 */
public abstract class BaseTest extends ApiBaseTest {

    private static final Logger LOG = LogManager.getLogger(BaseTest.class);
    private static final String LOGOUT_PATH = "/web/index.php/auth/logout";

    private static final ThreadLocal<DownloadDirectory> DOWNLOADS = new ThreadLocal<>();

    @BeforeMethod(alwaysRun = true)
    public void setUp() {
        DownloadDirectory downloads = DownloadDirectory.createUnique();
        DOWNLOADS.set(downloads);
        DriverManager.setDriver(startBrowser(downloads));
        driver().get(ConfigReader.browserBaseUrl());
    }

    @Override
    protected void releaseResources() {
        try {
            DriverManager.quitDriver();
        } finally {
            DownloadDirectory downloads = DOWNLOADS.get();
            DOWNLOADS.remove();
            if (downloads != null) {
                downloads.deleteIfEmpty();
            }
        }
    }

    /**
     * Starts the browser where {@code runMode} says: on this machine, or on Selenium Grid.
     */
    private static WebDriver startBrowser(DownloadDirectory downloads) {
        if (ConfigReader.runMode() == RunMode.LOCAL) {
            return DriverFactory.createDriver(ConfigReader.browser(), ConfigReader.headless(), downloads.path());
        }
        WebDriver driver = DriverFactory.createRemoteDriver(ConfigReader.browser(), ConfigReader.headless(),
                ConfigReader.gridUrl(), ConfigReader.browserBaseUrl());
        downloads.receiveFrom((HasDownloads) driver);
        return driver;
    }

    /**
     * The browser of this test.
     */
    protected WebDriver driver() {
        return DriverManager.getDriver();
    }

    /**
     * The folder the browser of this test saves downloads to.
     */
    protected DownloadDirectory downloads() {
        return DOWNLOADS.get();
    }

    protected DashboardPage loginAsAdmin() {
        return new LoginPage(driver()).loginAs(ConfigReader.adminUsername(), ConfigReader.adminPassword());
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
        driver().get(ConfigReader.browserBaseUrl() + LOGOUT_PATH);
        return loginAsAdmin();
    }

    /**
     * Ends the session of the browser so that the test can log in as another user.
     */
    protected LoginPage switchUser() {
        driver().get(ConfigReader.browserBaseUrl() + LOGOUT_PATH);
        return new LoginPage(driver());
    }
}
