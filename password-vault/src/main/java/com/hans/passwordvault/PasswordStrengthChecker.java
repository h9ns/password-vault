package com.hans.passwordvault;

import java.util.Objects;

public class PasswordStrengthChecker {
    private final CommonPasswordList commonPasswords;

    public PasswordStrengthChecker(CommonPasswordList commonPasswords) {
        this.commonPasswords = Objects.requireNonNull(commonPasswords);
    }

    public boolean isCommon(String password) {
        return commonPasswords.contains(password);
    }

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
