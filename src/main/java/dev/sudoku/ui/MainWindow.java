package dev.sudoku.ui;

import dev.sudoku.model.Board;
import dev.sudoku.ocr.PuzzleReader;
import dev.sudoku.ocr.TesseractPuzzleReader;
import dev.sudoku.solver.BacktrackingSolver;
import dev.sudoku.solver.SudokuSolver;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.Optional;

public final class MainWindow extends JFrame {
    private final PuzzleReader reader = new TesseractPuzzleReader();
    private final SudokuSolver solver = new BacktrackingSolver();
    private final SudokuGrid grid = new SudokuGrid();
    private final JLabel preview = new JLabel("Choose a puzzle image to begin", SwingConstants.CENTER);
    private final JLabel status = new JLabel("Upload a clear image of a 9 × 9 Sudoku puzzle.");
    private final JButton upload = new JButton("  Upload puzzle image  ");
    public MainWindow() {
        super("Sudoku Solver"); setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); setMinimumSize(new Dimension(900, 620)); setSize(1000, 680); setLocationRelativeTo(null);
        getContentPane().setBackground(new Color(248,250,252)); setLayout(new BorderLayout());
        JPanel root = new JPanel(new BorderLayout(0, 18)); root.setOpaque(false); root.setBorder(BorderFactory.createEmptyBorder(26,32,24,32)); add(root);
        JLabel title = new JLabel("Sudoku Solver"); title.setFont(new Font("SansSerif", Font.BOLD, 27)); title.setForeground(new Color(15,23,42));
        JLabel subtitle = new JLabel("Turn a puzzle photo into a solution."); subtitle.setForeground(new Color(100,116,139));
        JPanel heading = new JPanel(new GridLayout(2,1,0,5)); heading.setOpaque(false); heading.add(title); heading.add(subtitle); root.add(heading, BorderLayout.NORTH);
        JPanel content = new JPanel(new GridLayout(1,2,24,0)); content.setOpaque(false); root.add(content, BorderLayout.CENTER);
        JPanel left = card("PUZZLE IMAGE"); left.setLayout(new BorderLayout(0,14)); preview.setForeground(new Color(100,116,139)); preview.setBackground(Color.WHITE); preview.setOpaque(true); preview.setBorder(BorderFactory.createDashedBorder(new Color(203,213,225),1,5,3,true));
        upload.setFocusPainted(false); upload.setFont(new Font("SansSerif",Font.BOLD,14)); upload.setForeground(Color.WHITE); upload.setBackground(new Color(37,99,235)); upload.setBorder(BorderFactory.createEmptyBorder(13,18,13,18)); upload.addActionListener(e -> chooseImage());
        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT,0,0)); buttonRow.setOpaque(false); buttonRow.add(upload);
        left.add(preview,BorderLayout.CENTER); left.add(buttonRow,BorderLayout.SOUTH); content.add(left);
        JPanel right = card("SOLUTION"); right.setLayout(new BorderLayout(0,12)); right.add(grid,BorderLayout.CENTER); content.add(right);
        status.setForeground(new Color(71,85,105)); status.setFont(new Font("SansSerif",Font.PLAIN,13)); root.add(status,BorderLayout.SOUTH);
    }
    private JPanel card(String caption) {
        JPanel panel = new JPanel(new BorderLayout(0,14)); panel.setBackground(Color.WHITE); panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(226,232,240)),BorderFactory.createEmptyBorder(18,18,18,18)));
        JLabel label = new JLabel(caption); label.setFont(new Font("SansSerif",Font.BOLD,11)); label.setForeground(new Color(100,116,139)); panel.add(label,BorderLayout.NORTH); return panel;
    }
    private void chooseImage() {
        JFileChooser chooser = new JFileChooser(); chooser.setDialogTitle("Choose a Sudoku image"); chooser.setFileFilter(new FileNameExtensionFilter("Image files (PNG, JPG, BMP)","png","jpg","jpeg","bmp"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) process(chooser.getSelectedFile());
    }
    private void process(File file) {
        upload.setEnabled(false); grid.clear(); status.setText("Reading the puzzle and finding a solution…");
        try { BufferedImage image = javax.imageio.ImageIO.read(file); if (image != null) { Image scaled = image.getScaledInstance(340, 340, Image.SCALE_SMOOTH); preview.setIcon(new ImageIcon(scaled)); preview.setText(""); } }
        catch (Exception ignored) { }
        new SwingWorker<Board,Void>() {
            private int solvedClues;
            @Override protected Board doInBackground() throws Exception { Board puzzle = reader.read(Path.of(file.toURI())); int clueCount = puzzle.clues(); Optional<Board> answer = solver.solve(puzzle); if (answer.isEmpty()) throw new IllegalArgumentException("The detected digits do not form a valid Sudoku puzzle."); solvedClues = clueCount; return answer.get(); }
            @Override protected void done() { upload.setEnabled(true); try { Board solved = get(); grid.setBoard(solved); status.setText("Solved. " + solvedClues + " digits were recognized from the image."); } catch (Exception ex) { Throwable cause = ex.getCause() == null ? ex : ex.getCause(); status.setText("Could not solve this image."); JOptionPane.showMessageDialog(MainWindow.this,cause.getMessage(),"Unable to solve puzzle",JOptionPane.WARNING_MESSAGE); } }
        }.execute();
    }
}
