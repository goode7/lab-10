package com.helpbridge;

import com.helpbridge.ui.LoginFrame;
import com.helpbridge.ui.Ui;

import javax.swing.SwingUtilities;

/** Starts HelpBridge. */
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        // Last line of defence: any unexpected error is shown in a dialog instead of crashing the app.
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            error.printStackTrace();
            SwingUtilities.invokeLater(() -> Ui.error(null, "Unexpected error: " + error.getMessage()));
        });
        SwingUtilities.invokeLater(() -> {
            Ui.installLookAndFeel();
            new LoginFrame().setVisible(true);
        });
    }
}
