package com.hans.passwordvault;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VaultStorageTest {
    private static final char[] MASTER = "Master-pw-1!".toCharArray();

    @TempDir
    Path dir;

    private Path file() {
        return dir.resolve("vault.db");
    }

    @Test
    void newDatabaseIsEmpty() {
        assertTrue(new VaultStorage(file(), MASTER).loadAll().isEmpty());
    }

    @Test
    void savedCredentialsComeBackAfterReopening() {
        new VaultStorage(file(), MASTER).save(new Credential("a.com", "hans", "pw-one"));

        List<Credential> loaded = new VaultStorage(file(), MASTER).loadAll();

        assertEquals(1, loaded.size());
        assertEquals("a.com", loaded.get(0).getSite());
        assertEquals("hans", loaded.get(0).getUsername());
        assertEquals("pw-one", loaded.get(0).getPassword());
    }

    @Test
    void passwordIsNotWrittenToTheFileAsPlainText() throws IOException {
        new VaultStorage(file(), MASTER).save(new Credential("a.com", "hans", "hunter-pass"));

        String raw = new String(Files.readAllBytes(file()), StandardCharsets.ISO_8859_1);

        assertFalse(raw.contains("hunter-pass"));
    }

    @Test
    void wrongMasterPasswordIsRejected() {
        new VaultStorage(file(), MASTER);
        assertThrows(IllegalArgumentException.class, () -> new VaultStorage(file(), "wrong".toCharArray()));
    }

    @Test
    void loadAllIsSortedBySiteIgnoringCase() {
        VaultStorage storage = new VaultStorage(file(), MASTER);
        storage.save(new Credential("zoom.us", "hans", "pw"));
        storage.save(new Credential("Amazon.com", "hans", "pw"));
        storage.save(new Credential("bank.com", "hans", "pw"));

        List<Credential> loaded = storage.loadAll();

        assertEquals("Amazon.com", loaded.get(0).getSite());
        assertEquals("zoom.us", loaded.get(2).getSite());
    }

    @Test
    void deleteRemovesTheRowIgnoringCase() {
        VaultStorage storage = new VaultStorage(file(), MASTER);
        storage.save(new Credential("a.com", "hans", "pw"));

        assertTrue(storage.delete("A.COM"));
        assertFalse(storage.delete("a.com"));
        assertTrue(storage.loadAll().isEmpty());
    }

    @Test
    void savingTheSameSiteReplacesIt() {
        VaultStorage storage = new VaultStorage(file(), MASTER);
        storage.save(new Credential("Example.com", "hans", "pw1"));
        storage.save(new Credential("example.com", "other", "pw2"));

        List<Credential> loaded = storage.loadAll();

        assertEquals(1, loaded.size());
        assertEquals("other", loaded.get(0).getUsername());
    }

    @Test
    void updatePasswordSavesNewPasswordAndKeepsTheOldOneInHistory() {
        VaultStorage storage = new VaultStorage(file(), MASTER);
        storage.save(new Credential("a.com", "hans", "old-pw"));
        Instant when = Instant.parse("2026-12-01T10:15:30Z");

        storage.updatePassword(new Credential("a.com", "hans", "new-pw"), "old-pw", when);

        VaultStorage reopened = new VaultStorage(file(), MASTER);
        assertEquals("new-pw", reopened.loadAll().get(0).getPassword());
        List<PasswordHistoryEntry> history = reopened.loadHistory("A.com");
        assertEquals(1, history.size());
        assertEquals("old-pw", history.get(0).password());
        assertEquals(when, history.get(0).changedAt());
    }

    @Test
    void historyIsNewestFirst() {
        VaultStorage storage = new VaultStorage(file(), MASTER);
        storage.save(new Credential("a.com", "hans", "pw1"));
        storage.updatePassword(new Credential("a.com", "hans", "pw2"), "pw1", Instant.now());
        storage.updatePassword(new Credential("a.com", "hans", "pw3"), "pw2", Instant.now());

        List<PasswordHistoryEntry> history = storage.loadHistory("a.com");

        assertEquals("pw2", history.get(0).password());
        assertEquals("pw1", history.get(1).password());
    }

    @Test
    void oldPasswordsAreNotWrittenAsPlainText() throws IOException {
        VaultStorage storage = new VaultStorage(file(), MASTER);
        storage.save(new Credential("a.com", "hans", "first-pw"));
        storage.updatePassword(new Credential("a.com", "hans", "second-pw"), "first-pw", Instant.now());

        String raw = new String(Files.readAllBytes(file()), StandardCharsets.ISO_8859_1);

        assertFalse(raw.contains("first-pw"));
    }

    @Test
    void deletingALoginAlsoDeletesItsHistory() {
        VaultStorage storage = new VaultStorage(file(), MASTER);
        storage.save(new Credential("a.com", "hans", "pw1"));
        storage.updatePassword(new Credential("a.com", "hans", "pw2"), "pw1", Instant.now());

        storage.delete("a.com");

        assertTrue(storage.loadHistory("a.com").isEmpty());
    }

    @Test
    void damagedVaultFileIsReported() throws SQLException {
        new VaultStorage(file(), MASTER);
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file());
                Statement statement = connection.createStatement()) {
            statement.execute("DELETE FROM meta WHERE name = 'verifier'");
        }
        assertThrows(IllegalStateException.class, () -> new VaultStorage(file(), MASTER));
    }

    @Test
    void fileThatIsNotADatabaseIsReported() throws IOException {
        Files.writeString(file(), "this is not a database, just some text that is long enough to have a header");
        assertThrows(IllegalStateException.class, () -> new VaultStorage(file(), MASTER));
    }

    @Test
    void folderThatDoesNotExistIsReported() {
        Path missing = dir.resolve("no-such-folder").resolve("vault.db");
        assertThrows(IllegalStateException.class, () -> new VaultStorage(missing, MASTER));
    }
}
