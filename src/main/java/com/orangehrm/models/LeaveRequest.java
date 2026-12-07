package com.orangehrm.models;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Leave of full days from {@code from} to {@code to}, as applied for by an employee or assigned by an Admin.
 */
public record LeaveRequest(String leaveType, LocalDate from, LocalDate to, String comment) {

    public LeaveRequest {
        Objects.requireNonNull(leaveType, "leaveType");
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        comment = Objects.requireNonNullElse(comment, "");
        if (to.isBefore(from)) {
            throw new IllegalArgumentException("Leave ends before it starts: " + from + " to " + to);
        }
    }

    /**
     * Leave of one full day.
     */
    public static LeaveRequest oneDay(String leaveType, LocalDate date, String comment) {
        return new LeaveRequest(leaveType, date, date, comment);
    }
}
