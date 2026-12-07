package com.orangehrm.models;

/**
 * Status of leave, as the "Show Leave with Status" filter of the Leave List names it.
 */
public enum LeaveStatus {
    REJECTED("Rejected"),
    CANCELLED("Cancelled"),
    PENDING_APPROVAL("Pending Approval"),
    SCHEDULED("Scheduled"),
    TAKEN("Taken");

    private final String label;

    LeaveStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /**
     * Status as the Status column shows it, with the number of days, e.g. "Scheduled (1.00)".
     */
    public String withDays(String days) {
        return label + " (" + days + ")";
    }
}
