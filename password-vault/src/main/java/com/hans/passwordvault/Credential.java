package com.hans.passwordvault;

public class Credential {
    private final String site;
    private final String username;
    private final String password;

    public Credential(String site, String username, String password) {
        if (site == null || site.isBlank()) {
            throw new IllegalArgumentException("Site is required");
        }
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username is required");
        }
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Password is required");
        }
        this.site = site.trim();
        this.username = username.trim();
        this.password = password;
    }

    public String getSite() {
        return site;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    @Override
    public String toString() {
        return site + " (" + username + ")";
    }
}
