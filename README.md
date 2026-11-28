# Sudoku Solver

A small Java desktop app for turning a clear Sudoku image into a solved 9×9 grid. It runs on Windows, macOS, and Linux with Java 17 or later. Swing provides the interface, Tesseract reads the image, and a backtracking solver completes the puzzle.

## Run it

1. Install a Java 17+ JDK and Maven.
2. Install Tesseract OCR and make sure the `tesseract` command is available on your PATH. If its executable has a different name or location, set `TESSERACT_CMD` to that path.
3. From this folder run:

   ```sh
   mvn compile exec:java
   ```

Or build and launch the jar:

```sh
mvn package
java -jar target/sudoku-solver-1.0.0.jar
```

Use **Upload puzzle image** to select a PNG, JPEG, or BMP image. The grid should be straight-on, fully visible, and high contrast. OCR is done cell by cell; check the image quality if recognition fails.

## Build a native installer

Native installers need to be built on the target operating system, with a JDK that includes `jpackage`. After `mvn package`, run the matching command below from the project directory:

**Windows (PowerShell):**

```powershell
jpackage --type msi --name "Sudoku Solver" --input target --main-jar sudoku-solver-1.0.0.jar --main-class dev.sudoku.SudokuSolverApp --dest dist
```

**macOS:**

```sh
jpackage --type dmg --name "Sudoku Solver" --input target --main-jar sudoku-solver-1.0.0.jar --main-class dev.sudoku.SudokuSolverApp --dest dist
```

**Linux:**

```sh
jpackage --type deb --name sudoku-solver --input target --main-jar sudoku-solver-1.0.0.jar --main-class dev.sudoku.SudokuSolverApp --dest dist
```

Tesseract is installed separately and must be present on the machine running the app, including when using a native package.

## Design

The code keeps UI, puzzle data, OCR, and solving separate. `PuzzleReader` and `SudokuSolver` are replaceable strategies (Strategy pattern); `TesseractPuzzleReader` adapts the external OCR process to the app (Adapter); `Board` is an immutable value object. The solver uses recursive backtracking with a most-constrained-cell heuristic. These boundaries support single responsibility and dependency inversion without adding framework overhead.
