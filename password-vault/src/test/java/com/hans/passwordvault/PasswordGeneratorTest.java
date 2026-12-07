package com.hans.passwordvault;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordGeneratorTest {
    private final PasswordGenerator generator = new PasswordGenerator();
    private final PasswordStrengthChecker checker = new PasswordStrengthChecker(new CommonPasswordList());

    @Test
    void makesPasswordOfRequestedLength() {
        assertEquals(PasswordGenerator.MIN_LENGTH, generator.generate(PasswordGenerator.MIN_LENGTH).length());
        assertEquals(30, generator.generate(30).length());
    }

    @Test
    void alwaysHasEveryKindOfCharacterAndRatesStrong() {
        for (int i = 0; i < 100; i++) {
            String password = generator.generate(PasswordGenerator.MIN_LENGTH);
            assertTrue(password.chars().anyMatch(Character::isLowerCase));
            assertTrue(password.chars().anyMatch(Character::isUpperCase));
            assertTrue(password.chars().anyMatch(Character::isDigit));
            assertTrue(password.chars().anyMatch(c -> !Character.isLetterOrDigit(c)));
            assertEquals(Strength.STRONG, checker.check(password));
        }
    }

    @Test
    void leavesOutCharactersThatAreEasyToConfuse() {
        String many = generator.generate(500);
        assertTrue(many.chars().noneMatch(c -> "lIO01".indexOf(c) >= 0));
    }

    @Test
    void twoPasswordsDiffer() {
        assertNotEquals(generator.generate(20), generator.generate(20));
    }

    @Test
    void rejectsLengthBelowMinimum() {
        assertThrows(IllegalArgumentException.class, () -> generator.generate(PasswordGenerator.MIN_LENGTH - 1));
    }
}
