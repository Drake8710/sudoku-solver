# Sudoku Solver

A small Java desktop app for turning a clear Sudoku image into a solved 9×9 grid. It runs on Windows, macOS, and Linux with Java 17 or later. Swing provides the interface, Tesseract reads the image, and a backtracking solver completes the puzzle.

## Install prerequisites

Install a Java Development Kit (JDK) 17 or later, Apache Maven, and Tesseract OCR. Tesseract must be available as the `tesseract` command so the app can recognize puzzle digits. Open a new terminal after changing PATH settings.

### Windows

In PowerShell or Windows Terminal, install the JDK with [WinGet](https://learn.microsoft.com/windows/package-manager/winget/install):

```powershell
winget install --exact --id EclipseAdoptium.Temurin.17.JDK
```

Install Tesseract using the Windows installer linked from the [Tesseract documentation](https://github.com/tesseract-ocr/tessdoc/blob/main/Installation.md#windows). Keep the English language data selected, and make sure the install folder (normally `C:\Program Files\Tesseract-OCR`) is on PATH.

For Maven, either install it with Chocolatey if you already use Chocolatey:

```powershell
choco install maven
```

Or download the **Binary zip archive** from the [Apache Maven download page](https://maven.apache.org/download.cgi), extract it (for example, to `C:\tools\apache-maven`), then add its `bin` folder to PATH (for example, `C:\tools\apache-maven\bin`).

### macOS

If Homebrew is not installed, follow the instructions at [brew.sh](https://brew.sh/). Then install the JDK, Maven, and Tesseract:

```sh
brew install --cask temurin@17
brew install maven tesseract
```

### Linux

On Debian or Ubuntu:

```sh
sudo apt update
sudo apt install openjdk-17-jdk maven tesseract-ocr
```

On Fedora:

```sh
sudo dnf install java-17-openjdk-devel maven tesseract tesseract-langpack-eng
```

For other Linux distributions, install OpenJDK 17+, Maven, and Tesseract from your distribution's package manager. See the [Tesseract installation guide](https://github.com/tesseract-ocr/tessdoc/blob/main/Installation.md) for additional distribution notes.

### Verify the installations

Open a new terminal and run:

```sh
java -version
mvn -version
tesseract --version
```

Each command should print a version. If Tesseract is installed but its executable is not on PATH, set `TESSERACT_CMD` to the full path to the executable. For example, in PowerShell:

```powershell
$env:TESSERACT_CMD = "C:\Program Files\Tesseract-OCR\tesseract.exe"
```

## Build and run

From the project folder, run:

   ```sh
   mvn compile exec:java
   ```

Or build and launch the JAR:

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
