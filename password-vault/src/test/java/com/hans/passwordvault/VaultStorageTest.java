package com.hans.passwordvault;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
}
