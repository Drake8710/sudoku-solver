package dev.sudoku.model;

import java.util.Arrays;

/** Immutable 9x9 Sudoku value object. Zero represents an empty cell. */
public final class Board {
    private final int[][] cells;
    public Board(int[][] cells) {
        if (cells.length != 9) throw new IllegalArgumentException("Board must have 9 rows");
        this.cells = new int[9][9];
        for (int r = 0; r < 9; r++) {
            if (cells[r].length != 9) throw new IllegalArgumentException("Board must have 9 columns");
            for (int c = 0; c < 9; c++) {
                if (cells[r][c] < 0 || cells[r][c] > 9) throw new IllegalArgumentException("Digits must be between 0 and 9");
                this.cells[r][c] = cells[r][c];
            }
        }
    }
    public int get(int row, int col) { return cells[row][col]; }
    public int[][] toArray() { return Arrays.stream(cells).map(int[]::clone).toArray(int[][]::new); }
    public int clues() { int n = 0; for (int[] row : cells) for (int v : row) if (v != 0) n++; return n; }
}
