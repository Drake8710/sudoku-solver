package dev.sudoku.ocr;

import dev.sudoku.model.Board;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/**
 * Reads a Sudoku image with Tesseract and maps recognized digits into a {@link Board}.
 * The full-image TSV pass is preferred for speed; cell-by-cell OCR is a fallback for
 * images whose colors or grid style prevent page-level recognition.
 */
public final class TesseractPuzzleReader implements PuzzleReader {
    /** Executable name or absolute path used to start Tesseract. */
    private final String executable;

    /** Uses {@code TESSERACT_CMD} when configured, or the standard {@code tesseract} command. */
    public TesseractPuzzleReader() {
        // Let users point to a nonstandard installation without changing the application code.
        this(System.getenv().getOrDefault("TESSERACT_CMD", "tesseract"));
    }

    /**
     * Creates a reader that invokes the specified executable.
     *
     * @param executable command name or path to the Tesseract executable
     */
    public TesseractPuzzleReader(String executable) {
        this.executable = executable;
    }

    /**
     * Opens an image, detects its grid, recognizes its clues, and returns the extracted board.
     *
     * @param imagePath path to a supported image file
     * @return the 9-by-9 board recognized from the image
     * @throws IOException if the image, grid, OCR executable, or recognized clue count is invalid
     * @throws InterruptedException if waiting for Tesseract is interrupted
     */
    @Override
    public Board read(Path imagePath) throws IOException, InterruptedException {
        // Decode the image using Java's installed image readers.
        BufferedImage image = ImageIO.read(imagePath.toFile());
        // A null result means the file is not a supported image format.
        if (image == null) throw new IOException("This image format could not be opened.");
        // Reject tiny images before any pixel analysis or external OCR work.
        if (image.getWidth() < 90 || image.getHeight() < 90) {
            throw new IOException("The image is too small. Use a clear, front-facing puzzle image.");
        }

        // Find the outer edges of the puzzle so OCR coordinates can be assigned to cells.
        GridBounds grid = detectGrid(image);
        // Try a single, fast OCR pass and map each word back into its grid cell.
        String tsv = recognize(imagePath);
        int[][] cells = parseTsv(tsv, grid);
        // If the page-level pass found too few clues, retry one cell at a time.
        if (clueCount(cells) < 17) {
            cells = readCells(image, grid);
        }
        // Board validates dimensions and digit ranges while copying the OCR result.
        Board board = new Board(cells);
        // Fewer than 17 clues is below the minimum for a standard unique Sudoku puzzle.
        if (board.clues() < 17) {
            throw new IOException("I could not read enough digits. Use a clear, straight-on image with the full 9×9 grid visible.");
        }
        // Return only a structurally valid board with enough recognized clues to attempt solving.
        return board;
    }

