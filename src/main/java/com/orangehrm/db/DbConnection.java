package com.orangehrm.db;

import com.orangehrm.config.DatabaseConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Runs read-only queries against the database of an environment. Every query opens its own connection and closes it
 * at once, so that tests running in parallel never share one and no connection is left open after a failure.
 * <p>
 * Values are passed as parameters of a {@link PreparedStatement}, never written into the SQL, so test data such as a
 * name with a quote cannot change the query.
 */
public class DbConnection {

    private static final String CONNECT_TIMEOUT_MILLIS = "5000";

    private final DatabaseConfig config;

    public DbConnection(DatabaseConfig config) {
        this.config = config;
    }

    /**
     * Maps the current row of a result.
     */
    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet row) throws SQLException;
    }

    /**
     * Runs the query with the given parameters, in the order of the {@code ?} placeholders, and maps every row.
     *
     * @throws DatabaseException if the database cannot be reached or rejects the query
     */
    public <T> List<T> query(String sql, RowMapper<T> mapper, Object... parameters) {
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) {
                statement.setObject(i + 1, parameters[i]);
            }
            List<T> rows = new ArrayList<>();
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    rows.add(mapper.map(result));
                }
            }
            return rows;
        } catch (SQLException e) {
            throw new DatabaseException("Query failed on " + config.url() + ": " + sql, e);
        }
    }

    private Connection open() throws SQLException {
        Properties properties = new Properties();
        properties.setProperty("user", config.user());
        properties.setProperty("password", config.password());
        properties.setProperty("connectTimeout", CONNECT_TIMEOUT_MILLIS);
        Connection connection = DriverManager.getConnection(config.url(), properties);
        connection.setReadOnly(true);
        return connection;
    }
}
