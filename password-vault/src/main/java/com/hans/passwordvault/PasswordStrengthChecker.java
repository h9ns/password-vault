package com.hans.passwordvault;

import java.util.Objects;

/** Rates passwords by length, the kinds of characters used, and a list of common passwords. */
public class PasswordStrengthChecker {
    private final CommonPasswordList commonPasswords;

    /**
     * Creates a checker.
     *
     * @param commonPasswords the list used to reject common passwords
     * @throws NullPointerException if the list is null
     */
    public PasswordStrengthChecker(CommonPasswordList commonPasswords) {
        this.commonPasswords = Objects.requireNonNull(commonPasswords);
    }

    /**
     * Checks if a password is on the common password list.
     *
     * @param password the password to test
     * @return true if it is common
     */
    public boolean isCommon(String password) {
        return commonPasswords.contains(password);
    }

    /**
     * Gives a password points: 1 each for reaching 8, 12 and 16 characters, and 1 each for
     * containing a lowercase letter, an uppercase letter, a digit and a symbol.
     * A common, empty or null password gets 0.
     *
     * @param password the password to score
     * @return a score from 0 to 7
     */
    public int score(String password) {
        if (password == null || password.isEmpty() || isCommon(password)) {
            return 0;
        }
        int score = 0;
        if (password.length() >= 8) {
            score++;
        }
        if (password.length() >= 12) {
            score++;
        }
        if (password.length() >= 16) {
            score++;
        }
        if (password.chars().anyMatch(Character::isLowerCase)) {
            score++;
        }
        if (password.chars().anyMatch(Character::isUpperCase)) {
            score++;
        }
        if (password.chars().anyMatch(Character::isDigit)) {
            score++;
        }
        if (password.chars().anyMatch(c -> !Character.isLetterOrDigit(c))) {
            score++;
        }
        return score;
    }

    /**
     * Turns the score into a rating: 0 to 3 is weak, 4 or 5 is fair, 6 or 7 is strong.
     *
     * @param password the password to rate
     * @return the strength
     */
    public Strength check(String password) {
        int score = score(password);
        if (score <= 3) {
            return Strength.WEAK;
        }
        if (score <= 5) {
            return Strength.FAIR;
        }
        return Strength.STRONG;
    }
}
