package com.hans.passwordvault;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Holds all saved logins, sorted by site. Every change is written to the encrypted database right away,
 * so nothing is lost when the app closes.
 */
public class Vault {
    private static final Comparator<Credential> BY_SITE =
            Comparator.comparing(Credential::getSite, String.CASE_INSENSITIVE_ORDER);

    private final VaultStorage storage;
    private final List<Credential> credentials;

    /**
     * Opens the vault and loads everything that was saved before.
     *
     * @param storage where logins are saved
     * @throws NullPointerException if storage is null
     */
    public Vault(VaultStorage storage) {
        this.storage = Objects.requireNonNull(storage);
        this.credentials = new ArrayList<>(storage.loadAll());
        credentials.sort(BY_SITE);
    }

    /**
     * Saves a new login.
     *
     * @param credential the login to add
     * @throws IllegalArgumentException if a login for the same site is already saved (ignoring case)
     * @throws NullPointerException     if credential is null
     */
    public void add(Credential credential) {
        Objects.requireNonNull(credential);
        if (findBySite(credential.getSite()).isPresent()) {
            throw new IllegalArgumentException(credential.getSite() + " is already saved");
        }
        storage.save(credential);
        credentials.add(credential);
        credentials.sort(BY_SITE);
    }

    /**
     * Deletes the login for a site, ignoring upper and lower case.
     *
     * @param site the site name
     * @return true if a login was removed
     */
    public boolean remove(String site) {
        Optional<Credential> found = findBySite(site);
        if (found.isEmpty()) {
            return false;
        }
        storage.delete(found.get().getSite());
        credentials.remove(found.get());
        return true;
    }

    /**
     * Looks up a login by site, ignoring upper and lower case and spaces around the name.
     *
     * @param site the site name
     * @return the login, or empty if there is none
     */
    public Optional<Credential> findBySite(String site) {
        if (site == null) {
            return Optional.empty();
        }
        return credentials.stream().filter(c -> c.getSite().equalsIgnoreCase(site.trim())).findFirst();
    }

    /**
     * Returns all saved logins.
     *
     * @return an unmodifiable copy of the logins, sorted by site
     */
    public List<Credential> getAll() {
        return List.copyOf(credentials);
    }

    /**
     * Finds the logins whose password is rated weak.
     *
     * @param checker the checker used to rate passwords
     * @return the weak logins, sorted by site
     */
    public List<Credential> getWeak(PasswordStrengthChecker checker) {
        return credentials.stream().filter(c -> checker.check(c.getPassword()) == Strength.WEAK).toList();
    }

    /**
     * Changes the password of a saved login and keeps the old password in its history.
     * A password that this login has used before cannot be used again.
     *
     * @param site        the site name, ignoring upper and lower case
     * @param newPassword the new password, must not be empty
     * @throws IllegalArgumentException if the site is not saved, the password is empty,
     *                                  or the password was already used for this site
     */
    public void updatePassword(String site, String newPassword) {
        Credential current = findBySite(site)
                .orElseThrow(() -> new IllegalArgumentException(site + " is not saved"));
        Credential updated = new Credential(current.getSite(), current.getUsername(), newPassword);
        boolean usedBefore = newPassword.equals(current.getPassword())
                || storage.loadHistory(current.getSite()).stream().anyMatch(e -> e.password().equals(newPassword));
        if (usedBefore) {
            throw new IllegalArgumentException("That password was already used for " + current.getSite());
        }
        storage.updatePassword(updated, current.getPassword(), Instant.now());
        credentials.set(credentials.indexOf(current), updated);
    }

    /**
     * Returns the earlier passwords of a login, newest first.
     *
     * @param site the site name, ignoring upper and lower case
     * @return the history, empty if the site is not saved or its password was never changed
     */
    public List<PasswordHistoryEntry> getHistory(String site) {
        return findBySite(site).map(c -> storage.loadHistory(c.getSite())).orElse(List.of());
    }

    /**
     * Finds the logins that share their password with at least one other login.
     *
     * @return the logins with a reused password, sorted by site
     */
    public List<Credential> getReused() {
        Map<String, Long> uses = credentials.stream()
                .collect(Collectors.groupingBy(Credential::getPassword, Collectors.counting()));
        return credentials.stream().filter(c -> uses.get(c.getPassword()) > 1).toList();
    }

    /**
     * Finds the logins whose site or username contains the text, ignoring upper and lower case.
     *
     * @param text the text to look for; blank or null returns every login
     * @return the matching logins, sorted by site
     */
    public List<Credential> search(String text) {
        if (text == null || text.isBlank()) {
            return getAll();
        }
        String needle = text.trim().toLowerCase(Locale.ROOT);
        return credentials.stream()
                .filter(c -> c.getSite().toLowerCase(Locale.ROOT).contains(needle)
                        || c.getUsername().toLowerCase(Locale.ROOT).contains(needle))
                .toList();
    }
}
