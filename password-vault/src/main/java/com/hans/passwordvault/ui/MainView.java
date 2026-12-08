package com.hans.passwordvault.ui;

import com.hans.passwordvault.Credential;
import com.hans.passwordvault.PasswordGenerator;
import com.hans.passwordvault.PasswordStrengthChecker;
import com.hans.passwordvault.Strength;
import com.hans.passwordvault.Vault;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import javafx.animation.PauseTransition;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * The main vault window, built on a BorderPane: a header with search and Lock on top, the table of
 * saved logins in the center, the login form on the right, and a status bar with actions at the bottom.
 * All the work is done by the logic classes; this class only shows data and passes on what the user does.
 */
public final class MainView extends BorderPane {
    private static final int GENERATED_LENGTH = 16;
    private static final Duration CLIPBOARD_CLEAR_DELAY = Duration.seconds(20);

    private final Vault vault;
    private final PasswordStrengthChecker checker;
    private final PasswordGenerator generator;

    private final TableView<Credential> table = new TableView<>();
    private final TextField search = new TextField();
    private final Label formTitle = new Label();
    private final TextField site = new TextField();
    private final TextField username = new TextField();
    private final PasswordField password = new PasswordField();
    private final TextField passwordShown = new TextField();
    private final CheckBox show = new CheckBox("Show");
    private final StrengthMeter meter;
    private final Button save = new Button("Save");
    private final Label message = new Label();
    private final Label summary = new Label();
    private final Button copy = new Button("Copy password");
    private final Button history = new Button("History");
    private final Button delete = new Button("Delete");
    private Set<Credential> reused = Set.of();

