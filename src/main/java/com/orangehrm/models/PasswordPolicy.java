package com.orangehrm.models;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Password strength rules of an environment. OrangeHRM lets an administrator configure them, so the demo and a
 * fresh installation differ. Each required character class is required once.
 */
public record PasswordPolicy(int minLength, Set<CharacterClass> required) {

    public enum CharacterClass {
        UPPERCASE("upper-case letter", 'A'),
        LOWERCASE("lower-case letter", 'b'),
        NUMBER("number", '1'),
        SPECIAL("special character", '#');

        private final String label;
        private final char example;

        CharacterClass(String label, char example) {
            this.label = label;
            this.example = example;
        }

        public String label() {
            return label;
        }

        public static CharacterClass from(String value) {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        }
    }

    public PasswordPolicy {
        if (minLength <= required.size()) {
            throw new IllegalArgumentException("Minimum length " + minLength + " is too short for " + required);
        }
        // EnumSet keeps the declaration order, so test cases are generated in a stable order.
        EnumSet<CharacterClass> copy = EnumSet.noneOf(CharacterClass.class);
        copy.addAll(required);
        required = Collections.unmodifiableSet(copy);
    }

    /**
     * Parses a comma separated list such as {@code "lowercase,number"}.
     */
    public static PasswordPolicy of(int minLength, String requiredCharacters) {
        Set<CharacterClass> required = Arrays.stream(requiredCharacters.split(","))
                .filter(value -> !value.isBlank())
                .map(CharacterClass::from)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(CharacterClass.class)));
        return new PasswordPolicy(minLength, required);
    }

    /**
     * A password one character too short that meets every other rule.
     */
    public String tooShortPassword() {
        return build(null, minLength - 1);
    }

    /**
     * A password that meets every rule except the given character class.
     */
    public String passwordWithout(CharacterClass missing) {
        return build(missing, minLength + 2);
    }

    private String build(CharacterClass missing, int length) {
        StringBuilder password = new StringBuilder();
        required.stream().filter(c -> c != missing).forEach(c -> password.append(c.example));
        char filler = missing == CharacterClass.LOWERCASE ? 'X' : 'x';
        while (password.length() < length) {
            password.append(filler);
        }
        return password.toString();
    }
}
