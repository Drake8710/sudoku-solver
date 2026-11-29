package dev.sudoku.ui;

import dev.sudoku.model.Board;
import dev.sudoku.ocr.PuzzleReader;
import dev.sudoku.ocr.TesseractPuzzleReader;
import dev.sudoku.solver.BacktrackingSolver;
import dev.sudoku.solver.SudokuSolver;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.Optional;

/** Main desktop window that coordinates image selection, OCR, solving, and result display. */
public final class MainWindow extends JFrame {
    /** Initial prompt shown before the user selects an image. */
    private static final String INITIAL_PREVIEW_TEXT = "Choose a puzzle image to begin";
    /** Initial status shown before processing begins. */
    private static final String INITIAL_STATUS_TEXT = "Upload a clear image of a 9 × 9 Sudoku puzzle.";

    /** Abstraction keeps the window independent of a specific OCR implementation. */
    private final PuzzleReader reader = new TesseractPuzzleReader();
    /** Solver strategy is separate from UI and image recognition. */
    private final SudokuSolver solver = new BacktrackingSolver();
    /** Component responsible only for displaying a 9-by-9 result board. */
    private final SudokuGrid grid = new SudokuGrid();
    /** Preview area displays the selected image or initial upload prompt. */
    private final JLabel preview = new JLabel(INITIAL_PREVIEW_TEXT, SwingConstants.CENTER);
    /** Status text reports what the user should do or what the app completed. */
    private final JLabel status = new JLabel(INITIAL_STATUS_TEXT);
    /** Upload button selects and previews an image without starting OCR. */
    private final JButton upload = new JButton("  Upload puzzle image  ");
    /** Solve button starts OCR and solving after an image has been selected. */
    private final JButton solve = new JButton("Solve");
    /** Currently selected image, or null until the user chooses one. */
    private File selectedFile;
    /** Button that restores the preview and solution panel to their initial state. */
    private final JButton clear = new JButton("  Clear  ");

