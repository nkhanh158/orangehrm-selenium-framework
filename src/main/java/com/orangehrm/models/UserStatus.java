package com.orangehrm.models;

/**
 * Whether a system user may log in, as labelled in the Status dropdown and the users table.
 */
public enum UserStatus {
    ENABLED("Enabled"),
    DISABLED("Disabled");

    private final String label;

    UserStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
