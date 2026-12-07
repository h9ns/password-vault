package com.hans.passwordvault;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class PasswordStrengthCheckerTest {
    private final PasswordStrengthChecker checker = new PasswordStrengthChecker(new CommonPasswordList());

    @Test
    void commonPasswordScoresZeroAndIsWeak() {
        assertTrue(checker.isCommon("letmein"));
        assertEquals(0, checker.score("password"));
        assertEquals(Strength.WEAK, checker.check("PASSWORD"));
    }

    @Test
    void emptyAndNullAreWeak() {
        assertEquals(0, checker.score(""));
        assertEquals(0, checker.score(null));
        assertEquals(Strength.WEAK, checker.check(null));
    }

    @Test
    void shortSimplePasswordIsWeak() {
        assertEquals(1, checker.score("abcdefg"));
        assertEquals(2, checker.score("abcdefgh"));
        assertEquals(Strength.WEAK, checker.check("abcdefgh"));
    }

    @Test
    void eightCharactersWithMixIsFair() {
        assertEquals(4, checker.score("Abcdefg1"));
        assertEquals(Strength.FAIR, checker.check("Abcdefg1"));
    }

    @Test
    void longMixedPasswordIsStrong() {
        assertEquals(6, checker.score("Tr0ub4dor&3x"));
        assertEquals(Strength.STRONG, checker.check("Tr0ub4dor&3x"));
        assertEquals(7, checker.score("Tr0ub4dor&3xyzAB"));
    }

    @Test
    void passwordNotOnTheListIsNotCommon() {
        assertFalse(checker.isCommon("xK9#mQ2$vL7!"));
    }

    @Test
    void usesTheListItIsGiven() {
        PasswordStrengthChecker custom = new PasswordStrengthChecker(new CommonPasswordList(List.of("Tr0ub4dor&3x")));
        assertEquals(Strength.WEAK, custom.check("Tr0ub4dor&3x"));
    }

    @Test
    void requiresAList() {
        assertThrows(NullPointerException.class, () -> new PasswordStrengthChecker(null));
    }
}
