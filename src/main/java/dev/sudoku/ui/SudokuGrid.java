package dev.sudoku.ui;

import dev.sudoku.model.Board;
import javax.swing.*;
import java.awt.*;

public final class SudokuGrid extends JPanel {
    private final JLabel[][] labels = new JLabel[9][9];
    public SudokuGrid() {
        setLayout(new GridLayout(9, 9)); setBackground(Color.WHITE); setBorder(BorderFactory.createLineBorder(new Color(203, 213, 225), 1));
        for (int r = 0; r < 9; r++) for (int c = 0; c < 9; c++) {
            JLabel label = new JLabel("", SwingConstants.CENTER); label.setFont(new Font("SansSerif", Font.PLAIN, 22)); label.setOpaque(true);
            label.setBackground(((r / 3 + c / 3) % 2 == 0) ? Color.WHITE : new Color(248, 250, 252));
            label.setForeground(new Color(15, 23, 42));
            label.setBorder(BorderFactory.createMatteBorder(r % 3 == 2 && r < 8 ? 2 : 0, c % 3 == 0 && c > 0 ? 2 : 0, 1, 1, new Color(203, 213, 225)));
            labels[r][c] = label; add(label);
        }
        setPreferredSize(new Dimension(396, 396));
    }
    public void setBoard(Board board) { for (int r = 0; r < 9; r++) for (int c = 0; c < 9; c++) labels[r][c].setText(board.get(r,c) == 0 ? "" : Integer.toString(board.get(r,c))); }
    public void clear() { for (var row : labels) for (var cell : row) cell.setText(""); }
}
