package com.hans.passwordvault;

import com.hans.passwordvault.ui.App;
import javafx.application.Application;

public class Main {

    private Main() {
        // only the static main method is used
    }

    public static void main(String[] args) {
        Application.launch(App.class, args);
    }
}
