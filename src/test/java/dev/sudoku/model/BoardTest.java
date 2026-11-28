package dev.sudoku.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BoardTest {
    @Test
    void countsCluesAndReturnsCellValues() {
        int[][] cells = new int[9][9];
        cells[0][0] = 5;
        cells[8][8] = 9;

        Board board = new Board(cells);

        assertEquals(2, board.clues());
        assertEquals(5, board.get(0, 0));
        assertEquals(9, board.get(8, 8));
        assertEquals(0, board.get(4, 4));
    }

    @Test
    void copiesInputAndOutputArrays() {
        int[][] input = new int[9][9];
        input[0][0] = 4;
        Board board = new Board(input);
        input[0][0] = 8;

        int[][] output = board.toArray();
        output[0][0] = 2;

        assertEquals(4, board.get(0, 0));
    }

    @Test
    void rejectsInvalidDimensionsAndDigits() {
        assertThrows(IllegalArgumentException.class, () -> new Board(new int[8][9]));
        int[][] shortRow = new int[9][9];
        shortRow[3] = new int[8];
        assertThrows(IllegalArgumentException.class, () -> new Board(shortRow));

        int[][] invalidDigit = new int[9][9];
        invalidDigit[0][0] = 10;
        assertThrows(IllegalArgumentException.class, () -> new Board(invalidDigit));
        invalidDigit[0][0] = -1;
        assertThrows(IllegalArgumentException.class, () -> new Board(invalidDigit));
    }
}
