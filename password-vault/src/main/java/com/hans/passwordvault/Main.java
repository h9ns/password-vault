package com.hans.passwordvault;

import com.hans.passwordvault.ui.App;
import javafx.application.Application;

/**
 * Starts the JavaFX app. This class does not extend {@code Application}, which lets the app run
 * from the class path (without module-info.java) in VS Code and with {@code mvn javafx:run}.
 */
public class Main {

    private Main() {
        // only the static main method is used
    }

    /**
     * Launches {@link App}.
     *
     * @param args command-line arguments, passed on to JavaFX
     */
    public static void main(String[] args) {
        Application.launch(App.class, args);
    }
}
