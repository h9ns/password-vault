package com.hans.passwordvault.ui;

import com.hans.passwordvault.CommonPasswordList;
import com.hans.passwordvault.PasswordGenerator;
import com.hans.passwordvault.PasswordStrengthChecker;
import com.hans.passwordvault.Vault;
import com.hans.passwordvault.VaultStorage;
import java.nio.file.Path;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * The JavaFX application. It shows the master password screen first and swaps in the
 * vault window once the vault is unlocked. Locking goes back to the master password screen.
 */
public class App extends Application {
    /** The encrypted vault file, kept in the folder the app is started from. */
    static final Path DB_FILE = Path.of("vault.db");

    private final PasswordStrengthChecker checker = new PasswordStrengthChecker(new CommonPasswordList());
    private Scene scene;

    /** Creates the app. JavaFX calls this before {@link #start(Stage)}. */
    public App() {
        // the window is built in start
    }

    /**
     * Builds the window and shows the master password screen.
     *
     * @param stage the main window that JavaFX creates
     */
    @Override
    public void start(Stage stage) {
        scene = new Scene(new LoginView(DB_FILE, checker, this::showVault), 1080, 660);
        scene.getStylesheets().add(App.class.getResource("vault.css").toExternalForm());
        stage.setTitle("Password Vault");
        stage.setMinWidth(900);
        stage.setMinHeight(560);
        stage.setScene(scene);
        stage.show();
    }

    private void showVault(VaultStorage storage) {
        scene.setRoot(new MainView(new Vault(storage), checker, new PasswordGenerator(), this::showLogin));
    }

    private void showLogin() {
        scene.setRoot(new LoginView(DB_FILE, checker, this::showVault));
    }
}
