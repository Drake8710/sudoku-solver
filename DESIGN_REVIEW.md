# Design Review

## Review result

The code keeps clear boundaries between puzzle data, solving, OCR, and the UI, and it uses
relevant Gang of Four (GoF) patterns. Dependency Inversion and Open/Closed are only partially
applied because the UI creates concrete implementations directly.

## SOLID principles

| Principle | Finding |
| --- | --- |
| **Single Responsibility** | `Board`, `BacktrackingSolver`, and `SudokuGrid` each have focused roles. `TesseractPuzzleReader` handles image loading, grid detection, OCR execution, TSV parsing, and fallback cropping. These tasks are cohesive as image reading, though this class is the clearest candidate for further separation. |
| **Open/Closed** | The reader and solver interfaces allow alternate strategies, but adding one currently requires changing the concrete construction in `MainWindow`. |
| **Liskov Substitution** | No contract violations are apparent. There is only one implementation of each interface, so substitution across multiple implementations is not demonstrated. |
| **Interface Segregation** | `PuzzleReader` and `SudokuSolver` are small, focused, single-method interfaces. |
| **Dependency Inversion** | `MainWindow` stores dependencies as interfaces, but directly constructs `TesseractPuzzleReader` and `BacktrackingSolver`. Constructor injection and wiring in the app entry point would complete this boundary. |

## GoF patterns

- **Strategy:** `PuzzleReader` and `SudokuSolver` define interchangeable behaviors.
- **Adapter:** `TesseractPuzzleReader` adapts the external Tesseract command to the `PuzzleReader` interface.
- **Observer:** Swing `ActionListener`s handle button events.

`Board` is an immutable value object, not a GoF pattern. No attempt is made to use all 23 GoF
patterns; the patterns listed above fit the app's current structure.

## Relevant code

- [`MainWindow.java`](src/main/java/dev/sudoku/ui/MainWindow.java) wires the UI actions to OCR and solving.
- [`PuzzleReader.java`](src/main/java/dev/sudoku/ocr/PuzzleReader.java) defines the OCR strategy interface.
- [`SudokuSolver.java`](src/main/java/dev/sudoku/solver/SudokuSolver.java) defines the solving strategy interface.
- [`TesseractPuzzleReader.java`](src/main/java/dev/sudoku/ocr/TesseractPuzzleReader.java) adapts Tesseract to the reader interface.
- [`Board.java`](src/main/java/dev/sudoku/model/Board.java) stores validated, immutable puzzle data.

This review was a static code inspection. No code was changed as part of the review, and tests were
not rerun.
