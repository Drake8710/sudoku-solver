package dev.sudoku;

import dev.sudoku.ui.MainWindow;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Application entry point responsible for creating the Swing window. */
public final class SudokuSolverApp {
    /** Prevents instances; this class only exposes a static application entry point. */
    private SudokuSolverApp() {}

    /**
     * Schedules desktop UI initialization on Swing's event-dispatch thread.
     *
     * @param args command-line arguments (currently unused)
     */
    public static void main(String[] args) {
        // Swing components should be created and updated on the event-dispatch thread.
        SwingUtilities.invokeLater(() -> {
            try {
                // Ask Swing to match the active operating system's native widget style.
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            }
            // Keep the app usable with Swing's default style if the native style is unavailable.
            catch (Exception ignored) { }
            // Construct and display the main application window.
            new MainWindow().setVisible(true);
        });
    }
}
