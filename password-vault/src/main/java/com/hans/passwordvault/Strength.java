package com.hans.passwordvault;

/** How strong a password is, from {@link PasswordStrengthChecker#check(String)}. */
public enum Strength {
    /** Easy to guess: short, simple or on the common password list. */
    WEAK,
    /** Acceptable, but could be longer or use more kinds of characters. */
    FAIR,
    /** Long and uses many kinds of characters. */
    STRONG
}