    /** Runs Tesseract once on the complete image and returns its tab-separated word data. */
    private String recognize(Path imagePath) throws IOException, InterruptedException {
        Process process;
        try {
            // PSM 6 treats the puzzle as a text block; TSV includes each token's pixel bounds.
            process = new ProcessBuilder(executable, imagePath.toString(), "stdout", "--psm", "6",
                    "-c", "tessedit_char_whitelist=123456789", "tsv")
                    // Merge diagnostics with TSV so both streams are drained together after exit.
                    .redirectErrorStream(true)
                    .start();
        } catch (IOException e) {
            // Convert the operating-system process error into an actionable application message.
            throw new IOException("Tesseract OCR was not found. Install Tesseract and make sure it is on PATH.", e);
        }

        // Prevent an OCR process from hanging indefinitely on malformed or unusually large input.
        if (!process.waitFor(20, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new IOException("OCR timed out. Try a smaller, clearer image.");
        }
        // Read the completed TSV and any diagnostics emitted by Tesseract.
        String output = new String(process.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        // A nonzero exit status means Tesseract could not process the image successfully.
        if (process.exitValue() != 0) {
            throw new IOException("Tesseract could not process this image. Check that it is a supported image file.");
        }
        // The caller parses word-level rows and ignores the header and diagnostic text.
        return output;
    }

    /**
     * Converts Tesseract TSV word rows into board cells using each token's bounding box.
     * Multi-digit tokens are spread evenly across the box to handle digits in adjacent cells.
     */
    private int[][] parseTsv(String tsv, GridBounds grid) {
        // Java arrays default to zero, matching the board's representation for empty cells.
        int[][] cells = new int[9][9];
        // TSV is line-oriented; each word row contains level, bounds, confidence, and text columns.
        for (String line : tsv.split("\\R")) {
            String[] fields = line.split("\\t", 12);
            // Level 5 rows are recognized words; skip headers, page rows, and block rows.
            if (fields.length < 12 || !"5".equals(fields[0])) continue;
            try {
                // Read the word rectangle from TSV columns 6 through 9.
                int left = Integer.parseInt(fields[6]);
                int top = Integer.parseInt(fields[7]);
                int width = Integer.parseInt(fields[8]);
                int height = Integer.parseInt(fields[9]);
                // Discard whitespace and OCR symbols while keeping Sudoku digits 1 through 9.
                String text = fields[11].replaceAll("[^1-9]", "");
                for (int i = 0; i < text.length(); i++) {
                    // A Tesseract word can contain digits from adjacent cells (for example, "29").
                    // Spread those digit centers across its OCR bounding box before assigning cells.
                    double digitX = left + width * (i + 0.5) / text.length();
                    double digitY = top + height / 2.0;
                    // Convert the pixel center into zero-based column and row indices.
                    int column = (int) ((digitX - grid.left) * 9 / (grid.right - grid.left));
                    int row = (int) ((digitY - grid.top) * 9 / (grid.bottom - grid.top));
                    // Ignore boxes outside the detected grid, such as page noise or nearby text.
                    if (row >= 0 && row < 9 && column >= 0 && column < 9) {
                        cells[row][column] = Character.digit(text.charAt(i), 10);
                    }
                }
            } catch (NumberFormatException ignored) {
                // Ignore malformed or diagnostic rows from Tesseract's TSV output.
            }
        }
        // Return the partially filled grid; zeroes represent unreadable or empty cells.
        return cells;
    }

    /**
     * Retries OCR on individual enlarged cells after a weak full-page result.
     *
     * @param image source puzzle image
     * @param grid detected outer grid bounds used to calculate cell crops
     * @return a 9-by-9 array containing recognized digits and zeroes for empty cells
     * @throws IOException if a crop cannot be written or Tesseract cannot be started
     * @throws InterruptedException if the calling thread is interrupted while waiting for OCR
     */
    private int[][] readCells(BufferedImage image, GridBounds grid) throws IOException, InterruptedException {
        // Use a zero-filled array so cells Tesseract leaves blank remain empty.
        int[][] cells = new int[9][9];
        // Store one reusable crop in a private temporary folder.
        Path temp = Files.createTempDirectory("sudoku-ocr-");
        try {
            Path cellFile = temp.resolve("cell.png");
            // Process every cell independently to remove grid lines from OCR input.
            for (int row = 0; row < 9; row++) {
                for (int column = 0; column < 9; column++) {
                    // Calculate this cell's pixel rectangle from the detected board bounds.
                    int x0 = grid.xAt(column), x1 = grid.xAt(column + 1);
                    int y0 = grid.yAt(row), y1 = grid.yAt(row + 1);
                    // Exclude the cell borders so grid lines are not mistaken for digit strokes.
                    int insetX = Math.max(1, (x1 - x0) / 10);
                    int insetY = Math.max(1, (y1 - y0) / 10);
                    // Binary pixels and upscaling improve contrast for the OCR engine.
                    BufferedImage cell = new BufferedImage(180, 180, BufferedImage.TYPE_BYTE_BINARY);
                    Graphics2D graphics = cell.createGraphics();
                    graphics.setColor(Color.WHITE);
                    graphics.fillRect(0, 0, cell.getWidth(), cell.getHeight());
                    graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    // Place the cropped source cell inside a white margin to aid segmentation.
                    graphics.drawImage(image, 15, 15, 165, 165,
                            x0 + insetX, y0 + insetY, x1 - insetX, y1 - insetY, null);
                    // Release graphics resources before saving the crop.
                    graphics.dispose();
                    ImageIO.write(cell, "png", cellFile.toFile());

                    Process process;
                    try {
                        // PSM 7 treats the single cropped digit as a one-line OCR input.
                        process = new ProcessBuilder(executable, cellFile.toString(), "stdout", "--psm", "7",
                                "-c", "tessedit_char_whitelist=123456789")
                                .redirectErrorStream(true)
                                .start();
                    } catch (IOException e) {
                        // Keep the error actionable even when Tesseract is unavailable on a fallback.
                        throw new IOException("Tesseract OCR was not found. Install Tesseract and make sure it is on PATH.", e);
                    }
                    // Limit each per-cell process so one difficult crop cannot block the whole upload.
                    if (!process.waitFor(5, TimeUnit.SECONDS)) {
                        process.destroyForcibly();
                        throw new IOException("OCR timed out. Try a smaller, clearer image.");
                    }
                    // Store only a single allowed Sudoku digit; blank output means an empty cell.
                    if (process.exitValue() == 0) {
                        String text = new String(process.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).trim();
                        if (!text.isEmpty() && text.charAt(0) >= '1' && text.charAt(0) <= '9') {
                            cells[row][column] = text.charAt(0) - '0';
                        }
                    }
                }
            }
        } finally {
            // Delete the crop file and its directory whether OCR succeeds or throws an error.
            try (var files = Files.walk(temp)) {
                files.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                    try { Files.deleteIfExists(path); } catch (IOException ignored) { }
                });
            }
        }
        // Return the fallback's digit grid for the usual Board validation step.
        return cells;
    }

