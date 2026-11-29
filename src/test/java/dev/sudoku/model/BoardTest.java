package dev.sudoku.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for the immutable board model's values and input validation. */
class BoardTest {
    /** Verifies clue counts and cell reads for both occupied and empty cells. */
    @Test
    void countsCluesAndReturnsCellValues() {
        // Start with an empty 9-by-9 puzzle and place two clues at opposite corners.
        int[][] cells = new int[9][9];
        cells[0][0] = 5;
        cells[8][8] = 9;

        // Construct the immutable board from the source array.
        Board board = new Board(cells);

        // Confirm the count and representative occupied/empty reads.
        assertEquals(2, board.clues());
        assertEquals(5, board.get(0, 0));
        assertEquals(9, board.get(8, 8));
        assertEquals(0, board.get(4, 4));
    }

    /** Verifies that constructor input and returned arrays cannot mutate a board. */
    @Test
    void copiesInputAndOutputArrays() {
        // Create a source array with one clue and pass it to the board.
        int[][] input = new int[9][9];
        input[0][0] = 4;
        Board board = new Board(input);
        // Change the source array after construction; the board should retain its value.
        input[0][0] = 8;

        // Change a copied output array; the board should still retain its value.
        int[][] output = board.toArray();
        output[0][0] = 2;

        // Both attempted mutations must leave the board's original clue unchanged.
        assertEquals(4, board.get(0, 0));
    }

    /** Verifies constructor rejection of wrong dimensions and out-of-range digits. */
    @Test
    void rejectsInvalidDimensionsAndDigits() {
        // The outer array must contain exactly nine rows.
        assertThrows(IllegalArgumentException.class, () -> new Board(new int[8][9]));
        // Every individual row must also contain exactly nine columns.
        int[][] shortRow = new int[9][9];
        shortRow[3] = new int[8];
        assertThrows(IllegalArgumentException.class, () -> new Board(shortRow));

        // Sudoku cells allow zero for empty and digits one through nine for clues.
        int[][] invalidDigit = new int[9][9];
        invalidDigit[0][0] = 10;
        assertThrows(IllegalArgumentException.class, () -> new Board(invalidDigit));
        invalidDigit[0][0] = -1;
        assertThrows(IllegalArgumentException.class, () -> new Board(invalidDigit));
    }
}
