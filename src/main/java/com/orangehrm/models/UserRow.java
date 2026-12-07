package com.orangehrm.models;

/**
 * One row of the users table in Admin > User Management, as displayed.
 */
public record UserRow(String username, String role, String employeeName, String status) {
}
