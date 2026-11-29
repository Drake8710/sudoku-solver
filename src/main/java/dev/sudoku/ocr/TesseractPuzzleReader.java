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

/** Reads a Sudoku grid with Tesseract OCR. The executable must be available on PATH. */
public final class TesseractPuzzleReader implements PuzzleReader {
    private final String executable;

    public TesseractPuzzleReader() {
        this(System.getenv().getOrDefault("TESSERACT_CMD", "tesseract"));
    }

    public TesseractPuzzleReader(String executable) {
        this.executable = executable;
    }

    @Override
    public Board read(Path imagePath) throws IOException, InterruptedException {
        BufferedImage image = ImageIO.read(imagePath.toFile());
        if (image == null) throw new IOException("This image format could not be opened.");
        if (image.getWidth() < 90 || image.getHeight() < 90) {
            throw new IOException("The image is too small. Use a clear, front-facing puzzle image.");
        }

        GridBounds grid = detectGrid(image);
        String tsv = recognize(imagePath);
        int[][] cells = parseTsv(tsv, grid);
        if (clueCount(cells) < 17) {
            cells = readCells(image, grid);
        }
        Board board = new Board(cells);
        if (board.clues() < 17) {
            throw new IOException("I could not read enough digits. Use a clear, straight-on image with the full 9×9 grid visible.");
        }
        return board;
    }

    private String recognize(Path imagePath) throws IOException, InterruptedException {
        Process process;
        try {
            process = new ProcessBuilder(executable, imagePath.toString(), "stdout", "--psm", "6",
                    "-c", "tessedit_char_whitelist=123456789", "tsv")
                    .redirectErrorStream(true)
                    .start();
        } catch (IOException e) {
            throw new IOException("Tesseract OCR was not found. Install Tesseract and make sure it is on PATH.", e);
        }

        if (!process.waitFor(20, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new IOException("OCR timed out. Try a smaller, clearer image.");
        }
        String output = new String(process.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        if (process.exitValue() != 0) {
            throw new IOException("Tesseract could not process this image. Check that it is a supported image file.");
        }
        return output;
    }

    private int[][] parseTsv(String tsv, GridBounds grid) {
        int[][] cells = new int[9][9];
        for (String line : tsv.split("\\R")) {
            String[] fields = line.split("\\t", 12);
            if (fields.length < 12 || !"5".equals(fields[0])) continue;
            try {
                int left = Integer.parseInt(fields[6]);
                int top = Integer.parseInt(fields[7]);
                int width = Integer.parseInt(fields[8]);
                int height = Integer.parseInt(fields[9]);
                String text = fields[11].replaceAll("[^1-9]", "");
                for (int i = 0; i < text.length(); i++) {
                    // A Tesseract word can contain digits from adjacent cells (for example, "29").
                    // Spread those digit centers across its OCR bounding box before assigning cells.
                    double digitX = left + width * (i + 0.5) / text.length();
                    double digitY = top + height / 2.0;
                    int column = (int) ((digitX - grid.left) * 9 / (grid.right - grid.left));
                    int row = (int) ((digitY - grid.top) * 9 / (grid.bottom - grid.top));
                    if (row >= 0 && row < 9 && column >= 0 && column < 9) {
                        cells[row][column] = Character.digit(text.charAt(i), 10);
                    }
                }
            } catch (NumberFormatException ignored) {
                // Ignore malformed or diagnostic rows from Tesseract's TSV output.
            }
        }
        return cells;
    }

    private int[][] readCells(BufferedImage image, GridBounds grid) throws IOException, InterruptedException {
        int[][] cells = new int[9][9];
        Path temp = Files.createTempDirectory("sudoku-ocr-");
        try {
            Path cellFile = temp.resolve("cell.png");
            for (int row = 0; row < 9; row++) {
                for (int column = 0; column < 9; column++) {
                    int x0 = grid.xAt(column), x1 = grid.xAt(column + 1);
                    int y0 = grid.yAt(row), y1 = grid.yAt(row + 1);
                    int insetX = Math.max(1, (x1 - x0) / 10);
                    int insetY = Math.max(1, (y1 - y0) / 10);
                    BufferedImage cell = new BufferedImage(180, 180, BufferedImage.TYPE_BYTE_BINARY);
                    Graphics2D graphics = cell.createGraphics();
                    graphics.setColor(Color.WHITE);
                    graphics.fillRect(0, 0, cell.getWidth(), cell.getHeight());
                    graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    graphics.drawImage(image, 15, 15, 165, 165,
                            x0 + insetX, y0 + insetY, x1 - insetX, y1 - insetY, null);
                    graphics.dispose();
                    ImageIO.write(cell, "png", cellFile.toFile());

                    Process process;
                    try {
                        process = new ProcessBuilder(executable, cellFile.toString(), "stdout", "--psm", "7",
                                "-c", "tessedit_char_whitelist=123456789")
                                .redirectErrorStream(true)
                                .start();
                    } catch (IOException e) {
                        throw new IOException("Tesseract OCR was not found. Install Tesseract and make sure it is on PATH.", e);
                    }
                    if (!process.waitFor(5, TimeUnit.SECONDS)) {
                        process.destroyForcibly();
                        throw new IOException("OCR timed out. Try a smaller, clearer image.");
                    }
                    if (process.exitValue() == 0) {
                        String text = new String(process.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).trim();
                        if (!text.isEmpty() && text.charAt(0) >= '1' && text.charAt(0) <= '9') {
                            cells[row][column] = text.charAt(0) - '0';
                        }
                    }
                }
            }
        } finally {
            try (var files = Files.walk(temp)) {
                files.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                    try { Files.deleteIfExists(path); } catch (IOException ignored) { }
                });
            }
        }
        return cells;
    }

