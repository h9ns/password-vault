package com.hans.passwordvault;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VaultTest {
    private static final char[] MASTER = "Master-pw-1!".toCharArray();

    @TempDir
    Path dir;

    private Vault open() {
        return new Vault(new VaultStorage(dir.resolve("vault.db"), MASTER));
    }

    @Test
    void addedLoginsAreStillThereAfterARestart() {
        open().add(new Credential("a.com", "hans", "pw"));

        List<Credential> all = open().getAll();

        assertEquals(1, all.size());
        assertEquals("pw", all.get(0).getPassword());
    }

    @Test
    void loginsAreSortedBySite() {
        Vault vault = open();
        vault.add(new Credential("zoom.us", "hans", "pw"));
        vault.add(new Credential("Amazon.com", "hans", "pw"));

        assertEquals("Amazon.com", vault.getAll().get(0).getSite());
    }

    @Test
    void duplicateSiteIsRejectedIgnoringCase() {
        Vault vault = open();
        vault.add(new Credential("a.com", "hans", "pw"));

        assertThrows(IllegalArgumentException.class, () -> vault.add(new Credential("A.COM", "x", "y")));
        assertEquals(1, vault.getAll().size());
    }

    @Test
    void removeDeletesTheLoginAndSavesTheChange() {
        Vault vault = open();
        vault.add(new Credential("a.com", "hans", "pw"));

        assertTrue(vault.remove("A.com"));
        assertFalse(vault.remove("a.com"));
        assertTrue(open().getAll().isEmpty());
    }

    @Test
    void findBySiteIgnoresCaseAndSpaces() {
        Vault vault = open();
        vault.add(new Credential("a.com", "hans", "pw"));

        assertEquals("hans", vault.findBySite("  A.COM ").orElseThrow().getUsername());
        assertTrue(vault.findBySite("missing.com").isEmpty());
        assertTrue(vault.findBySite(null).isEmpty());
    }

    @Test
    void getAllReturnsACopyThatCannotBeChanged() {
        Vault vault = open();
        List<Credential> all = vault.getAll();
        assertThrows(UnsupportedOperationException.class, () -> all.add(new Credential("a.com", "b", "c")));
    }

    @Test
    void getWeakReturnsOnlyWeakPasswords() {
        Vault vault = open();
        vault.add(new Credential("weak.com", "hans", "password"));
        vault.add(new Credential("strong.com", "hans", new PasswordGenerator().generate(16)));

        List<Credential> weak = vault.getWeak(new PasswordStrengthChecker(new CommonPasswordList()));

        assertEquals(1, weak.size());
        assertEquals("weak.com", weak.get(0).getSite());
    }

    @Test
    void rejectsNullInputs() {
        assertThrows(NullPointerException.class, () -> new Vault(null));
        Vault vault = open();
        assertThrows(NullPointerException.class, () -> vault.add(null));
    }
}
