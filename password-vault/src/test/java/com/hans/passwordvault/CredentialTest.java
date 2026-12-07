package com.hans.passwordvault;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class CredentialTest {

    @Test
    void storesValuesAndTrimsSiteAndUsername() {
        Credential credential = new Credential("  example.com ", " hans ", " s3cret ");
        assertEquals("example.com", credential.getSite());
        assertEquals("hans", credential.getUsername());
        assertEquals(" s3cret ", credential.getPassword());
    }

    @Test
    void rejectsMissingSite() {
        assertThrows(IllegalArgumentException.class, () -> new Credential(" ", "hans", "pw"));
        assertThrows(IllegalArgumentException.class, () -> new Credential(null, "hans", "pw"));
    }

    @Test
    void rejectsMissingUsername() {
        assertThrows(IllegalArgumentException.class, () -> new Credential("a.com", "", "pw"));
        assertThrows(IllegalArgumentException.class, () -> new Credential("a.com", null, "pw"));
    }

    @Test
    void rejectsMissingPassword() {
        assertThrows(IllegalArgumentException.class, () -> new Credential("a.com", "hans", ""));
        assertThrows(IllegalArgumentException.class, () -> new Credential("a.com", "hans", null));
    }

    @Test
    void toStringNeverShowsThePassword() {
        Credential credential = new Credential("a.com", "hans", "topsecret");
        assertEquals("a.com (hans)", credential.toString());
        assertFalse(credential.toString().contains("topsecret"));
    }
}
