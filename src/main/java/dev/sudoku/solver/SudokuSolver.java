package dev.sudoku.solver;

import dev.sudoku.model.Board;
import java.util.Optional;

public interface SudokuSolver { Optional<Board> solve(Board board); }
