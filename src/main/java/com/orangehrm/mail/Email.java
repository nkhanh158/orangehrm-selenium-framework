package com.orangehrm.mail;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * An email caught by the mail catcher, with its plain text body.
 */
public record Email(String id, List<String> recipients, String subject, String text) {

    private static final Pattern LINK = Pattern.compile("https?://\\S+");

    /**
     * The first link in the body that starts with {@code prefix}.
     */
    public Optional<String> findLink(String prefix) {
        Matcher matcher = LINK.matcher(text);
        while (matcher.find()) {
            if (matcher.group().startsWith(prefix)) {
                return Optional.of(matcher.group());
            }
        }
        return Optional.empty();
    }

    /**
     * Leaves out the body, which can hold secrets such as a password reset link.
     */
    @Override
    public String toString() {
        return "Email[subject=" + subject + ", recipients=" + recipients + "]";
    }
}