    /** Counts nonempty entries in an OCR grid before it is wrapped in a Board. */
    private int clueCount(int[][] cells) {
        int count = 0;
        // Count each nonzero cell as one recognized clue.
        for (int[] row : cells) for (int digit : row) if (digit != 0) count++;
        return count;
    }

    /** Locates the outer grid lines, retrying with a lighter threshold for pale print styles. */
    private GridBounds detectGrid(BufferedImage image) throws IOException {
        // Start with a dark threshold that ignores most paper and cell-fill colors.
        int[] vertical = strongLineCenters(image, true, 145);
        int[] horizontal = strongLineCenters(image, false, 145);
        // Pale grid lines require a higher brightness threshold to be included in projections.
        if (vertical.length < 4 || horizontal.length < 4) {
            // Some print styles use very pale box lines. A higher threshold sees those lines
            // against white paper while still requiring each candidate line to span most of the grid.
            vertical = strongLineCenters(image, true, 245);
            horizontal = strongLineCenters(image, false, 245);
        }
        if (vertical.length < 4 || horizontal.length < 4) {
            throw new IOException("I could not find the Sudoku grid. Use a clear, straight-on image with the full 9×9 grid visible.");
        }
        // The first and last detected major lines bound the nine equal cell intervals.
        int left = vertical[0], right = vertical[vertical.length - 1];
        int top = horizontal[0], bottom = horizontal[horizontal.length - 1];
        // Reject line-like marks that do not span a puzzle-sized area.
        if (right - left < 90 || bottom - top < 90) {
            throw new IOException("The detected Sudoku grid is too small. Use a larger image.");
        }
        return new GridBounds(left, top, right, bottom);
    }

    /**
     * Finds continuous lines by counting pixels darker than a threshold at each coordinate.
     * Adjacent qualifying coordinates are combined into one line center.
     *
     * @param image image to inspect
     * @param vertical true to project vertical lines; false to project horizontal lines
     * @param threshold grayscale value below which a pixel counts as dark
     * @return sorted center coordinates of continuous candidate grid lines
     */
    private int[] strongLineCenters(BufferedImage image, boolean vertical, int threshold) {
        // Select which image dimension is scanned and which dimension each line must span.
        int axisLength = vertical ? image.getWidth() : image.getHeight();
        int crossLength = vertical ? image.getHeight() : image.getWidth();
        // Reserve enough space for at most one detected center per image coordinate.
        int[] centers = new int[axisLength];
        int centerCount = 0;
        // Weighted totals calculate the center of each adjacent run of strong coordinates.
        int weightedPosition = 0;
        int weight = 0;

        // Scan every column or row and count pixels that pass the grayscale threshold.
        for (int position = 0; position < axisLength; position++) {
            int darkPixels = 0;
            for (int cross = 0; cross < crossLength; cross++) {
                // Select a pixel from the current column or row.
                int rgb = vertical ? image.getRGB(position, cross) : image.getRGB(cross, position);
                // Extract RGB channels from Java's packed ARGB pixel value.
                int red = (rgb >>> 16) & 0xff;
                int green = (rgb >>> 8) & 0xff;
                int blue = rgb & 0xff;
                // Convert color to perceived brightness before testing the threshold.
                int gray = (red * 299 + green * 587 + blue * 114) / 1000;
                if (gray < threshold) darkPixels++;
            }

            // A grid line should cover most of the perpendicular image dimension.
            if (darkPixels >= crossLength * 0.55) {
                // Weight coordinates by pixel coverage so wider/darker runs center correctly.
                weightedPosition += position * darkPixels;
                weight += darkPixels;
            } else if (weight > 0) {
                // A nonqualifying coordinate ends the current line run; save its center.
                centers[centerCount++] = weightedPosition / weight;
                weightedPosition = 0;
                weight = 0;
            }
        }
        // The last detected run may extend to the image boundary, so close it explicitly.
        if (weight > 0) centers[centerCount++] = weightedPosition / weight;
        // Trim unused array entries while preserving sorted scan order.
        return java.util.Arrays.copyOf(centers, centerCount);
    }

    /** Stores the pixel edges that define a 9-by-9 grid. */
    private record GridBounds(int left, int top, int right, int bottom) {
        /** Maps a zero-based column boundary (0..9) to an image x coordinate. */
        int xAt(int column) { return left + (right - left) * column / 9; }
        /** Maps a zero-based row boundary (0..9) to an image y coordinate. */
        int yAt(int row) { return top + (bottom - top) * row / 9; }
    }
}
