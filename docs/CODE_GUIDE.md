# Java Code Guide

This guide describes the Java classes and methods in the order the app uses them. The Java
source also contains Javadoc above its classes and methods, plus inline comments beside the
important statements. Read those comments together with this guide for a statement-by-statement
walkthrough.

## Class map

| Class | Responsibility |
| --- | --- |
| `SudokuSolverApp` | Starts Swing and opens the main window. |
| `MainWindow` | Lets the user choose an image, runs OCR and solving in the background, and shows results. |
| `PuzzleReader` | Defines the replaceable image-to-board interface. |
| `TesseractPuzzleReader` | Finds the grid and converts Tesseract output into a `Board`. |
| `SudokuSolver` | Defines the replaceable board-solving interface. |
| `BacktrackingSolver` | Checks clues and searches for a valid completion. |
| `Board` | Stores a validated immutable 9-by-9 board. |
| `SudokuGrid` | Displays a board as Swing labels. |

## Startup: `SudokuSolverApp`

### Private constructor

The constructor is private because the class has no instance state; it is only an application
entry point.

### `main(String[] args)`

1. `SwingUtilities.invokeLater` queues startup on Swing's event-dispatch thread, where UI work
   belongs.
2. `UIManager.setLookAndFeel` asks Swing to use the current operating system's widget style.
3. The `catch` deliberately ignores look-and-feel errors so a missing native theme does not stop
   startup.
4. `new MainWindow().setVisible(true)` constructs and displays the app window.

## UI: `MainWindow`

### Fields

1. `reader` is typed as `PuzzleReader`, so the window depends on an interface and can replace the
   OCR implementation.
2. `solver` is typed as `SudokuSolver`, separating solving from both UI and OCR.
3. `grid` owns the visual presentation of the answer.
4. `preview`, `status`, and `upload` are the image preview, progress/result text, and image-selection action.
5. `solve` starts OCR only after an image is selected; `selectedFile` stores that image until it is solved or replaced.
6. `clear` restores the initial preview, selected-file, status, and solution-grid state.

### `MainWindow()`

1. The first statements configure title, close behavior, minimum and initial size, and centered
   placement.
2. The content pane and root panel establish the background, padding, and main `BorderLayout`.
3. `title`, `subtitle`, and `heading` create a two-row heading and add it to the top of the root.
4. `content` creates two equal columns for the puzzle image and solution.
5. The left card receives the preview label and three actions: Upload calls `chooseImage()`, Solve
   calls `process(selectedFile)` and is enabled only after selection, and Clear calls
   `clearPuzzle()`.
6. The right card receives the `SudokuGrid` component.
7. The status label is styled and added to the bottom of the root panel.

### `card(String caption)`

1. A white `JPanel` with `BorderLayout` becomes the card container.
2. `setBorder` combines a thin outline with inside padding.
3. A small, muted label is created from `caption` and placed at the top.
4. The completed panel is returned for use in the main layout.

### `chooseImage()`

1. A `JFileChooser` is created and titled.
2. A filename filter limits visible choices to PNG, JPG/JPEG, and BMP images.
3. If the user approves a selection, the chosen `File` is passed to `selectImage`; canceling does
   nothing. This action does not start OCR.

### `selectImage(File file)`

1. Store the selected file so the Solve action can use it later.
2. Clear the old solution, enable Solve, and reset the preview component.
3. Load a scaled preview from the selected file. If preview decoding fails, leave the file
   selected so Solve can report the OCR reader's error.
4. Update the status text to tell the user that solving waits for a Solve click.

### `clearPuzzle()`

1. `grid.clear()` blanks all 81 solution cells.
2. `selectedFile` is set to `null`, and Solve is disabled until another image is selected.
3. `preview.setIcon(null)` removes the currently displayed photo.
4. `preview.setText(INITIAL_PREVIEW_TEXT)` restores the initial upload prompt.
5. `status.setText(INITIAL_STATUS_TEXT)` restores the startup status message.
6. Clear is disabled while a background solve is active, so a worker cannot repopulate the grid
   after a reset.

### `process(File file)`

1. The Upload, Solve, and Clear buttons are disabled to prevent overlapping actions.
2. The old solution is cleared and the status label reports progress.
3. `SwingWorker` moves OCR and solving off Swing's event thread so the window remains responsive.
   This worker starts only after the user clicks Solve.
4. `doInBackground()` converts the selected file URI to a `Path`, reads a `Board`, records its clue
   count, and asks the solver for a result.
5. An empty `Optional` becomes an error because the recognized clues are invalid or unsolvable.
6. On success, `done()` re-enables Upload and Clear, enables Solve for the selected image, retrieves
   the worker result, updates the grid, and reports the recognized clue count.