    private int clueCount(int[][] cells) {
        int count = 0;
        for (int[] row : cells) for (int digit : row) if (digit != 0) count++;
        return count;
    }

    private GridBounds detectGrid(BufferedImage image) throws IOException {
        int[] vertical = strongLineCenters(image, true, 145);
        int[] horizontal = strongLineCenters(image, false, 145);
        if (vertical.length < 4 || horizontal.length < 4) {
            // Some print styles use very pale box lines. A higher threshold sees those lines
            // against white paper while still requiring each candidate line to span most of the grid.
            vertical = strongLineCenters(image, true, 245);
            horizontal = strongLineCenters(image, false, 245);
        }
        if (vertical.length < 4 || horizontal.length < 4) {
            throw new IOException("I could not find the Sudoku grid. Use a clear, straight-on image with the full 9×9 grid visible.");
        }
        int left = vertical[0], right = vertical[vertical.length - 1];
        int top = horizontal[0], bottom = horizontal[horizontal.length - 1];
        if (right - left < 90 || bottom - top < 90) {
            throw new IOException("The detected Sudoku grid is too small. Use a larger image.");
        }
        return new GridBounds(left, top, right, bottom);
    }

    /** Finds the dark 3x3 box lines from their projection across the image. */
    private int[] strongLineCenters(BufferedImage image, boolean vertical, int threshold) {
        int axisLength = vertical ? image.getWidth() : image.getHeight();
        int crossLength = vertical ? image.getHeight() : image.getWidth();
        int[] centers = new int[axisLength];
        int centerCount = 0;
        int weightedPosition = 0;
        int weight = 0;

        for (int position = 0; position < axisLength; position++) {
            int darkPixels = 0;
            for (int cross = 0; cross < crossLength; cross++) {
                int rgb = vertical ? image.getRGB(position, cross) : image.getRGB(cross, position);
                int red = (rgb >>> 16) & 0xff;
                int green = (rgb >>> 8) & 0xff;
                int blue = rgb & 0xff;
                int gray = (red * 299 + green * 587 + blue * 114) / 1000;
                if (gray < threshold) darkPixels++;
            }

            if (darkPixels >= crossLength * 0.55) {
                weightedPosition += position * darkPixels;
                weight += darkPixels;
            } else if (weight > 0) {
                centers[centerCount++] = weightedPosition / weight;
                weightedPosition = 0;
                weight = 0;
            }
        }
        if (weight > 0) centers[centerCount++] = weightedPosition / weight;
        return java.util.Arrays.copyOf(centers, centerCount);
    }

    private record GridBounds(int left, int top, int right, int bottom) {
        int xAt(int column) { return left + (right - left) * column / 9; }
        int yAt(int row) { return top + (bottom - top) * row / 9; }
    }
}
