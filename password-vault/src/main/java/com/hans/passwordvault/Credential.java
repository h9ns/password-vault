package com.hans.passwordvault;

/** One saved login: a site, a username and a password. A credential never changes after it is created. */
public class Credential {
    private final String site;
    private final String username;
    private final String password;

    /**
     * Creates a login. The site and username are trimmed; the password is kept exactly as typed.
     *
     * @param site     the website or app name, must not be blank
     * @param username the account name, must not be blank
     * @param password the password, must not be empty
     * @throws IllegalArgumentException if any value is missing
     */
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

    /**
     * Returns the site name.
     *
     * @return the site name
     */
    public String getSite() {
        return site;
    }

    /**
     * Returns the username.
     *
     * @return the username
     */
    public String getUsername() {
        return username;
    }

    /**
     * Returns the password.
     *
     * @return the password
     */
    public String getPassword() {
        return password;
    }

    /**
     * Returns the site and username. The password is left out so it never ends up in a log.
     *
     * @return text such as {@code github.com (hans)}
     */
    @Override
    public String toString() {
        return site + " (" + username + ")";
    }
}
