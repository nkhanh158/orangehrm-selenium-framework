package com.orangehrm.models;

import java.util.Objects;

/**
 * A user account in Admin > User Management, linked to an employee. An employee can have several accounts.
 * {@link #toString()} keeps the password out of logs and reports through {@link LoginDetails#toString()}.
 */
public record SystemUser(UserRole role, Employee employee, UserStatus status, LoginDetails login) {

    public SystemUser {
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(employee, "employee");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(login, "login");
    }

    public String username() {
        return login.username();
    }

    public String password() {
        return login.password();
    }

    /**
     * The user as the users table lists it.
     */
    public UserRow toRow() {
        return new UserRow(username(), role.label(), employee.fullName(), status.label());
    }
}
