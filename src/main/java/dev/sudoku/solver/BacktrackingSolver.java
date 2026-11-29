package dev.sudoku.solver;

import dev.sudoku.model.Board;
import java.util.Optional;

/**
 * Solves Sudoku by recursive backtracking and minimum-remaining-values (MRV) selection.
 * MRV chooses the empty cell with the fewest legal digits first, exposing contradictions early.
 */
public final class BacktrackingSolver implements SudokuSolver {
    /** Copies and validates the puzzle, searches the copy, and wraps a solution if found. */
    @Override
    public Optional<Board> solve(Board board) {
        // Work on a mutable copy because the public Board value object is immutable.
        int[][] grid = board.toArray();
        // Reject duplicate clues before beginning recursive search.
        if (!isConsistent(grid)) return Optional.empty();
        // Search mutates this copy; construct a new immutable result only on success.
        return search(grid) ? Optional.of(new Board(grid)) : Optional.empty();
    }

    /**
     * Fills the most constrained empty cell and backtracks when a guess has no solution.
     *
     * @param g mutable 9-by-9 working grid
     * @return true once all cells are filled; false when the current branch is impossible
     */
    private boolean search(int[][] g) {
        // Track the best empty cell seen so far; a candidate count of 10 is above any real count.
        int bestR = -1, bestC = -1, bestMask = 0, bestCount = 10;
        // Inspect each empty cell and calculate its legal digit mask.
        for (int r = 0; r < 9; r++) for (int c = 0; c < 9; c++) if (g[r][c] == 0) {
            int mask = candidates(g, r, c), count = Integer.bitCount(mask);
            // An empty cell with no candidates proves this branch cannot be solved.
            if (count == 0) return false;
            // Keep the cell with the fewest choices (the MRV heuristic).
            if (count < bestCount) { bestCount = count; bestMask = mask; bestR = r; bestC = c; }
        }
        // No empty cells remain, so every row, column, and box has been completed.
        if (bestR < 0) return true;
        // Try each legal digit in order, represented as a bit in bestMask.
        for (int d = 1; d <= 9; d++) if ((bestMask & (1 << d)) != 0) {
            // Make a tentative choice for this recursive branch.
            g[bestR][bestC] = d;
            // Keep the choice if it leads to a complete solution.
            if (search(g)) return true;
            // Undo a failed guess before trying the next legal digit.
            g[bestR][bestC] = 0;
        }
        // Every candidate failed, so let the caller backtrack too.
        return false;
    }

    /** Returns a bit mask containing digits that do not occur in this cell's peers. */
    private int candidates(int[][] g, int r, int c) {
        // A set bit marks a digit already used in the row, column, or 3-by-3 box.
        int used = 0;
        // Add every row and column digit to the used mask.
        for (int i = 0; i < 9; i++) { used |= 1 << g[r][i]; used |= 1 << g[i][c]; }
        // Add every digit in this cell's 3-by-3 box.
        for (int y = r / 3 * 3; y < r / 3 * 3 + 3; y++) for (int x = c / 3 * 3; x < c / 3 * 3 + 3; x++) used |= 1 << g[y][x];
        // Build a mask with bits 1 through 9 set; bit zero is intentionally unused.
        int all = 0; for (int d = 1; d <= 9; d++) all |= 1 << d;
        // Remove used bits to leave only legal choices.
        return all & ~used;
    }

    /** Checks that no nonzero clue conflicts with another clue in its row, column, or box. */
    private boolean isConsistent(int[][] g) {
        // Visit every clue and temporarily clear it to calculate the legal digits around it.
        for (int r = 0; r < 9; r++) for (int c = 0; c < 9; c++) if (g[r][c] != 0) {
            int d = g[r][c]; g[r][c] = 0;
            // The original clue must still be a candidate after it has been removed.
            boolean valid = (candidates(g, r, c) & (1 << d)) != 0;
            // Restore the clue before either continuing or returning a conflict result.
            g[r][c] = d; if (!valid) return false;
        }
        // Every clue passed the peer check.
        return true;
    }
}
