package com.orangehrm.db;

import java.sql.SQLException;

/**
 * A query could not be run. The cause tells why, e.g. that the database could not be reached.
 */
public class DatabaseException extends RuntimeException {

    public DatabaseException(String message, SQLException cause) {
        super(message, cause);
    }
}
