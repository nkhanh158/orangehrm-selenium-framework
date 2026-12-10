package com.orangehrm.config;

import com.orangehrm.driver.RunMode;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertThrows;
import static org.testng.Assert.assertTrue;

@Feature("Framework")
@Story("Configuration")
@Test(groups = {"framework", "serial"})
public class ConfigReaderTest {

    private static final List<String> OVERRIDDEN_KEYS =
            List.of("timeout", "retryCount", "runMode", "gridUrl", "gridBaseUrl");

    private final Map<String, String> originalValues = new HashMap<>();

    @BeforeMethod(alwaysRun = true)
    public void saveOverrides() {
        originalValues.clear();
        OVERRIDDEN_KEYS.forEach(key -> originalValues.put(key, System.getProperty(key)));
    }

    @AfterMethod(alwaysRun = true)
    public void restoreOverrides() {
        originalValues.forEach((key, value) -> {
            if (value == null) {
                System.clearProperty(key);
            } else {
                System.setProperty(key, value);
            }
        });
    }

    @Test
    public void shouldParseEnvironmentIgnoringCase() {
        assertEquals(Environment.from(" Demo "), Environment.DEMO);
    }

    @Test
    public void shouldReadRequiredValuesFromPropertiesFile() {
        assertTrue(ConfigReader.baseUrl().startsWith("http"));
        assertTrue(ConfigReader.timeoutSeconds() > 0);
    }

    @Test
    public void shouldPreferSystemPropertyOverPropertiesFile() {
        System.setProperty("timeout", "30");
        assertEquals(ConfigReader.timeoutSeconds(), 30);
    }

    @Test
    public void shouldReadRetryCountOverride() {
        System.setProperty("retryCount", "0");
        assertEquals(ConfigReader.retryCount(), 0);
    }

    @Test
    public void shouldRejectNegativeRetryCount() {
        System.setProperty("retryCount", "-1");
        assertThrows(IllegalStateException.class, ConfigReader::retryCount);
    }

    @Test
    public void shouldOpenApplicationAtGridBaseUrlOnlyInRemoteMode() {
        System.setProperty("gridBaseUrl", "http://grid-host:8081");
        String resetLink = ConfigReader.baseUrl() + "/web/index.php/auth/resetPassword/token";

        System.setProperty("runMode", "local");
        assertEquals(ConfigReader.browserBaseUrl(), ConfigReader.baseUrl());
        assertEquals(ConfigReader.toBrowserUrl(resetLink), resetLink);

        System.setProperty("runMode", "Remote");
        assertEquals(ConfigReader.runMode(), RunMode.REMOTE);
        assertEquals(ConfigReader.browserBaseUrl(), "http://grid-host:8081");
        assertEquals(ConfigReader.toBrowserUrl(resetLink),
                "http://grid-host:8081/web/index.php/auth/resetPassword/token");
        assertEquals(ConfigReader.toBrowserUrl("https://example.com/page"), "https://example.com/page",
                "Addresses outside the application should stay unchanged");
    }

    @Test
    public void shouldRejectGridUrlThatIsNotUrl() {
        System.setProperty("gridUrl", "localhost:4444");
        assertThrows(IllegalStateException.class, ConfigReader::gridUrl);
    }

    @Test
    public void shouldRejectUnknownRunMode() {
        assertThrows(IllegalArgumentException.class, () -> RunMode.from("cloud"));
    }

    @Test
    public void shouldReturnDefaultWhenKeyIsMissing() {
        assertEquals(ConfigReader.get("notExistingKey", "fallback"), "fallback");
    }

    @Test
    public void shouldFailWhenRequiredKeyIsMissing() {
        assertThrows(IllegalStateException.class, () -> ConfigReader.get("notExistingKey"));
    }

    @Test
    public void shouldConvertKeyToEnvironmentVariableName() {
        assertEquals(ConfigReader.toEnvVarName("adminPassword"), "ADMIN_PASSWORD");
        assertEquals(ConfigReader.toEnvVarName("db.url"), "DB_URL");
    }

    @Test
    public void shouldRejectUnknownEnvironment() {
        assertThrows(IllegalArgumentException.class, () -> Environment.from("production"));
    }
}
