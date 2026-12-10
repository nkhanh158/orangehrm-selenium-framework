package com.orangehrm.driver;

import java.util.Arrays;

/**
 * Where the browser runs: on this machine, or on Selenium Grid.
 */
public enum RunMode {
    LOCAL,
    REMOTE;

    public static RunMode from(String value) {
        return Arrays.stream(values())
                .filter(mode -> mode.name().equalsIgnoreCase(value.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown run mode '" + value + "'. Supported: " + Arrays.toString(values())));
    }
}
