package com.orangehrm.models;

import com.orangehrm.models.PasswordPolicy.CharacterClass;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Set;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertThrows;
import static org.testng.Assert.assertTrue;

@Feature("Framework")
@Story("Test data")
@Test(groups = "framework")
public class PasswordPolicyTest {

    private static final PasswordPolicy STRICT = PasswordPolicy.of(8, "uppercase, lowercase, number, special");

    @Test
    public void shouldParseRequiredCharactersInDeclarationOrder() {
        PasswordPolicy policy = PasswordPolicy.of(7, "number,lowercase");

        assertEquals(policy.minLength(), 7);
        assertEquals(List.copyOf(policy.required()), List.of(CharacterClass.LOWERCASE, CharacterClass.NUMBER));
    }

    @Test
    public void shouldMakeTooShortPasswordThatMeetsEveryOtherRule() {
        String password = STRICT.tooShortPassword();

        assertEquals(password.length(), 7);
        assertTrue(meetsCharacterRules(password, STRICT.required()), password);
    }

    @Test
    public void shouldMakePasswordThatBreaksOnlyTheGivenRule() {
        for (CharacterClass missing : STRICT.required()) {
            String password = STRICT.passwordWithout(missing);

            assertTrue(password.length() >= STRICT.minLength(), password);
            assertFalse(contains(password, missing), missing + " should be missing from " + password);
            assertTrue(STRICT.required().stream().filter(c -> c != missing).allMatch(c -> contains(password, c)),
                    "Every other class should be present in " + password);
        }
    }

    @Test
    public void shouldRejectUnknownCharacterClass() {
        assertThrows(IllegalArgumentException.class, () -> PasswordPolicy.of(8, "emoji"));
    }

    @Test
    public void shouldRejectMinimumLengthTooShortForRequiredClasses() {
        assertThrows(IllegalArgumentException.class, () -> PasswordPolicy.of(4, "uppercase,lowercase,number,special"));
    }

    private static boolean meetsCharacterRules(String password, Set<CharacterClass> required) {
        return required.stream().allMatch(c -> contains(password, c));
    }

    private static boolean contains(String password, CharacterClass characterClass) {
        return password.chars().anyMatch(ch -> switch (characterClass) {
            case UPPERCASE -> Character.isUpperCase(ch);
            case LOWERCASE -> Character.isLowerCase(ch);
            case NUMBER -> Character.isDigit(ch);
            case SPECIAL -> !Character.isLetterOrDigit(ch);
        });
    }
}
