package com.sunnyslopes.dungeonfinder.app;

import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public final class Launcher {
    private static final Logger LOGGER = Logger.getLogger(Launcher.class.getName());

    public static void main(String[] args) {
        I18n.initFromSystemDefault();
        try {
            NativeLoader.load();
        } catch (UnsatisfiedLinkError e) {
            LOGGER.log(Level.SEVERE, "Failed to load dungeonjni", e);
            System.err.println(e.getMessage());
            System.err.println("Build native first: gradlew buildNative");
            System.exit(1);
        }
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                LOGGER.log(Level.WARNING, "LookAndFeel", e);
            }
            new DungeonFinderFrame().setVisible(true);
        });
    }
}