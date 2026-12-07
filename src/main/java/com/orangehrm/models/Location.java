package com.orangehrm.models;

/**
 * Location as entered in Admin > Organization > Locations. Only the fields the tests use; the form has more.
 *
 * @param country country name as listed in OrangeHRM, e.g. "Viet Nam"
 */
public record Location(String name, String city, String country) {

    /**
     * Row of a location that has no phone number and no employees.
     */
    public LocationRow toRow() {
        return new LocationRow(name, city, country, "", "0");
    }
}
