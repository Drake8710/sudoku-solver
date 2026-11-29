package dev.sudoku.ocr;

import dev.sudoku.model.Board;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Abstraction for converting a puzzle image into a board of recognized clues.
 * Different OCR engines can be substituted without changing the window or solver.
 */
public interface PuzzleReader {
    /**
     * Reads a puzzle image and returns the digits recognized in its cells.
     *
     * @param image file path of the image to read
     * @return board containing recognized digits and zeroes for empty cells
     * @throws IOException if the image cannot be opened or OCR cannot read it
     * @throws InterruptedException if the calling thread is interrupted while waiting for OCR
     */
    Board read(Path image) throws IOException, InterruptedException;
}
