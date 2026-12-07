package com.hans.passwordvault;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** A set of commonly used passwords. A password on this list is always rated weak. */
public class CommonPasswordList {
    private final Set<String> passwords = new HashSet<>();

    /** Loads the list that ships with the app, {@code common-passwords.txt}. */
    public CommonPasswordList() {
        this(loadDefault());
    }

    /**
     * Uses a custom list, mainly for tests.
     *
     * @param passwords the passwords to treat as common
     */
    public CommonPasswordList(Collection<String> passwords) {
        for (String password : passwords) {
            this.passwords.add(password.toLowerCase(Locale.ROOT));
        }
    }

    /**
     * Checks a password against the list, ignoring upper and lower case.
     *
     * @param password the password to look up
     * @return true if it is on the list
     */
    public boolean contains(String password) {
        return password != null && passwords.contains(password.toLowerCase(Locale.ROOT));
    }

    private static List<String> loadDefault() {
        try (InputStream in = CommonPasswordList.class.getResourceAsStream("/common-passwords.txt")) {
            if (in == null) {
                throw new IllegalStateException("common-passwords.txt is missing");
            }
            return new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .lines().map(String::trim).filter(line -> !line.isEmpty()).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
