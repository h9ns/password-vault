package com.hans.passwordvault.ui;

import com.hans.passwordvault.Credential;
import com.hans.passwordvault.PasswordHistoryEntry;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.VBox;

/**
 * A dialog that lists the earlier passwords of one login, newest first, with the date each one was
 * replaced. The passwords stay hidden until the user ticks Show passwords.
 */
public final class HistoryDialog extends Dialog<Void> {
    private static final DateTimeFormatter WHEN =
            DateTimeFormatter.ofPattern("MMM d, yyyy  h:mm a").withZone(ZoneId.systemDefault());

    /**
     * Builds the dialog.
     *
     * @param credential the login the history belongs to
     * @param history    its earlier passwords, newest first
     */
    public HistoryDialog(Credential credential, List<PasswordHistoryEntry> history) {
        setTitle("Password history");
        setHeaderText(credential.toString());

        CheckBox reveal = new CheckBox("Show passwords");
        ListView<PasswordHistoryEntry> list = new ListView<>(FXCollections.observableArrayList(history));
        list.setCellFactory(view -> new ListCell<>() {
            @Override
            protected void updateItem(PasswordHistoryEntry entry, boolean empty) {
                super.updateItem(entry, empty);
                setText(empty || entry == null ? null
                        : WHEN.format(entry.changedAt()) + "     " + (reveal.isSelected() ? entry.password() : "••••••••••"));
            }
        });
        reveal.selectedProperty().addListener((obs, old, on) -> list.refresh());
        list.setPlaceholder(new Label("No earlier passwords yet. They appear here after you change the password."));
        list.setPrefSize(460, 220);

        Label note = new Label("Earlier passwords, newest first. They cannot be used again for this site.");
        note.getStyleClass().add("muted");
        getDialogPane().setContent(new VBox(10, note, list, reveal));
        getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
    }
}
