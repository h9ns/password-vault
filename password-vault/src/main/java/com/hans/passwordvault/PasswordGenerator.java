package com.hans.passwordvault;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Makes random passwords that always rate as strong. */
public class PasswordGenerator {
    /** The shortest password this class will make. */
    public static final int MIN_LENGTH = 12;

    private static final String LOWER = "abcdefghijkmnopqrstuvwxyz";
    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String DIGITS = "23456789";
    private static final String SYMBOLS = "!@#$%^&*()-_=+[]{}?";
    private static final String ALL = LOWER + UPPER + DIGITS + SYMBOLS;

    private final SecureRandom random = new SecureRandom();

    /** Creates a generator that picks characters with {@link SecureRandom}. */
    public PasswordGenerator() {
        // nothing else to set up
    }

    /**
     * Makes a password with at least one lowercase letter, one uppercase letter, one digit and one symbol.
     * Characters that are easy to confuse (l, I, O, 0, 1) are left out.
     *
     * @param length how many characters, at least {@link #MIN_LENGTH}
     * @return the new password
     * @throws IllegalArgumentException if the length is too short
     */
    public String generate(int length) {
        if (length < MIN_LENGTH) {
            throw new IllegalArgumentException("Length must be at least " + MIN_LENGTH);
        }
        List<Character> chars = new ArrayList<>();
        for (String set : new String[] {LOWER, UPPER, DIGITS, SYMBOLS}) {
            chars.add(pick(set));
        }
        while (chars.size() < length) {
            chars.add(pick(ALL));
        }
        Collections.shuffle(chars, random);
        StringBuilder password = new StringBuilder(length);
        chars.forEach(password::append);
        return password.toString();
    }

    private char pick(String characters) {
        return characters.charAt(random.nextInt(characters.length()));
    }
}
