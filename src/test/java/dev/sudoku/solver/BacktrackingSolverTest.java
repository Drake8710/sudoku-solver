package dev.sudoku.solver;

import dev.sudoku.model.Board;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for solver outcomes, solution validity, and input immutability. */
class BacktrackingSolverTest {
    /** Reuse the public solver interface so tests exercise its production implementation. */
    private final SudokuSolver solver = new BacktrackingSolver();

    /** Solves a known puzzle and checks the completed board while preserving the input. */
    @Test
    void solvesAStandardPuzzleWithoutChangingTheInput() {
        // Zeroes in the row strings are empty cells; each string is one board row.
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

        // Ask the strategy for a solution.
        Optional<Board> result = solver.solve(puzzle);

        // Verify a result exists, is full and legal, and leaves original clues untouched.
        assertTrue(result.isPresent());
        Board solution = result.orElseThrow();
        assertEquals(81, solution.clues());
        assertEquals(5, solution.get(0, 0));
        assertEquals(9, solution.get(8, 8));
        assertValidSolution(solution);
        assertEquals(0, puzzle.get(0, 2));
        assertEquals(30, puzzle.clues());
    }

    /** Rejects a puzzle that repeats a clue in one row before search begins. */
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

        // Two fives in the first row make the puzzle inconsistent.
        assertTrue(solver.solve(puzzle).isEmpty());
    }

    /** Rejects a puzzle whose clues are conflict-free but lead to a dead end. */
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

        // This arrangement has no immediate duplicate but cannot be completed.
        assertTrue(solver.solve(puzzle).isEmpty());
    }

    /** Converts nine nine-character row strings into the array expected by {@link Board}. */
    private static Board board(String... rows) {
        // Allocate storage for all 81 cells.
        int[][] cells = new int[9][9];
        // Convert each row character from its decimal digit into an integer cell value.
        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 9; col++) {
                cells[row][col] = rows[row].charAt(col) - '0';
            }
        }
        // Board takes a defensive copy and validates dimensions and digit ranges.
        return new Board(cells);
    }

    /** Asserts that all values are unique and in range across rows, columns, and boxes. */
    private static void assertValidSolution(Board board) {
        // Check each row and matching column in one pass.
        for (int i = 0; i < 9; i++) {
            // Index by digit so a second occurrence can be detected in constant time.
            boolean[] rowDigits = new boolean[10];
            boolean[] columnDigits = new boolean[10];
            // Read all nine positions from this row and the corresponding column.
            for (int j = 0; j < 9; j++) {
                int rowDigit = board.get(i, j);
                int columnDigit = board.get(j, i);
                // Each digit must be 1..9 and must not already occur in its unit.
                assertTrue(rowDigit >= 1 && rowDigit <= 9 && !rowDigits[rowDigit]);
                assertTrue(columnDigit >= 1 && columnDigit <= 9 && !columnDigits[columnDigit]);
                rowDigits[rowDigit] = true;
                columnDigits[columnDigit] = true;
            }
        }
        // Check each of the nine 3-by-3 boxes separately.
        for (int boxRow = 0; boxRow < 3; boxRow++) {
            for (int boxCol = 0; boxCol < 3; boxCol++) {
                boolean[] digits = new boolean[10];
                // Visit the nine cells that make up this box.
                for (int row = boxRow * 3; row < boxRow * 3 + 3; row++) {
                    for (int col = boxCol * 3; col < boxCol * 3 + 3; col++) {
                        int digit = board.get(row, col);
                        // Fail if a digit has already appeared in this same box.
                        assertFalse(digits[digit]);
                        digits[digit] = true;
                    }
                }
            }
        }
    }
}
