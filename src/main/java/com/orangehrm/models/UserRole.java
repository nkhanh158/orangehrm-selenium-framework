package com.orangehrm.models;

/**
 * Role of a system user, as labelled in the User Role dropdown and the users table.
 */
public enum UserRole {
    ADMIN("Admin"),
    ESS("ESS");

    private final String label;

    UserRole(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
