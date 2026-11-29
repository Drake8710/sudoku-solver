package dev.sudoku.ui;

import dev.sudoku.model.Board;
import javax.swing.*;
import java.awt.*;

/** Swing component that renders a Sudoku board as 81 centered digit labels. */
public final class SudokuGrid extends JPanel {
    /** Labels are stored by row and column for efficient updates when a board is displayed. */
    private final JLabel[][] labels = new JLabel[9][9];

    /** Creates the empty, styled 9-by-9 board component. */
    public SudokuGrid() {
        // Arrange cells evenly and add an outline around the complete board.
        setLayout(new GridLayout(9, 9));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createLineBorder(new Color(203, 213, 225), 1));
        // Create one label for every row and column intersection.
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                // Center digits and give them a consistent font size.
                JLabel label = new JLabel("", SwingConstants.CENTER);
                label.setFont(new Font("SansSerif", Font.PLAIN, 22));
                label.setOpaque(true);
                // Alternate subtle backgrounds by 3-by-3 box to make Sudoku regions easier to scan.
                label.setBackground(((r / 3 + c / 3) % 2 == 0) ? Color.WHITE : new Color(248, 250, 252));
                // Use a dark foreground for readable digits.
                label.setForeground(new Color(15, 23, 42));
                // Draw thick horizontal rules above rows 3 and 6, between the 3-by-3 bands.
                // Draw thick vertical rules left of columns 3 and 6, between the box columns.
                label.setBorder(BorderFactory.createMatteBorder(
                        r % 3 == 0 && r > 0 ? 2 : 0,
                        c % 3 == 0 && c > 0 ? 2 : 0,
                        1,
                        1,
                        new Color(203, 213, 225)));
                // Store the label at its coordinates before adding it to the Swing grid.
                labels[r][c] = label;
                add(label);
            }
        }
        // Keep cells large enough for comfortable reading in the solution panel.
        setPreferredSize(new Dimension(396, 396));
    }

    /**
     * Copies a solved board's digits into the matching labels.
     *
     * @param board solved board to display; zeroes are rendered as blank cells
     */
    public void setBoard(Board board) {
        // Walk board coordinates in the same order used to create the labels.
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                // Render zero as blank and every clue or solution digit as text.
                labels[r][c].setText(board.get(r, c) == 0 ? "" : Integer.toString(board.get(r, c)));
            }
        }
    }

    /** Clears every cell label before a new image is processed. */
    public void clear() {
        // Visit each stored row and blank each label in that row.
        for (var row : labels) {
            for (var cell : row) {
                cell.setText("");
            }
        }
    }
}
