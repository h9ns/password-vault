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

public class App extends Application {
    static final Path DB_FILE = Path.of("vault.db");

    private final PasswordStrengthChecker checker = new PasswordStrengthChecker(new CommonPasswordList());
    private Scene scene;

    public App() {
        // the window is built in start
    }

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
