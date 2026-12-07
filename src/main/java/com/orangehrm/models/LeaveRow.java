package com.orangehrm.models;

import java.time.LocalDate;

/**
 * One row of the Leave List.
 *
 * @param numberOfDays e.g. "1.00"
 * @param status       status with the days in it, e.g. "Scheduled (1.00)"
 */
public record LeaveRow(LocalDate from, LocalDate to, String employeeName, String leaveType, String numberOfDays,
                       String status, String comments) {
}
