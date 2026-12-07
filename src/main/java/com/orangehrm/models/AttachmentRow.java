package com.orangehrm.models;

/**
 * One row of an Attachments table in an employee's details, without the columns that depend on when and by whom the
 * file was added.
 */
public record AttachmentRow(String fileName, String description, String type) {
}
