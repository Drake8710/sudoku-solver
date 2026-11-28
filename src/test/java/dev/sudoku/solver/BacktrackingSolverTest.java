package dev.sudoku.solver;

import dev.sudoku.model.Board;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class BacktrackingSolverTest {
    private final SudokuSolver solver = new BacktrackingSolver();

    @Test
    void solvesAStandardPuzzleWithoutChangingTheInput() {
        Board puzzle = board(
                "530070000",
                "600195000",
                "098000060",
                "800060003",
                "400803001",
                "700020006",
                "060000280",
                "000419005",
                "000080079");

        Optional<Board> result = solver.solve(puzzle);

        assertTrue(result.isPresent());
        Board solution = result.orElseThrow();
        assertEquals(81, solution.clues());
        assertEquals(5, solution.get(0, 0));
        assertEquals(9, solution.get(8, 8));
        assertValidSolution(solution);
        assertEquals(0, puzzle.get(0, 2));
        assertEquals(30, puzzle.clues());
    }

    @Test
    void returnsEmptyForConflictingClues() {
        Board puzzle = board(
                "550000000",
                "000000000",
                "000000000",
                "000000000",
                "000000000",
                "000000000",
                "000000000",
                "000000000",
                "000000000");

        assertTrue(solver.solve(puzzle).isEmpty());
    }

    @Test
    void returnsEmptyForConsistentButUnsolvablePuzzle() {
        Board puzzle = board(
                "123456780",
                "000000009",
                "000000000",
                "000000000",
                "000000000",
                "000000000",
                "000000000",
                "000000000",
                "000000000");

        assertTrue(solver.solve(puzzle).isEmpty());
    }

    private static Board board(String... rows) {
        int[][] cells = new int[9][9];
        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 9; col++) {
                cells[row][col] = rows[row].charAt(col) - '0';
            }
        }
        return new Board(cells);
    }

    private static void assertValidSolution(Board board) {
        for (int i = 0; i < 9; i++) {
            boolean[] rowDigits = new boolean[10];
            boolean[] columnDigits = new boolean[10];
            for (int j = 0; j < 9; j++) {
                int rowDigit = board.get(i, j);
                int columnDigit = board.get(j, i);
                assertTrue(rowDigit >= 1 && rowDigit <= 9 && !rowDigits[rowDigit]);
                assertTrue(columnDigit >= 1 && columnDigit <= 9 && !columnDigits[columnDigit]);
                rowDigits[rowDigit] = true;
                columnDigits[columnDigit] = true;
            }
        }
        for (int boxRow = 0; boxRow < 3; boxRow++) {
            for (int boxCol = 0; boxCol < 3; boxCol++) {
                boolean[] digits = new boolean[10];
                for (int row = boxRow * 3; row < boxRow * 3 + 3; row++) {
                    for (int col = boxCol * 3; col < boxCol * 3 + 3; col++) {
                        int digit = board.get(row, col);
                        assertFalse(digits[digit]);
                        digits[digit] = true;
                    }
                }
            }
        }
    }
}
