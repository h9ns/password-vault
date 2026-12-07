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

    @Test
    void updatePasswordChangesThePasswordAndKeepsTheUsername() {
        open().add(new Credential("a.com", "hans", "Old-pw-1!"));

        open().updatePassword("A.COM", "New-pw-2@");

        Credential saved = open().findBySite("a.com").orElseThrow();
        assertEquals("New-pw-2@", saved.getPassword());
        assertEquals("hans", saved.getUsername());
    }

    @Test
    void updatePasswordKeepsTheOldPasswordInHistory() {
        Vault vault = open();
        vault.add(new Credential("a.com", "hans", "Old-pw-1!"));

        vault.updatePassword("a.com", "New-pw-2@");
        vault.updatePassword("a.com", "Newer-pw-3#");

        List<PasswordHistoryEntry> history = open().getHistory("a.com");
        assertEquals(2, history.size());
        assertEquals("New-pw-2@", history.get(0).password());
        assertEquals("Old-pw-1!", history.get(1).password());
    }

    @Test
    void updatePasswordRejectsTheCurrentPassword() {
        Vault vault = open();
        vault.add(new Credential("a.com", "hans", "Old-pw-1!"));

        assertThrows(IllegalArgumentException.class, () -> vault.updatePassword("a.com", "Old-pw-1!"));
    }

    @Test
    void updatePasswordRejectsAPasswordFromTheHistory() {
        Vault vault = open();
        vault.add(new Credential("a.com", "hans", "Old-pw-1!"));
        vault.updatePassword("a.com", "New-pw-2@");

        assertThrows(IllegalArgumentException.class, () -> vault.updatePassword("a.com", "Old-pw-1!"));
        assertEquals("New-pw-2@", vault.findBySite("a.com").orElseThrow().getPassword());
    }

    @Test
    void updatePasswordRejectsUnknownSiteAndEmptyPassword() {
        Vault vault = open();
        vault.add(new Credential("a.com", "hans", "Old-pw-1!"));

        assertThrows(IllegalArgumentException.class, () -> vault.updatePassword("missing.com", "New-pw-2@"));
        assertThrows(IllegalArgumentException.class, () -> vault.updatePassword("a.com", ""));
    }

    @Test
    void historyIsEmptyForANewLoginOrAnUnknownSite() {
        Vault vault = open();
        vault.add(new Credential("a.com", "hans", "Old-pw-1!"));

        assertTrue(vault.getHistory("a.com").isEmpty());
        assertTrue(vault.getHistory("missing.com").isEmpty());
    }

    @Test
    void historyEntryNeverShowsThePasswordInToString() {
        Vault vault = open();
        vault.add(new Credential("a.com", "hans", "Old-pw-1!"));
        vault.updatePassword("a.com", "New-pw-2@");

        assertFalse(vault.getHistory("a.com").get(0).toString().contains("Old-pw-1!"));
    }

    @Test
    void getReusedReturnsEveryLoginThatSharesAPassword() {
        Vault vault = open();
        vault.add(new Credential("a.com", "hans", "Same-pw-1!"));
        vault.add(new Credential("b.com", "hans", "Same-pw-1!"));
        vault.add(new Credential("c.com", "hans", "Other-pw-2@"));

        List<Credential> reused = vault.getReused();

        assertEquals(2, reused.size());
        assertEquals("a.com", reused.get(0).getSite());
        assertEquals("b.com", reused.get(1).getSite());
    }

    @Test
    void getReusedIsEmptyWhenEveryPasswordIsDifferent() {
        Vault vault = open();
        vault.add(new Credential("a.com", "hans", "One-pw-1!"));
        vault.add(new Credential("b.com", "hans", "Two-pw-2@"));

        assertTrue(vault.getReused().isEmpty());
    }

    @Test
    void getReusedIsCaseSensitive() {
        Vault vault = open();
        vault.add(new Credential("a.com", "hans", "Same-pw-1!"));
        vault.add(new Credential("b.com", "hans", "same-pw-1!"));

        assertTrue(vault.getReused().isEmpty());
    }

    @Test
    void searchMatchesPartOfTheSiteIgnoringCase() {
        Vault vault = open();
        vault.add(new Credential("github.com", "hans", "pw1"));
        vault.add(new Credential("gitlab.com", "hans", "pw2"));
        vault.add(new Credential("mail.com", "hans", "pw3"));

        assertEquals(2, vault.search("GIT").size());
    }

    @Test
    void searchMatchesPartOfTheUsername() {
        Vault vault = open();
        vault.add(new Credential("school.edu", "hans.student", "pw1"));
        vault.add(new Credential("mail.com", "volleyball", "pw2"));

        List<Credential> found = vault.search("student");

        assertEquals(1, found.size());
        assertEquals("school.edu", found.get(0).getSite());
    }

    @Test
    void blankOrNullSearchReturnsEverything() {
        Vault vault = open();
        vault.add(new Credential("a.com", "hans", "pw1"));
        vault.add(new Credential("b.com", "hans", "pw2"));

        assertEquals(2, vault.search("   ").size());
        assertEquals(2, vault.search(null).size());
    }

    @Test
    void searchWithNoMatchIsEmpty() {
        Vault vault = open();
        vault.add(new Credential("a.com", "hans", "pw1"));

        assertTrue(vault.search("zzz").isEmpty());
    }
}
