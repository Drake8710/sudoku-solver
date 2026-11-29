package dev.sudoku.model;

import java.util.Arrays;

/**
 * Immutable value object representing a 9-by-9 Sudoku board.
 * Zero represents an empty cell; digits 1 through 9 represent clues or solved values.
 * The constructor and {@link #toArray()} copy data so callers cannot mutate this board.
 */
public final class Board {
    /** Private defensive copy of the board's rows and cells. */
    private final int[][] cells;

    /**
     * Creates a board from a two-dimensional array.
     *
     * @param cells source data containing exactly nine rows and nine columns
     * @throws IllegalArgumentException if dimensions are not 9-by-9 or a digit is outside 0..9
     */
    public Board(int[][] cells) {
        // Require exactly nine rows before copying any values.
        if (cells.length != 9) throw new IllegalArgumentException("Board must have 9 rows");
        // Allocate owned storage so later edits to the source cannot affect this board.
        this.cells = new int[9][9];
        // Validate and copy each row independently.
        for (int r = 0; r < 9; r++) {
            if (cells[r].length != 9) throw new IllegalArgumentException("Board must have 9 columns");
            for (int c = 0; c < 9; c++) {
                // Zero means empty; larger or negative values are not valid Sudoku digits.
                if (cells[r][c] < 0 || cells[r][c] > 9) throw new IllegalArgumentException("Digits must be between 0 and 9");
                this.cells[r][c] = cells[r][c];
            }
        }
    }

    /**
     * Returns the digit at the given zero-based row and column.
     *
     * @param row zero-based row index from 0 to 8
     * @param col zero-based column index from 0 to 8
     * @return the cell value from 0 (empty) to 9
     */
    public int get(int row, int col) { return cells[row][col]; }

    /**
     * Returns a deep copy, allowing callers to edit the result without changing this board.
     *
     * @return a new outer array with a cloned array for every row
     */
    public int[][] toArray() { return Arrays.stream(cells).map(int[]::clone).toArray(int[][]::new); }

    /**
     * Counts filled cells; empty cells do not contribute to the clue count.
     *
     * @return number of nonzero cells in this board
     */
    public int clues() { int n = 0; for (int[] row : cells) for (int v : row) if (v != 0) n++; return n; }
}
