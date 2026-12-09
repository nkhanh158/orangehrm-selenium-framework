package com.orangehrm.config;

import java.util.Objects;

/**
 * How to reach the database of an environment. {@link #toString()} keeps the password out of logs and reports.
 */
public record DatabaseConfig(String url, String user, String password) {

    public DatabaseConfig {
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(user, "user");
        Objects.requireNonNull(password, "password");
    }

    @Override
    public String toString() {
        return "DatabaseConfig[url=" + url + ", user=" + user + ", password=******]";
    }
}
