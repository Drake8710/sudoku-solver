package dev.sudoku.solver;

import dev.sudoku.model.Board;
import java.util.Optional;

/** Backtracking strategy with minimum-remaining-values cell selection. */
public final class BacktrackingSolver implements SudokuSolver {
    @Override public Optional<Board> solve(Board board) {
        int[][] grid = board.toArray();
        if (!isConsistent(grid)) return Optional.empty();
        return search(grid) ? Optional.of(new Board(grid)) : Optional.empty();
    }
    private boolean search(int[][] g) {
        int bestR = -1, bestC = -1, bestMask = 0, bestCount = 10;
        for (int r = 0; r < 9; r++) for (int c = 0; c < 9; c++) if (g[r][c] == 0) {
            int mask = candidates(g, r, c), count = Integer.bitCount(mask);
            if (count == 0) return false;
            if (count < bestCount) { bestCount = count; bestMask = mask; bestR = r; bestC = c; }
        }
        if (bestR < 0) return true;
        for (int d = 1; d <= 9; d++) if ((bestMask & (1 << d)) != 0) {
            g[bestR][bestC] = d;
            if (search(g)) return true;
            g[bestR][bestC] = 0;
        }
        return false;
    }
    private int candidates(int[][] g, int r, int c) {
        int used = 0;
        for (int i = 0; i < 9; i++) { used |= 1 << g[r][i]; used |= 1 << g[i][c]; }
        for (int y = r / 3 * 3; y < r / 3 * 3 + 3; y++) for (int x = c / 3 * 3; x < c / 3 * 3 + 3; x++) used |= 1 << g[y][x];
        int all = 0; for (int d = 1; d <= 9; d++) all |= 1 << d;
        return all & ~used;
    }
    private boolean isConsistent(int[][] g) {
        for (int r = 0; r < 9; r++) for (int c = 0; c < 9; c++) if (g[r][c] != 0) {
            int d = g[r][c]; g[r][c] = 0;
            boolean valid = (candidates(g, r, c) & (1 << d)) != 0;
            g[r][c] = d; if (!valid) return false;
        }
        return true;
    }
}