7. On failure, `done()` unwraps the background exception, updates the status, and displays a
   warning dialog. The actions are re-enabled so the user can retry, clear, or choose another image.

## Image input: `PuzzleReader` and `TesseractPuzzleReader`

### `PuzzleReader.read(Path image)`

This interface method accepts an image path and promises either a recognized `Board` or an
`IOException`. `InterruptedException` allows an implementation that waits on an external OCR
process to respect thread interruption.

### `TesseractPuzzleReader()`

1. Reads the optional `TESSERACT_CMD` environment variable.
2. Uses `tesseract` as the default command when the variable is absent.
3. Delegates to the explicit constructor so both constructors initialize the same field.

### `TesseractPuzzleReader(String executable)`

Stores the command name or full executable path that later `ProcessBuilder` calls use.

### `read(Path imagePath)`

1. `ImageIO.read` decodes the selected image. A `null` image means Java has no reader for its
   format, so an `IOException` is thrown.
2. Width and height checks reject images too small for reliable grid recognition.
3. `detectGrid` locates the board's outer boundaries before OCR coordinates are converted to
   rows and columns.
4. `recognize` tries a single Tesseract page-segmentation pass and returns TSV text.
5. `parseTsv` maps recognized words into a zero-filled 9-by-9 array.
6. If fewer than 17 cells were recognized, `readCells` retries one cell at a time.
7. `new Board(cells)` validates and defensively copies the resulting array.
8. A second 17-clue check reports an image-quality error if both OCR strategies found too few
   digits; otherwise the board is returned to the solver.

### `recognize(Path imagePath)`

1. `ProcessBuilder` invokes the configured executable on the whole image.
2. `--psm 6` asks Tesseract to treat the image as a text block; the whitelist limits output to
   Sudoku digits, and `tsv` requests word coordinates and confidence data.
3. Standard error is merged with standard output so process output can be read from one stream.
4. If the executable cannot start, the caught `IOException` is replaced with an installation and
   PATH hint.
5. `waitFor` imposes a 20-second timeout; a process that exceeds it is forcibly stopped.
6. Completed output is decoded as UTF-8. A nonzero exit status becomes an image-processing error.
7. The TSV string is returned to the parser.

### `parseTsv(String tsv, GridBounds grid)`

1. A zero-filled `int[9][9]` represents cells not yet recognized.
2. The TSV is split into lines, then each line is split into up to 12 tab-separated fields.
3. Rows whose level is not `5` are skipped; level `5` is Tesseract's word-level row.
4. The parser reads the word's left, top, width, and height fields.
5. Non-Sudoku characters are removed from the text, leaving only digits 1 through 9.
6. For each remaining character, its estimated center is spread evenly across the word box. This
   handles adjacent cell digits that Tesseract combines into one word such as `29`.
7. Pixel centers are scaled against the detected bounds into zero-based row and column numbers.
8. Coordinates outside the board are skipped; valid digits are stored in their cells.
9. Malformed numeric fields are ignored, and the partial grid is returned.

### `readCells(BufferedImage image, GridBounds grid)`

1. A zero-filled grid and temporary directory are created for the retry pass.
2. Nested row and column loops calculate each cell's rectangle from `GridBounds`.
3. An inset excludes the grid lines around each cell.
4. A 180-by-180 binary image is filled white, then the cell content is enlarged into its center
   with bicubic interpolation.
5. `ImageIO.write` saves the crop to a temporary PNG.
6. Tesseract runs with PSM 7, treating the crop as one line, and with the digit whitelist enabled.
7. Each process has a five-second timeout. A timeout stops OCR and reports a useful error.
8. The first valid output digit is copied to the matching row and column; blank output leaves zero.
9. The `finally` block walks the temporary directory in reverse order and deletes its contents,
   including when processing throws an exception.
10. The completed fallback grid is returned.

### `clueCount(int[][] cells)`

Starts a counter at zero, visits every row and digit, increments for each nonzero value, and returns
the number of recognized clues.

### `detectGrid(BufferedImage image)`

1. `strongLineCenters` first searches vertical and horizontal lines using a dark-pixel threshold
   of 145.
2. If either direction yields fewer than four candidate lines, it retries both directions at 245
   to find pale printed grid lines.
3. If either direction still has fewer than four lines, the reader reports that it could not find
   a Sudoku grid.
4. The first and last vertical centers become left and right edges; first and last horizontal
   centers become top and bottom edges.
5. A minimum span check rejects a small accidental shape; otherwise the four edges are returned
   in a `GridBounds` record.

### `strongLineCenters(BufferedImage image, boolean vertical, int threshold)`

