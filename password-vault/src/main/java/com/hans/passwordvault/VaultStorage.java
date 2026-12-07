package com.hans.passwordvault;

import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Saves credentials in a SQLite database file. Passwords are encrypted before they are written,
 * so the file cannot be read without the master password.
 */
public class VaultStorage {
    private static final String VERIFIER_TEXT = "password-vault";

    private final String url;
    private final EncryptionService crypto;

    /**
     * Opens the database file, or creates it the first time with a new random salt.
     *
     * @param dbFile         the SQLite file
     * @param masterPassword the master password; the caller should clear the array afterwards
     * @throws IllegalArgumentException if the file already exists and the master password is wrong
     * @throws IllegalStateException    if the file cannot be opened or is damaged
     */
    public VaultStorage(Path dbFile, char[] masterPassword) {
        this.url = "jdbc:sqlite:" + dbFile.toAbsolutePath();
        try (Connection connection = open()) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE IF NOT EXISTS meta (name TEXT PRIMARY KEY, value TEXT NOT NULL)");
                statement.execute("CREATE TABLE IF NOT EXISTS credentials (site TEXT PRIMARY KEY COLLATE NOCASE,"
                        + " username TEXT NOT NULL, password TEXT NOT NULL)");
                statement.execute("CREATE TABLE IF NOT EXISTS password_history (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                        + " site TEXT NOT NULL COLLATE NOCASE, password TEXT NOT NULL, changed_at TEXT NOT NULL)");
            }
            String savedSalt = getMeta(connection, "salt");
            if (savedSalt == null) {
                byte[] salt = EncryptionService.newSalt();
                this.crypto = new EncryptionService(masterPassword, salt);
                setMeta(connection, "salt", Base64.getEncoder().encodeToString(salt));
                setMeta(connection, "verifier", crypto.encrypt(VERIFIER_TEXT));
            } else {
                this.crypto = new EncryptionService(masterPassword, Base64.getDecoder().decode(savedSalt));
                checkMasterPassword(getMeta(connection, "verifier"));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not open the vault file", e);
        }
    }

    /**
     * Loads every saved credential with its password decrypted, sorted by site.
     *
     * @return the saved credentials
     * @throws IllegalStateException if the database cannot be read
     */
    public List<Credential> loadAll() {
        List<Credential> found = new ArrayList<>();
        try (Connection connection = open();
                Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery(
                        "SELECT site, username, password FROM credentials ORDER BY site COLLATE NOCASE")) {
            while (rows.next()) {
                found.add(new Credential(rows.getString(1), rows.getString(2), crypto.decrypt(rows.getString(3))));
            }
        } catch (SQLException | GeneralSecurityException e) {
            throw new IllegalStateException("Could not read the vault", e);
        }
        return found;
    }

    /**
     * Saves a credential, replacing the one for the same site if there is one.
     *
     * @param credential the login to save
     * @throws IllegalStateException if the database cannot be written
     */
    public void save(Credential credential) {
        try (Connection connection = open()) {
            insert(connection, credential);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not save the login", e);
        }
    }

    /**
     * Deletes the credential for a site, ignoring upper and lower case.
     *
     * @param site the site name
     * @return true if a credential was deleted
     * @throws IllegalStateException if the database cannot be written
     */
    public boolean delete(String site) {
        try (Connection connection = open();
                PreparedStatement statement = connection.prepareStatement("DELETE FROM credentials WHERE site = ?")) {
            statement.setString(1, site);
            try (PreparedStatement history = connection.prepareStatement(
                    "DELETE FROM password_history WHERE site = ?")) {
                history.setString(1, site);
                history.executeUpdate();
            }
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not delete the login", e);
        }
    }

    /**
     * Saves a new password for a credential and keeps the old password in its history.
     * Both changes are made in one transaction, so either both are saved or neither is.
     *
     * @param updated     the credential with the new password
     * @param oldPassword the password being replaced
     * @param changedAt   when the change happened
     * @throws IllegalStateException if the database cannot be written
     */
    public void updatePassword(Credential updated, String oldPassword, Instant changedAt) {
        try (Connection connection = open()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO password_history (site, password, changed_at) VALUES (?, ?, ?)")) {
                statement.setString(1, updated.getSite());
                statement.setString(2, crypto.encrypt(oldPassword));
                statement.setString(3, changedAt.toString());
                statement.executeUpdate();
                insert(connection, updated);
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not change the password", e);
        }
    }

    /**
     * Loads the earlier passwords of a site, newest first.
     *
     * @param site the site name, ignoring upper and lower case
     * @return the history entries, empty if there are none
     * @throws IllegalStateException if the database cannot be read
     */
    public List<PasswordHistoryEntry> loadHistory(String site) {
        List<PasswordHistoryEntry> history = new ArrayList<>();
        try (Connection connection = open();
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT password, changed_at FROM password_history WHERE site = ? ORDER BY id DESC")) {
            statement.setString(1, site);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    history.add(new PasswordHistoryEntry(crypto.decrypt(rows.getString(1)),
                            Instant.parse(rows.getString(2))));
                }
            }
        } catch (SQLException | GeneralSecurityException e) {
            throw new IllegalStateException("Could not read the password history", e);
        }
        return history;
    }

    private void checkMasterPassword(String verifier) {
        if (verifier == null) {
            throw new IllegalStateException("The vault file is damaged");
        }
        try {
            if (!VERIFIER_TEXT.equals(crypto.decrypt(verifier))) {
                throw new IllegalArgumentException("Wrong master password");
            }
        } catch (GeneralSecurityException e) {
            throw new IllegalArgumentException("Wrong master password", e);
        }
    }

    private void insert(Connection connection, Credential credential) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT OR REPLACE INTO credentials (site, username, password) VALUES (?, ?, ?)")) {
            statement.setString(1, credential.getSite());
            statement.setString(2, credential.getUsername());
            statement.setString(3, crypto.encrypt(credential.getPassword()));
            statement.executeUpdate();
        }
    }

    private Connection open() throws SQLException {
        return DriverManager.getConnection(url);
    }

    private static String getMeta(Connection connection, String name) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT value FROM meta WHERE name = ?")) {
            statement.setString(1, name);
            try (ResultSet row = statement.executeQuery()) {
                return row.next() ? row.getString(1) : null;
            }
        }
    }

    private static void setMeta(Connection connection, String name, String value) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT OR REPLACE INTO meta (name, value) VALUES (?, ?)")) {
            statement.setString(1, name);
            statement.setString(2, value);
            statement.executeUpdate();
        }
    }
}
