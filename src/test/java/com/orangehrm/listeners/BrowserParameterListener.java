package com.orangehrm.listeners;

import com.orangehrm.config.ConfigReader;
import io.qameta.allure.listener.TestLifecycleListener;
import io.qameta.allure.model.Parameter;
import io.qameta.allure.model.TestResult;

import java.util.Locale;

/**
 * Adds the browser to every test result, as a parameter and to its history id. A report that combines the results of
 * several browsers then lists a test once per browser, each with its own history. Allure identifies a test by its
 * history id, so without the browser in it the result of one browser would be taken for a retry of the other.
 * <p>
 * Registered in {@code META-INF/services/io.qameta.allure.listener.TestLifecycleListener}.
 */
public class BrowserParameterListener implements TestLifecycleListener {

    @Override
    public void beforeTestSchedule(TestResult result) {
        String browser = ConfigReader.browser().name().toLowerCase(Locale.ROOT);
        result.getParameters().add(new Parameter().setName("Browser").setValue(browser));
        if (result.getHistoryId() != null) {
            result.setHistoryId(result.getHistoryId() + ":" + browser);
        }
    }
}