1. `axisLength` is the width for vertical scans and the height for horizontal scans;
   `crossLength` is the opposite dimension.
2. An array is allocated to hold candidate line centers, and weighted totals are reset.
3. For each coordinate along the selected axis, every pixel across the image is inspected.
4. The packed ARGB value is split into red, green, and blue channels.
5. A weighted grayscale calculation estimates perceived brightness; values below `threshold`
   count as dark pixels.
6. If at least 55% of the perpendicular scan is dark, the coordinate joins the current line run.
   Its position is weighted by the dark-pixel count.
7. A coordinate that fails the threshold closes the current run; its weighted center is appended.
8. After scanning, a run that reaches the last image coordinate is appended too.
9. `Arrays.copyOf` returns only the populated centers.

### `GridBounds`

The record stores the four detected outer edges. `xAt(column)` and `yAt(row)` scale an index from
0 through 9 across the detected width or height, producing each cell's boundary coordinate.

## Puzzle data: `Board`

### `Board(int[][] cells)`

1. The input must contain exactly nine rows.
2. A new owned 9-by-9 array is allocated to keep the model immutable from callers.
3. Each source row must contain nine columns.
4. Every digit is checked to be between zero and nine.
5. Valid values are copied into the owned array.

### `get(int row, int col)`

Returns one cell's value directly. The array remains private, so a single integer cannot mutate the
board.

### `toArray()`

Streams over the internal rows, clones each row, and collects the clones into a new outer array.
Both array levels are therefore separate from the board's internal storage.

### `clues()`

Visits every value, counts values other than zero, and returns that count.

## Solving: `SudokuSolver` and `BacktrackingSolver`

### `SudokuSolver.solve(Board board)`

Defines the solver contract: return an `Optional` containing a completed board, or an empty
`Optional` when the clues conflict or have no solution.

### `BacktrackingSolver.solve(Board board)`

1. `toArray()` creates a mutable working copy of the immutable input.
2. `isConsistent` rejects duplicate clues before the search begins.
3. `search` tries assignments on the copy.
4. On success, a new `Board` copies the completed grid and is wrapped in `Optional`.
5. If search fails, `Optional.empty()` communicates that no completion exists.

### `search(int[][] g)`

1. `bestR`, `bestC`, `bestMask`, and `bestCount` track the best empty cell found so far.
2. Each empty cell's candidate mask is calculated, then `Integer.bitCount` counts its possible
   digits.
3. Zero candidates immediately fail this branch.
4. The cell with the smallest nonzero candidate count replaces the previous best (MRV heuristic).
5. If no empty cell was found, the grid is complete and the method returns `true`.
6. Digits 1 through 9 whose bits are set in `bestMask` are tried one at a time.
7. A guess is written into the working grid and `search` recurses.
8. A successful recursive result returns immediately, preserving all successful assignments.
9. A failed guess is reset to zero before the next candidate is tried.
10. If every candidate fails, the method returns `false` to ask its caller to backtrack.

### `candidates(int[][] g, int r, int c)`

1. `used` starts as an empty bit mask.
2. The row and column loop sets the bit for every digit found in either unit.
3. The box loops start at the top-left of the cell's 3-by-3 region and set bits for its values.
4. `all` is built with bits 1 through 9 set; bit zero is unused because zero means an empty cell.
5. `all & ~used` removes forbidden digits and returns the legal candidate mask.

### `isConsistent(int[][] g)`

1. Every nonzero clue is visited.
2. The clue is saved and its cell is temporarily changed to zero.
3. `candidates` determines whether the saved digit is legal among its peers.
4. The saved clue is restored before returning or continuing.
5. A clue missing from its candidate mask makes the method return `false`; otherwise all clues
   pass and the method returns `true`.

## Result rendering: `SudokuGrid`

### `SudokuGrid()`

1. A 9-by-9 `GridLayout`, white background, and outer border establish the board shape.
2. Nested loops create one `JLabel` per cell.
3. Labels center the digit, use a readable font, alternate subtle fills by 3-by-3 box, and use a
   dark foreground.
4. Matte borders draw thin cell lines and thicker separators at box boundaries.
5. Each label is stored in the `labels` array and added to the panel.
6. A preferred size gives the solution panel a readable starting dimension.

### `setBoard(Board board)`

Visits all cell coordinates and changes each label's text. Zero values become blank strings;
digits become decimal text.

### `clear()`

Visits each stored label and sets its text to an empty string before another image is processed.

## Tests

`BoardTest` documents the model tests for clue counts, defensive copying, dimensions, and digit
ranges. `BacktrackingSolverTest` documents successful solving, conflicting clues, an unsolvable
case, and validation of rows, columns, and 3-by-3 boxes.
