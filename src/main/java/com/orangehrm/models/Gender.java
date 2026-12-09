package com.orangehrm.models;

import java.util.Arrays;

public enum Gender {
    MALE("Male", 1),
    FEMALE("Female", 2);

    private final String label;
    private final int code;

    Gender(String label, int code) {
        this.label = label;
        this.code = code;
    }

    /**
     * Text of the radio button in the UI.
     */
    public String label() {
        return label;
    }

    /**
     * The number that stands for the gender in the API and in the database.
     *
     * @return the gender, or {@code null} for {@code null}, which means not set
     * @throws IllegalArgumentException for a number that stands for no gender
     */
    public static Gender fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        return Arrays.stream(values())
                .filter(gender -> gender.code == code)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown gender code " + code));
    }
}