    /**
     * Builds the window and fills the table.
     *
     * @param vault     the unlocked vault
     * @param checker   rates passwords
     * @param generator makes strong passwords for the Generate button
     * @param onLock    called when the user clicks Lock
     */
    public MainView(Vault vault, PasswordStrengthChecker checker, PasswordGenerator generator, Runnable onLock) {
        this.vault = vault;
        this.checker = checker;
        this.generator = generator;
        this.meter = new StrengthMeter(checker);

        setTop(buildHeader(onLock));
        setCenter(buildTable());
        setRight(buildForm());
        setBottom(buildStatusBar());

        table.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> showInForm(selected));
        refresh();
        showInForm(null);
    }

    private HBox buildHeader(Runnable onLock) {
        Label title = new Label("Password Vault");
        title.getStyleClass().add("title");
        search.setPromptText("Search sites or usernames");
        search.setPrefWidth(280);
        search.textProperty().addListener((obs, old, text) -> refresh());
        Button lock = new Button("Lock");
        lock.setOnAction(e -> onLock.run());
        HBox header = new HBox(12, title, spacer(), search, lock);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("header");
        return header;
    }

    private StackPane buildTable() {
        TableColumn<Credential, String> strength =
                column("Strength", c -> StrengthMeter.displayName(checker.check(c.getPassword())));
        strength.setCellFactory(col -> styledCell(text -> text.toLowerCase(Locale.ROOT)));
        TableColumn<Credential, String> status = column("Status", this::status);
        status.setCellFactory(col -> styledCell(text -> "OK".equals(text) ? "ok" : "warn"));
        table.getColumns().add(column("Site", Credential::getSite));
        table.getColumns().add(column("Username", Credential::getUsername));
        table.getColumns().add(strength);
        table.getColumns().add(status);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("No logins yet. Add one with the form on the right."));
        StackPane holder = new StackPane(table);
        holder.setPadding(new Insets(16, 8, 16, 20));
        return holder;
    }

    private VBox buildForm() {
        formTitle.getStyleClass().add("section-title");
        site.setPromptText("github.com");
        username.setPromptText("you@example.com");
        password.setPromptText("Password");

        // Two fields share one text so the Show box can switch between hidden and visible.
        passwordShown.textProperty().bindBidirectional(password.textProperty());
        passwordShown.visibleProperty().bind(show.selectedProperty());
        passwordShown.managedProperty().bind(show.selectedProperty());
        password.visibleProperty().bind(show.selectedProperty().not());
        password.managedProperty().bind(show.selectedProperty().not());
        password.textProperty().addListener((obs, old, text) -> meter.update(text));
        StackPane passwordFields = new StackPane(password, passwordShown);
        HBox.setHgrow(passwordFields, Priority.ALWAYS);
        HBox passwordRow = new HBox(8, passwordFields, show);
        passwordRow.setAlignment(Pos.CENTER_LEFT);

        Button generate = new Button("Generate");
        generate.setOnAction(e -> password.setText(generator.generate(GENERATED_LENGTH)));
        save.setDefaultButton(true);
        save.setOnAction(e -> save());
        Button clear = new Button("New login");
        clear.setOnAction(e -> {
            table.getSelectionModel().clearSelection();
            showInForm(null);
        });
        HBox buttons = new HBox(8, generate, save, clear);

        message.setWrapText(true);
        VBox form = new VBox(8, formTitle,
                fieldLabel("Site"), site,
                fieldLabel("Username"), username,
                fieldLabel("Password"), passwordRow,
                meter, buttons, message);
        form.getStyleClass().add("card");
        form.setPrefWidth(330);
        VBox holder = new VBox(form);
        holder.setPadding(new Insets(16, 20, 16, 8));
        return holder;
    }

    private HBox buildStatusBar() {
        summary.getStyleClass().add("muted");
        copy.setOnAction(e -> copySelected());
        history.setOnAction(e -> showHistory());
        delete.getStyleClass().add("danger");
        delete.setOnAction(e -> deleteSelected());
        HBox bar = new HBox(10, summary, spacer(), copy, history, delete);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("status-bar");
        return bar;
    }

    private void refresh() {
        reused = new HashSet<>(vault.getReused());
        table.getItems().setAll(vault.search(search.getText()));
        summary.setText(vault.getAll().size() + " logins   |   " + vault.getWeak(checker).size() + " weak   |   "
                + reused.size() + " reused");
    }

    private void showInForm(Credential selected) {
        boolean editing = selected != null;
        formTitle.setText(editing ? "Change password" : "New login");
        site.setText(editing ? selected.getSite() : "");
        username.setText(editing ? selected.getUsername() : "");
        password.setText(editing ? selected.getPassword() : "");
        site.setDisable(editing);
        username.setDisable(editing);
        copy.setDisable(!editing);
        history.setDisable(!editing);
        delete.setDisable(!editing);
        setMessage("", false);
    }

    private void save() {
        Credential selected = table.getSelectionModel().getSelectedItem();
        String savedSite;
        try {
            if (selected == null) {
                Credential credential = new Credential(site.getText(), username.getText(), password.getText());
                vault.add(credential);
                savedSite = credential.getSite();
            } else {
                vault.updatePassword(selected.getSite(), password.getText());
                savedSite = selected.getSite();
            }
        } catch (IllegalArgumentException e) {
            setMessage(e.getMessage(), true);
            return;
        }
        Strength strength = checker.check(password.getText());
        search.clear();
        refresh();
        table.getItems().stream().filter(c -> c.getSite().equals(savedSite)).findFirst()
                .ifPresent(c -> table.getSelectionModel().select(c));
        String done = selected == null ? "Saved " + savedSite + "." : "Password changed. The old one is kept in the history.";
        setMessage(strength == Strength.WEAK ? done + " This password is weak: try Generate." : done,
                strength == Strength.WEAK);
    }

    private void copySelected() {
        Credential selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        String copied = selected.getPassword();
        ClipboardContent content = new ClipboardContent();
        content.putString(copied);
        Clipboard.getSystemClipboard().setContent(content);
        setMessage("Password copied. The clipboard is cleared in 20 seconds.", false);
        PauseTransition wait = new PauseTransition(CLIPBOARD_CLEAR_DELAY);
        wait.setOnFinished(e -> {
            Clipboard clipboard = Clipboard.getSystemClipboard();
            if (copied.equals(clipboard.getString())) {
                clipboard.clear();
            }
        });
        wait.play();
    }

    private void showHistory() {
        Credential selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        HistoryDialog dialog = new HistoryDialog(selected, vault.getHistory(selected.getSite()));
        dialog.initOwner(getScene().getWindow());
        dialog.getDialogPane().getStylesheets().addAll(getScene().getStylesheets());
        dialog.showAndWait();
    }

    private void deleteSelected() {
        Credential selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete the login for " + selected.getSite() + "? This cannot be undone.",
                ButtonType.OK, ButtonType.CANCEL);
        confirm.setHeaderText(null);
        confirm.initOwner(getScene().getWindow());
        confirm.getDialogPane().getStylesheets().addAll(getScene().getStylesheets());
        if (confirm.showAndWait().filter(ButtonType.OK::equals).isPresent()) {
            vault.remove(selected.getSite());
            refresh();
            showInForm(null);
        }
    }

    private String status(Credential credential) {
        List<String> problems = new ArrayList<>();
        if (checker.isCommon(credential.getPassword())) {
            problems.add("Common");
        }
        if (reused.contains(credential)) {
            problems.add("Reused");
        }
        return problems.isEmpty() ? "OK" : String.join(", ", problems);
    }

    private void setMessage(String text, boolean warning) {
        message.setText(text);
        message.getStyleClass().removeAll("error", "success");
        message.getStyleClass().add(warning ? "error" : "success");
    }

    private static TableColumn<Credential, String> column(String name, Function<Credential, String> value) {
        TableColumn<Credential, String> column = new TableColumn<>(name);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        return column;
    }

    private static TableCell<Credential, String> styledCell(Function<String, String> styleClass) {
        return new TableCell<>() {
            @Override
            protected void updateItem(String text, boolean empty) {
                super.updateItem(text, empty);
                getStyleClass().removeAll("weak", "fair", "strong", "ok", "warn");
                setText(empty ? null : text);
                if (!empty && text != null) {
                    getStyleClass().add(styleClass.apply(text));
                }
            }
        };
    }

    private static Label fieldLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("field-label");
        return label;
    }

    private static Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }
}
