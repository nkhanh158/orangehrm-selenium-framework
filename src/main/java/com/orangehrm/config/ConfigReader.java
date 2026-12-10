package com.orangehrm.config;

import com.orangehrm.driver.BrowserType;
import com.orangehrm.driver.RunMode;
import com.orangehrm.models.PasswordPolicy;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.Properties;

/**
 * Resolves configuration values with the following precedence:
 * JVM system property ({@code -Dkey=value}) &gt; environment variable ({@code KEY}) &gt; environment properties file.
 * <p>
 * Environment variable names are derived from keys in UPPER_SNAKE_CASE, e.g. {@code adminPassword -> ADMIN_PASSWORD}.
 */
public final class ConfigReader {

    private static final Environment ENVIRONMENT = resolveEnvironment();
    private static final Properties PROPERTIES = loadProperties(ENVIRONMENT);

    private ConfigReader() {
    }

    public static Environment environment() {
        return ENVIRONMENT;
    }

    public static String baseUrl() {
        return get("baseUrl");
    }

    public static int timeoutSeconds() {
        return getInt("timeout");
    }

    public static BrowserType browser() {
        String value = resolve("browser");
        return value != null ? BrowserType.from(value) : FrameworkConstants.DEFAULT_BROWSER;
    }

    public static boolean headless() {
        return getBoolean("headless", FrameworkConstants.DEFAULT_HEADLESS);
    }

    public static RunMode runMode() {
        String value = resolve("runMode");
        return value != null ? RunMode.from(value) : FrameworkConstants.DEFAULT_RUN_MODE;
    }

    /**
     * The Selenium Grid that starts the browsers when {@link #runMode()} is remote.
     */
    public static URL gridUrl() {
        String value = get("gridUrl", FrameworkConstants.DEFAULT_GRID_URL);
        try {
            return URI.create(value).toURL();
        } catch (IllegalArgumentException | MalformedURLException e) {
            throw new IllegalStateException("Config 'gridUrl' must be a URL but was '" + value + "'.", e);
        }
    }

    /**
     * Address of the application for the browser. A browser on Selenium Grid runs in a container, where
     * {@code localhost} is the container itself, so it uses {@code gridBaseUrl} where the environment sets one.
     * Tests and API calls on this machine use {@link #baseUrl()}.
     */
    public static String browserBaseUrl() {
        return runMode() == RunMode.REMOTE ? get("gridBaseUrl", baseUrl()) : baseUrl();
    }

    /**
     * Turns an address of the application, such as a link in an email, into the address the browser can open.
     */
    public static String toBrowserUrl(String url) {
        String baseUrl = baseUrl();
        return url.startsWith(baseUrl) ? browserBaseUrl() + url.substring(baseUrl.length()) : url;
    }

    /**
     * How many times a test is run again after a failure that looks caused by the environment. 0 disables retries.
     */
    public static int retryCount() {
        int value = getInt("retryCount", FrameworkConstants.DEFAULT_RETRY_COUNT);
        if (value < 0) {
            throw new IllegalStateException("Config 'retryCount' must not be negative but was " + value + ".");
        }
        return value;
    }

    /**
     * The mail catcher that receives the application's emails. Only local environments have one.
     */
    public static Optional<String> mailpitUrl() {
        return Optional.ofNullable(resolve("mailpitUrl"));
    }

    /**
     * The database of the application. Only local environments give access to it; {@code dbUser} and
     * {@code dbPassword} are then required as well.
     */
    public static Optional<DatabaseConfig> database() {
        return Optional.ofNullable(resolve("dbUrl"))
                .map(url -> new DatabaseConfig(url, get("dbUser"), get("dbPassword")));
    }

    /**
     * Password strength rules configured in the application of this environment.
     */
    public static PasswordPolicy passwordPolicy() {
        return PasswordPolicy.of(getInt("passwordMinLength"), get("passwordRequiredCharacters"));
    }

    public static String adminUsername() {
        return get("adminUsername");
    }

    public static String adminPassword() {
        return get("adminPassword");
    }

    public static String get(String key) {
        String value = resolve(key);
        if (value == null) {
            throw new IllegalStateException(
                    "Missing config '" + key + "' for environment " + ENVIRONMENT
                            + ". Set it in " + ENVIRONMENT.configFile()
                            + ", via -D" + key + " or env variable " + toEnvVarName(key) + ".");
        }
        return value;
    }

    public static String get(String key, String defaultValue) {
        String value = resolve(key);
        return value != null ? value : defaultValue;
    }

    public static int getInt(String key) {
        return parseInt(key, get(key));
    }

    public static int getInt(String key, int defaultValue) {
        String value = resolve(key);
        return value != null ? parseInt(key, value) : defaultValue;
    }

    private static int parseInt(String key, String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Config '" + key + "' must be an integer but was '" + value + "'.", e);
        }
    }

    public static boolean getBoolean(String key, boolean defaultValue) {
        String value = resolve(key);
        if (value == null) {
            return defaultValue;
        }
        if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) {
            throw new IllegalStateException("Config '" + key + "' must be true or false but was '" + value + "'.");
        }
        return Boolean.parseBoolean(value);
    }

    private static String resolve(String key) {
        String value = System.getProperty(key);
        if (isBlank(value)) {
            value = System.getenv(toEnvVarName(key));
        }
        if (isBlank(value)) {
            value = PROPERTIES.getProperty(key);
        }
        return isBlank(value) ? null : value.trim();
    }

    private static Environment resolveEnvironment() {
        String value = System.getProperty(FrameworkConstants.ENV_KEY);
        if (isBlank(value)) {
            value = System.getenv(toEnvVarName(FrameworkConstants.ENV_KEY));
        }
        return isBlank(value) ? FrameworkConstants.DEFAULT_ENV : Environment.from(value);
    }

    private static Properties loadProperties(Environment environment) {
        String path = environment.configFile();
        InputStream stream = ConfigReader.class.getClassLoader().getResourceAsStream(path);
        if (stream == null) {
            throw new IllegalStateException("Config file not found on classpath: " + path);
        }
        Properties properties = new Properties();
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read config file: " + path, e);
        }
        return properties;
    }

    static String toEnvVarName(String key) {
        return key.replaceAll("([a-z0-9])([A-Z])", "$1_$2")
                .replace('.', '_')
                .toUpperCase(Locale.ROOT);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
