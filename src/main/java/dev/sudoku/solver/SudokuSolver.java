package dev.sudoku.solver;

import dev.sudoku.model.Board;
import java.util.Optional;

/**
 * Strategy interface for solving a Sudoku board.
 * Implementations return a solved board when one exists and an empty result otherwise.
 */
public interface SudokuSolver {
    /**
     * Attempts to solve the supplied puzzle without changing its immutable input board.
     *
     * @param board puzzle clues and empty cells to solve
     * @return a solved board, or {@link Optional#empty()} for an invalid or unsolvable puzzle
     */
    Optional<Board> solve(Board board);
}
