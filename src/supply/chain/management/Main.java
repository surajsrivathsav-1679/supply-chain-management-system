package supply.chain.management;

import supply.chain.management.ui.LoginSelection;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Application entry point for the Supply Chain Management System.
 */
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                // Cross-platform look & feel renders custom Swing button colors consistently on macOS/Windows/Linux
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
                // Fall back to default L&F
            }
            new LoginSelection().setVisible(true);
        });
    }
}
