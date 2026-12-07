package com.orangehrm.models;

import java.nio.file.Path;

/**
 * Job title as entered in Admin > Job > Job Titles.
 *
 * @param specification file attached as the job specification
 */
public record JobTitle(String title, String description, Path specification, String note) {

    public JobTitleRow toRow() {
        return new JobTitleRow(title, description);
    }
}
