package com.orangehrm.driver;

import com.orangehrm.config.FrameworkConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.chromium.ChromiumOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.remote.AbstractDriverOptions;
import org.openqa.selenium.remote.LocalFileDetector;
import org.openqa.selenium.remote.RemoteWebDriver;

import java.net.URL;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Creates configured {@link WebDriver} instances, on this machine or on Selenium Grid. Local driver binaries are
 * resolved by Selenium Manager.
 */
public final class DriverFactory {

    private static final Logger LOG = LogManager.getLogger(DriverFactory.class);

    private DriverFactory() {
    }

    /**
     * Starts a browser on this machine that saves downloads to {@code downloadDir} without asking, PDF files included.
     */
    public static WebDriver createDriver(BrowserType browser, boolean headless, Path downloadDir) {
        LOG.info("Start {}{}", browser, headless ? " (headless)" : "");
        WebDriver driver = switch (browser) {
            case CHROME -> new ChromeDriver(chromiumOptions(new ChromeOptions(), headless, downloadDir));
            case EDGE -> new EdgeDriver(chromiumOptions(new EdgeOptions(), headless, downloadDir));
            case FIREFOX -> new FirefoxDriver(firefoxOptions(headless, downloadDir));
        };
        return withWindowSize(driver);
    }

    /**
     * Starts a browser on Selenium Grid.
     * <ul>
     *     <li>Files that the test types into a file input are sent from this machine to the browser first.</li>
     *     <li>Downloads are kept by the Grid node, which chooses their folder; {@link DownloadDirectory} fetches
     *     them.</li>
     *     <li>Chrome and Edge treat {@code appUrl} as secure. Otherwise they hold a download over plain HTTP from a
     *     host other than localhost until someone confirms it.</li>
     * </ul>
     *
     * @param appUrl the application as the browser reaches it
     */
    public static WebDriver createRemoteDriver(BrowserType browser, boolean headless, URL gridUrl, String appUrl) {
        LOG.info("Start {}{} on Selenium Grid at {}", browser, headless ? " (headless)" : "", gridUrl);
        AbstractDriverOptions<?> options = switch (browser) {
            case CHROME -> chromiumOptions(new ChromeOptions(), headless, null)
                    .addArguments("--unsafely-treat-insecure-origin-as-secure=" + appUrl);
            case EDGE -> chromiumOptions(new EdgeOptions(), headless, null)
                    .addArguments("--unsafely-treat-insecure-origin-as-secure=" + appUrl);
            case FIREFOX -> firefoxOptions(headless, null);
        };
        options.setEnableDownloads(true);
        RemoteWebDriver driver = new RemoteWebDriver(gridUrl, options);
        driver.setFileDetector(new LocalFileDetector());
        return withWindowSize(driver);
    }

    private static WebDriver withWindowSize(WebDriver driver) {
        driver.manage().window().setSize(
                new Dimension(FrameworkConstants.WINDOW_WIDTH, FrameworkConstants.WINDOW_HEIGHT));
        return driver;
    }

    /**
     * @param downloadDir the download folder, or {@code null} to leave it to Selenium Grid
     */
    private static <T extends ChromiumOptions<T>> T chromiumOptions(T options, boolean headless, Path downloadDir) {
        if (headless) {
            options.addArguments("--headless=new");
        }
        options.addArguments(
                "--window-size=" + FrameworkConstants.WINDOW_WIDTH + "," + FrameworkConstants.WINDOW_HEIGHT);

        Map<String, Object> prefs = new HashMap<>();
        if (downloadDir != null) {
            prefs.put("download.default_directory", downloadDir.toString());
        }
        prefs.put("download.prompt_for_download", false);
        // Saves PDF files instead of showing them in the built-in viewer.
        prefs.put("plugins.always_open_pdf_externally", true);
        prefs.put("credentials_enable_service", false);
        prefs.put("profile.password_manager_enabled", false);
        // Prevents the "password found in a data breach" dialog for the public demo credentials.
        prefs.put("profile.password_manager_leak_detection", false);
        options.setExperimentalOption("prefs", prefs);
        return options;
    }

    /**
     * @param downloadDir the download folder, or {@code null} to leave it to Selenium Grid
     */
    private static FirefoxOptions firefoxOptions(boolean headless, Path downloadDir) {
        FirefoxOptions options = new FirefoxOptions();
        if (headless) {
            options.addArguments("-headless");
        }
        if (downloadDir != null) {
            options.addPreference("browser.download.folderList", 2);
            options.addPreference("browser.download.dir", downloadDir.toString());
            options.addPreference("browser.download.useDownloadDir", true);
        }
        options.addPreference("browser.helperApps.neverAsk.saveToDisk",
                "application/pdf,application/octet-stream,image/png,image/jpeg,text/plain");
        options.addPreference("pdfjs.disabled", true);
        options.addPreference("signon.rememberSignons", false);
        return options;
    }
}
