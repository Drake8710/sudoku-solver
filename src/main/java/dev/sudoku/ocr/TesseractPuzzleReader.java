package dev.sudoku.ocr;

import dev.sudoku.model.Board;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;

/** Cell-by-cell OCR adapter. Tesseract executable must be installed and available on PATH. */
public final class TesseractPuzzleReader implements PuzzleReader {
    private final String executable;
    public TesseractPuzzleReader() { this(System.getenv().getOrDefault("TESSERACT_CMD", "tesseract")); }
    public TesseractPuzzleReader(String executable) { this.executable = executable; }
    @Override public Board read(Path imagePath) throws IOException, InterruptedException {
        BufferedImage image = ImageIO.read(imagePath.toFile());
        if (image == null) throw new IOException("This image format could not be opened.");
        if (image.getWidth() < 90 || image.getHeight() < 90) throw new IOException("The image is too small. Use a clear, front-facing puzzle image.");
        int[][] cells = new int[9][9];
        Path temp = Files.createTempDirectory("sudoku-ocr-");
        try {
            for (int r = 0; r < 9; r++) for (int c = 0; c < 9; c++) {
                int x0 = c * image.getWidth() / 9, x1 = (c + 1) * image.getWidth() / 9;
                int y0 = r * image.getHeight() / 9, y1 = (r + 1) * image.getHeight() / 9;
                int insetX = Math.max(1, (x1 - x0) / 9), insetY = Math.max(1, (y1 - y0) / 9);
                BufferedImage cell = new BufferedImage(120, 120, BufferedImage.TYPE_BYTE_BINARY);
                Graphics2D g = cell.createGraphics(); g.setColor(Color.WHITE); g.fillRect(0,0,120,120);
                g.drawImage(image, 10, 10, 110, 110, x0 + insetX, y0 + insetY, x1 - insetX, y1 - insetY, null); g.dispose();
                Path in = temp.resolve("cell.png"), out = temp.resolve("result"); ImageIO.write(cell, "png", in.toFile());
                Process p;
                try { p = new ProcessBuilder(executable, in.toString(), out.toString(), "--psm", "10", "-c", "tessedit_char_whitelist=123456789", "-c", "classify_bln_numeric_mode=1").redirectErrorStream(true).start(); }
                catch (IOException e) { throw new IOException("Tesseract OCR was not found. Install Tesseract and make sure it is on PATH.", e); }
                if (!p.waitFor(10, TimeUnit.SECONDS)) { p.destroyForcibly(); throw new IOException("OCR timed out. Try a smaller, clearer image."); }
                if (p.exitValue() == 0) {
                    String text = Files.exists(temp.resolve("result.txt")) ? Files.readString(temp.resolve("result.txt")).trim() : "";
                    if (!text.isEmpty() && Character.isDigit(text.charAt(0))) { int d = Character.digit(text.charAt(0), 10); if (d >= 1 && d <= 9) cells[r][c] = d; }
                }
            }
        } finally { try (var paths = Files.walk(temp)) { paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> { try { Files.deleteIfExists(path); } catch (IOException ignored) {} }); } }
        if (new Board(cells).clues() < 17) throw new IOException("I could not read enough digits. Use a clear, straight-on image with the full 9×9 grid visible.");
        return new Board(cells);
    }
}
