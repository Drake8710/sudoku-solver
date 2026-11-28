package dev.sudoku.ocr;

import dev.sudoku.model.Board;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

public interface PuzzleReader { Board read(Path image) throws IOException, InterruptedException; }
