package com.orangehrm.driver;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;

import java.util.Optional;

/**
 * Holds the browser of the test running on the current thread. Tests that run in parallel, also methods of the same
 * test class, each see their own browser, never one started or closed by another test.
 * <p>
 * Threads are reused for the next test, so the browser must be released with {@link #quitDriver()} when the test
 * ends.
 */
public final class DriverManager {

    private static final Logger LOG = LogManager.getLogger(DriverManager.class);
    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

    private DriverManager() {
    }

    /**
     * Makes the browser the one of the current thread.
     *
     * @throws IllegalStateException if the thread already has a browser, which would then never be closed
     */
    public static void setDriver(WebDriver driver) {
        if (DRIVER.get() != null) {
            throw new IllegalStateException("Thread " + Thread.currentThread().getName()
                    + " already has a browser; quit it before starting another");
        }
        DRIVER.set(driver);
    }

    /**
     * The browser of the current thread.
     *
     * @throws IllegalStateException if no browser was started on this thread
     */
    public static WebDriver getDriver() {
        WebDriver driver = DRIVER.get();
        if (driver == null) {
            throw new IllegalStateException("No browser on thread " + Thread.currentThread().getName()
                    + "; a test that needs one must extend BaseTest");
        }
        return driver;
    }

    /**
     * The browser of the current thread, if one was started.
     */
    public static Optional<WebDriver> currentDriver() {
        return Optional.ofNullable(DRIVER.get());
    }

    /**
     * Closes the browser of the current thread, if any, and forgets it, also when closing fails.
     */
    public static void quitDriver() {
        WebDriver driver = DRIVER.get();
        if (driver == null) {
            return;
        }
        try {
            driver.quit();
        } finally {
            DRIVER.remove();
            LOG.debug("Browser of thread {} closed", Thread.currentThread().getName());
        }
    }
}
