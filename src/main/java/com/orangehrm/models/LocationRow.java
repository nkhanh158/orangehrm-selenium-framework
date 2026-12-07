package com.orangehrm.models;

/**
 * One row of the Locations table, as displayed.
 */
public record LocationRow(String name, String city, String country, String phone, String numberOfEmployees) {
}
