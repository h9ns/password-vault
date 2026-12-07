package com.hans.passwordvault;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PasswordGenerator {
    public static final int MIN_LENGTH = 12;

    private static final String LOWER = "abcdefghijkmnopqrstuvwxyz";
    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String DIGITS = "23456789";
    private static final String SYMBOLS = "!@#$%^&*()-_=+[]{}?";
    private static final String ALL = LOWER + UPPER + DIGITS + SYMBOLS;

    private final SecureRandom random = new SecureRandom();

    public PasswordGenerator() {
        // nothing else to set up
    }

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
