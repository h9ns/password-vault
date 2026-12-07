package com.hans.passwordvault;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Encrypts and decrypts text with AES-256-GCM. The key is made from the master password
 * and a random salt with PBKDF2, so the master password itself is never stored.
 */
public class EncryptionService {
    private static final int ITERATIONS = 600_000;
    private static final int KEY_BITS = 256;
    private static final int SALT_BYTES = 16;
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecretKey key;
    private final SecureRandom random = new SecureRandom();

    /**
     * Makes the key from the master password. The caller should clear the array afterwards.
     *
     * @param masterPassword the master password
     * @param salt           random bytes saved with the vault, see {@link #newSalt()}
     * @throws IllegalStateException if the key cannot be made
     */
    public EncryptionService(char[] masterPassword, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(masterPassword, salt, ITERATIONS, KEY_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] raw = factory.generateSecret(spec).getEncoded();
            this.key = new SecretKeySpec(raw, "AES");
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not create the encryption key", e);
        } finally {
            spec.clearPassword();
        }
    }

    /**
     * Makes a new random salt.
     *
     * @return 16 random bytes
     */
    public static byte[] newSalt() {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        return salt;
    }

    /**
     * Encrypts text. Each call gives a different result because a new random IV is used every time.
     *
     * @param plainText the text to protect
     * @return Base64 text holding the IV followed by the encrypted bytes
     * @throws IllegalStateException if encryption fails
     */
    public String encrypt(String plainText) {
        try {
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            byte[] out = new byte[IV_BYTES + encrypted.length];
            System.arraycopy(iv, 0, out, 0, IV_BYTES);
            System.arraycopy(encrypted, 0, out, IV_BYTES, encrypted.length);
            return Base64.getEncoder().encodeToString(out);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Encryption failed", e);
        }
    }

    /**
     * Decrypts text made by {@link #encrypt(String)}.
     *
     * @param cipherText the Base64 text
     * @return the original text
     * @throws GeneralSecurityException if the key is wrong or the data was changed
     */
    public String decrypt(String cipherText) throws GeneralSecurityException {
        byte[] data;
        try {
            data = Base64.getDecoder().decode(cipherText);
        } catch (IllegalArgumentException e) {
            throw new GeneralSecurityException("Data is not valid Base64", e);
        }
        if (data.length <= IV_BYTES) {
            throw new GeneralSecurityException("Data is too short");
        }
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, data, 0, IV_BYTES));
        byte[] plain = cipher.doFinal(data, IV_BYTES, data.length - IV_BYTES);
        return new String(plain, StandardCharsets.UTF_8);
    }
}
