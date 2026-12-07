package com.hans.passwordvault;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class EncryptionServiceTest {
    private final byte[] salt = EncryptionService.newSalt();
    private final EncryptionService service = new EncryptionService("master".toCharArray(), salt);

    @Test
    void decryptReturnsTheOriginalText() throws GeneralSecurityException {
        assertEquals("p@ss wörd", service.decrypt(service.encrypt("p@ss wörd")));
    }

    @Test
    void sameTextEncryptsDifferentlyEachTime() {
        assertNotEquals(service.encrypt("secret"), service.encrypt("secret"));
    }

    @Test
    void encryptedTextDoesNotContainThePlainText() {
        assertFalse(service.encrypt("hunter-pass").contains("hunter-pass"));
    }

    @Test
    void sameMasterPasswordAndSaltGiveTheSameKey() throws GeneralSecurityException {
        EncryptionService again = new EncryptionService("master".toCharArray(), salt);
        assertEquals("secret", again.decrypt(service.encrypt("secret")));
    }

    @Test
    void wrongMasterPasswordCannotDecrypt() {
        EncryptionService wrong = new EncryptionService("wrong".toCharArray(), salt);
        String encrypted = service.encrypt("secret");
        assertThrows(GeneralSecurityException.class, () -> wrong.decrypt(encrypted));
    }

    @Test
    void badDataIsRejected() {
        assertThrows(GeneralSecurityException.class, () -> service.decrypt("not base64!!"));
        assertThrows(GeneralSecurityException.class, () -> service.decrypt("AAAA"));
    }

    @Test
    void saltsAreRandom() {
        assertFalse(Arrays.equals(EncryptionService.newSalt(), EncryptionService.newSalt()));
    }

    @Test
    void changedDataIsRejected() {
        byte[] data = Base64.getDecoder().decode(service.encrypt("secret"));
        data[data.length - 1] ^= 1;
        String changed = Base64.getEncoder().encodeToString(data);
        assertThrows(GeneralSecurityException.class, () -> service.decrypt(changed));
    }
}
