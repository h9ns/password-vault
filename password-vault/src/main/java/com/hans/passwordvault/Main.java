package com.hans.passwordvault;

import java.io.Console;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.NoSuchElementException;
import java.util.Scanner;

/** Console demo of the vault logic. Run it twice with the same master password to see saved logins come back. */
public class Main {

    private Main() {
        // only the static main method is used
    }

    /**
     * Opens {@code vault.db} in the current folder, adds two sample logins the first time,
     * and prints what the logic classes can do.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        char[] master = readMasterPassword();
        VaultStorage storage;
        try {
            storage = new VaultStorage(Path.of("vault.db"), master);
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println(e.getMessage());
            return;
        } finally {
            Arrays.fill(master, '\0');
        }

        PasswordStrengthChecker checker = new PasswordStrengthChecker(new CommonPasswordList());
        PasswordGenerator generator = new PasswordGenerator();
        Vault vault = new Vault(storage);

        System.out.println("Loaded " + vault.getAll().size() + " saved login(s).");
        if (vault.getAll().isEmpty()) {
            vault.add(new Credential("example.com", "demo_user", generator.generate(16)));
            vault.add(new Credential("oldsite.com", "demo_user", "password123"));
            System.out.println("Added two sample logins. Run again to see them load from the database.");
        }
        for (Credential credential : vault.getAll()) {
            System.out.println("  " + credential + " -> " + checker.check(credential.getPassword()));
        }
        System.out.println("Weak logins: " + vault.getWeak(checker));
        System.out.println("Is 'letmein' a common password? " + checker.isCommon("letmein"));
        System.out.println("Generated password: " + generator.generate(20));
    }

    private static char[] readMasterPassword() {
        Console console = System.console();
        if (console != null) {
            return console.readPassword("Master password: ");
        }
        System.out.print("Master password: ");
        try {
            return new Scanner(System.in).nextLine().toCharArray();
        } catch (NoSuchElementException e) {
            return new char[0];
        }
    }
}
