package com.hans.passwordvault.ui;

import com.hans.passwordvault.PasswordStrengthChecker;
import com.hans.passwordvault.Strength;
import com.hans.passwordvault.VaultStorage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * The master password screen. The first time it asks the user to create a master password
 * (typed twice, and not weak); after that it asks for the master password to unlock the vault.
 */
public final class LoginView extends StackPane {
    private final Path dbFile;
    private final PasswordStrengthChecker checker;
    private final Consumer<VaultStorage> onUnlock;
    private final boolean firstRun;
    private final PasswordField master = new PasswordField();
    private final PasswordField confirm = new PasswordField();
    private final Label error = new Label();

    /**
     * Builds the screen.
     *
     * @param dbFile   the vault file; if it does not exist yet, a new vault is created
     * @param checker  rates the new master password
     * @param onUnlock called with the opened storage once the master password is accepted
     */
    public LoginView(Path dbFile, PasswordStrengthChecker checker, Consumer<VaultStorage> onUnlock) {
        this.dbFile = dbFile;
        this.checker = checker;
        this.onUnlock = onUnlock;
        this.firstRun = !Files.exists(dbFile);

        Label title = new Label(firstRun ? "Create your vault" : "Unlock your vault");
        title.getStyleClass().add("title");
        Label subtitle = new Label(firstRun
                ? "Choose a master password. It encrypts every saved password and cannot be recovered if you forget it."
                : "Enter your master password to open your saved logins.");
        subtitle.getStyleClass().add("muted");
        subtitle.setWrapText(true);

        master.setPromptText("Master password");
        confirm.setPromptText("Type the master password again");
        error.getStyleClass().add("error");
        error.setWrapText(true);

        Button submit = new Button(firstRun ? "Create vault" : "Unlock");
        submit.setDefaultButton(true);
        submit.setMaxWidth(Double.MAX_VALUE);
        submit.setOnAction(e -> submit());

        VBox card = new VBox(12, title, subtitle, master);
        if (firstRun) {
            StrengthMeter meter = new StrengthMeter(checker);
            master.textProperty().addListener((obs, old, text) -> meter.update(text));
            card.getChildren().addAll(meter, confirm);
        }
        card.getChildren().addAll(error, submit);
        card.getStyleClass().add("card");
        card.setMaxSize(420, VBox.USE_PREF_SIZE);
        card.setPadding(new Insets(28));

        getChildren().add(card);
        getStyleClass().add("login");
        Platform.runLater(master::requestFocus);
    }

    private void submit() {
        String text = master.getText();
        if (firstRun && checker.check(text) == Strength.WEAK) {
            error.setText("Pick a stronger master password: at least 8 characters that mix letters, digits and symbols.");
            return;
        }
        if (firstRun && !text.equals(confirm.getText())) {
            error.setText("The two passwords do not match.");
            return;
        }
        char[] chars = text.toCharArray();
        VaultStorage storage;
        try {
            storage = new VaultStorage(dbFile, chars);
        } catch (IllegalArgumentException e) {
            error.setText("Wrong master password. Try again.");
            master.clear();
            return;
        } catch (IllegalStateException e) {
            error.setText(e.getMessage());
            return;
        } finally {
            Arrays.fill(chars, '\0');
        }
        onUnlock.accept(storage);
    }
}
