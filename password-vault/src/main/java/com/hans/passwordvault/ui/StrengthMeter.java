package com.hans.passwordvault.ui;

import com.hans.passwordvault.PasswordStrengthChecker;
import com.hans.passwordvault.Strength;
import java.util.Locale;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.VBox;

/**
 * A colored bar with a label that shows how strong a password is. The label always says the
 * rating in words, so the meter does not rely on color alone.
 */
public final class StrengthMeter extends VBox {
    private final PasswordStrengthChecker checker;
    private final ProgressBar bar = new ProgressBar(0);
    private final Label label = new Label();

    /**
     * Creates an empty meter.
     *
     * @param checker the checker that rates passwords
     */
    public StrengthMeter(PasswordStrengthChecker checker) {
        super(4);
        this.checker = checker;
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.getStyleClass().add("strength-bar");
        label.getStyleClass().add("muted");
        label.setWrapText(true);
        getChildren().addAll(bar, label);
        update("");
    }

    /**
     * Rates a password and updates the bar and label.
     *
     * @param password the password typed so far
     */
    public void update(String password) {
        bar.getStyleClass().removeAll("weak", "fair", "strong");
        if (password == null || password.isEmpty()) {
            bar.setProgress(0);
            label.setText("Strength: -");
            return;
        }
        Strength strength = checker.check(password);
        bar.setProgress(Math.max(0.08, checker.score(password) / 7.0));
        bar.getStyleClass().add(strength.name().toLowerCase(Locale.ROOT));
        String note = checker.isCommon(password) ? " (this is a commonly used password)" : "";
        label.setText("Strength: " + displayName(strength) + note);
    }

    /**
     * Turns a rating into a word for the screen.
     *
     * @param strength the rating
     * @return Weak, Fair or Strong
     */
    static String displayName(Strength strength) {
        String name = strength.name();
        return name.charAt(0) + name.substring(1).toLowerCase(Locale.ROOT);
    }
}
