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

public class CommonPasswordList {
    private final Set<String> passwords = new HashSet<>();

    public CommonPasswordList() {
        this(loadDefault());
    }

    public CommonPasswordList(Collection<String> passwords) {
        for (String password : passwords) {
            this.passwords.add(password.toLowerCase(Locale.ROOT));
        }
    }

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
