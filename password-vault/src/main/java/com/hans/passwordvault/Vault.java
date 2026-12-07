package com.hans.passwordvault;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class Vault {
    private static final Comparator<Credential> BY_SITE =
            Comparator.comparing(Credential::getSite, String.CASE_INSENSITIVE_ORDER);

    private final VaultStorage storage;
    private final List<Credential> credentials;

    public Vault(VaultStorage storage) {
        this.storage = Objects.requireNonNull(storage);
        this.credentials = new ArrayList<>(storage.loadAll());
        credentials.sort(BY_SITE);
    }

    public void add(Credential credential) {
        Objects.requireNonNull(credential);
        if (findBySite(credential.getSite()).isPresent()) {
            throw new IllegalArgumentException(credential.getSite() + " is already saved");
        }
        storage.save(credential);
        credentials.add(credential);
        credentials.sort(BY_SITE);
    }

    public boolean remove(String site) {
        Optional<Credential> found = findBySite(site);
        if (found.isEmpty()) {
            return false;
        }
        storage.delete(found.get().getSite());
        credentials.remove(found.get());
        return true;
    }

    public Optional<Credential> findBySite(String site) {
        if (site == null) {
            return Optional.empty();
        }
        return credentials.stream().filter(c -> c.getSite().equalsIgnoreCase(site.trim())).findFirst();
    }

    public List<Credential> getAll() {
        return List.copyOf(credentials);
    }

    public List<Credential> getWeak(PasswordStrengthChecker checker) {
        return credentials.stream().filter(c -> checker.check(c.getPassword()) == Strength.WEAK).toList();
    }
}
