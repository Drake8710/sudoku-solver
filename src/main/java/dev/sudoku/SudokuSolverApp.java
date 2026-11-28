package dev.sudoku;

import dev.sudoku.ui.MainWindow;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public final class SudokuSolverApp {
    private SudokuSolverApp() {}
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
            catch (Exception ignored) { }
            new MainWindow().setVisible(true);
        });
    }
}