    /** Creates and lays out the main application window. */
    public MainWindow() {
        // Set native window title, close behavior, starting size, and centered position.
        super("Sudoku Solver");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 620));
        setSize(1000, 680);
        setLocationRelativeTo(null);
        // Use a light app background and place the main content in a border layout.
        getContentPane().setBackground(new Color(248, 250, 252));
        setLayout(new BorderLayout());

        // Create the padded root panel that holds the heading, two cards, and status line.
        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setOpaque(false);
        root.setBorder(BorderFactory.createEmptyBorder(26, 32, 24, 32));
        add(root);

        // Build the title and subtitle as a vertically stacked heading.
        JLabel title = new JLabel("Sudoku Solver");
        title.setFont(new Font("SansSerif", Font.BOLD, 27));
        title.setForeground(new Color(15, 23, 42));
        JLabel subtitle = new JLabel("Turn a puzzle photo into a solution.");
        subtitle.setForeground(new Color(100, 116, 139));
        JPanel heading = new JPanel(new GridLayout(2, 1, 0, 5));
        heading.setOpaque(false);
        heading.add(title);
        heading.add(subtitle);
        root.add(heading, BorderLayout.NORTH);

        // Divide the center into matching puzzle-image and solution cards.
        JPanel content = new JPanel(new GridLayout(1, 2, 24, 0));
        content.setOpaque(false);
        root.add(content, BorderLayout.CENTER);

        // Prepare the left card and its upload preview area.
        JPanel left = card("PUZZLE IMAGE");
        left.setLayout(new BorderLayout(0, 14));
        preview.setForeground(new Color(100, 116, 139));
        preview.setBackground(Color.WHITE);
        preview.setOpaque(true);
        preview.setBorder(BorderFactory.createDashedBorder(new Color(203, 213, 225), 1, 5, 3, true));

        // Style the upload button and route clicks into the file chooser workflow.
        upload.setFocusPainted(false);
        upload.setFont(new Font("SansSerif", Font.BOLD, 14));
        upload.setForeground(Color.WHITE);
        upload.setBackground(new Color(37, 99, 235));
        upload.setBorder(BorderFactory.createEmptyBorder(13, 18, 13, 18));
        upload.addActionListener(event -> chooseImage());
        // Style Solve as a secondary action and keep it unavailable before an image is selected.
        solve.setFocusPainted(false);
        solve.setFont(new Font("SansSerif", Font.BOLD, 14));
        solve.setForeground(Color.WHITE);
        solve.setBackground(new Color(22, 163, 74));
        solve.setBorder(BorderFactory.createEmptyBorder(13, 24, 13, 24));
        solve.setEnabled(false);
        solve.addActionListener(event -> {
            if (selectedFile != null) process(selectedFile);
        });
        // Style the reset action with a neutral color so upload remains the primary action.
        clear.setFocusPainted(false);
        clear.setFont(new Font("SansSerif", Font.BOLD, 14));
        clear.setForeground(new Color(51, 65, 85));
        clear.setBackground(new Color(226, 232, 240));
        clear.setBorder(BorderFactory.createEmptyBorder(13, 18, 13, 18));
        clear.addActionListener(event -> clearPuzzle());
        // Place all image actions in a row under the preview.
        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttonRow.setOpaque(false);
        buttonRow.add(upload);
        buttonRow.add(solve);
        buttonRow.add(clear);
        left.add(preview, BorderLayout.CENTER);
        left.add(buttonRow, BorderLayout.SOUTH);
        content.add(left);

        // Place the Sudoku board in the right card so successful work is shown beside the photo.
        JPanel right = card("SOLUTION");
        right.setLayout(new BorderLayout(0, 12));
        right.add(grid, BorderLayout.CENTER);
        content.add(right);

        // Style and position the shared status message at the bottom of the root panel.
        status.setForeground(new Color(71, 85, 105));
        status.setFont(new Font("SansSerif", Font.PLAIN, 13));
        root.add(status, BorderLayout.SOUTH);
    }

    /**
     * Creates a white card with a small uppercase caption.
     *
     * @param caption text displayed at the card's top edge
     * @return configured card panel for the main window layout
     */
    private JPanel card(String caption) {
        // Create a card with a white background and space between its caption and content.
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(Color.WHITE);
        // Combine a subtle outline with interior padding.
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 232, 240)),
                BorderFactory.createEmptyBorder(18, 18, 18, 18)));

        // Add the card caption in small, muted bold text.
        JLabel label = new JLabel(caption);
        label.setFont(new Font("SansSerif", Font.BOLD, 11));
        label.setForeground(new Color(100, 116, 139));
        panel.add(label, BorderLayout.NORTH);
        return panel;
    }

    /** Opens a file chooser and previews a selected image without solving it. */
    private void chooseImage() {
        // Limit the chooser to image formats supported by the upload workflow.
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose a Sudoku image");
        chooser.setFileFilter(new FileNameExtensionFilter("Image files (PNG, JPG, BMP)", "png", "jpg", "jpeg", "bmp"));
        // Do nothing when the user cancels; otherwise remember and preview the selected file.
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            selectImage(chooser.getSelectedFile());
        }
    }

    /**
     * Stores a selected image, updates its preview, and enables the explicit Solve action.
     *
     * @param file image selected by the user
     */
    private void selectImage(File file) {
        // Keep the file for the Solve action and discard an answer from any previous image.
        selectedFile = file;
        grid.clear();
        solve.setEnabled(true);
        preview.setIcon(null);
        preview.setText("Loading image preview…");

        try {
            // Display a scaled preview while preserving the original file for OCR.
            BufferedImage image = javax.imageio.ImageIO.read(file);
            if (image == null) {
                preview.setText("Preview unavailable");
            } else {
                Image scaled = image.getScaledInstance(340, 340, Image.SCALE_SMOOTH);
                preview.setIcon(new ImageIcon(scaled));
                preview.setText("");
            }
            // Tell the user that OCR will wait until Solve is clicked.
            status.setText("Image ready. Click Solve when you are ready.");
        } catch (Exception exception) {
            // Keep the selected file available so Solve can show the reader's detailed error.
            preview.setText("Preview unavailable");
            status.setText("Image selected. Click Solve to try reading it.");
        }
    }

    /**
     * Updates the preview and runs image recognition and solving in a background worker.
     *
     * @param file image selected by the user
     */
    private void process(File file) {
        // Prevent duplicate uploads and solve requests while OCR and search are running.
        upload.setEnabled(false);
        solve.setEnabled(false);
        // Prevent reset while a worker could still add its result to the grid.
        clear.setEnabled(false);
        // Clear a prior answer and report progress to the user.
        grid.clear();
        status.setText("Reading the puzzle and finding a solution…");

        // Run slow image processing away from Swing's event thread so the window stays responsive.
        new SwingWorker<Board, Void>() {
            /** Number of clues recognized; shown after a successful result is displayed. */
            private int solvedClues;

            /** Performs OCR and solving on the worker thread. */
            @Override
            protected Board doInBackground() throws Exception {
                // Convert the selected file to a path and extract the puzzle clues.
                Board puzzle = reader.read(Path.of(file.toURI()));
                int clueCount = puzzle.clues();
                // Ask the solver strategy to find a complete board.
                Optional<Board> answer = solver.solve(puzzle);
                // Treat an empty result as an invalid or unsolvable set of recognized clues.
                if (answer.isEmpty()) {
                    throw new IllegalArgumentException("The detected digits do not form a valid Sudoku puzzle.");
                }
                solvedClues = clueCount;
                return answer.get();
            }

            /** Updates Swing components after background processing finishes. */
            @Override
            protected void done() {
                // Re-enable upload and allow retrying the currently selected image.
                upload.setEnabled(true);
                solve.setEnabled(selectedFile != null);
                clear.setEnabled(true);
                try {
                    // Retrieve the worker result, show it, and report how many clues OCR found.
                    Board solved = get();
                    grid.setBoard(solved);
                    status.setText("Solved. " + solvedClues + " digits were recognized from the image.");
                } catch (Exception exception) {
                    // SwingWorker wraps background failures; unwrap them for a readable dialog.
                    Throwable cause = exception.getCause() == null ? exception : exception.getCause();
                    status.setText("Could not solve this image.");
                    JOptionPane.showMessageDialog(MainWindow.this, cause.getMessage(),
                            "Unable to solve puzzle", JOptionPane.WARNING_MESSAGE);
                }
            }
        }.execute();
    }

    /** Clears the current solution and selected image, disables Solve, and restores initial prompts. */
    private void clearPuzzle() {
        // Forget the selected image and disable Solve until another image is chosen.
        selectedFile = null;
        solve.setEnabled(false);
        // Remove every displayed solution digit.
        grid.clear();
        // Remove the selected image and restore the initial preview prompt.
        preview.setIcon(null);
        preview.setText(INITIAL_PREVIEW_TEXT);
        // Return the status label to its startup message.
        status.setText(INITIAL_STATUS_TEXT);
    }
}
