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

### Add Java, Maven, and Tesseract to PATH

Most package managers add their commands to PATH automatically. If a command is not found, add the executable folders below. Set `JAVA_HOME` to the JDK folder itself (the folder that contains `bin`), and add its `bin` folder to PATH. For Maven, add its `bin` folder. For Tesseract, add the folder containing the `tesseract` executable. Keep the folders for the versions you want to use, and add new version folders when you upgrade.

**Windows:** Open Start, search for **Edit environment variables for your account**, then choose **Environment Variables**. Under **User variables**, create or update:

- `JAVA_HOME` — your JDK folder, for example `C:\Program Files\Eclipse Adoptium\jdk-17...`
- `MAVEN_HOME` — your extracted Maven folder, for example `C:\tools\apache-maven`

Edit the user `Path` variable and add each as a separate entry:

```text
%JAVA_HOME%\bin
%MAVEN_HOME%\bin
C:\Program Files\Tesseract-OCR
```

Use the actual versioned JDK/Maven folders on your computer. Do not replace the existing `Path` value; add entries to it. Close and reopen PowerShell or Windows Terminal after saving.

**macOS:** Homebrew puts `java`, `mvn`, and `tesseract` in its `bin` folder. If `brew` is already available, add these lines to `~/.zprofile` (the default login shell is zsh):

```sh
eval "$(brew shellenv)"
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
export PATH="$JAVA_HOME/bin:$(brew --prefix)/bin:$PATH"
```

Then open a new Terminal window or load the settings with `source ~/.zprofile`. Homebrew's `shellenv` line adds its install prefix to PATH; the `JAVA_HOME` line selects the Temurin 17 JDK.

**Linux:** Packages installed with `apt` or `dnf` normally put `java`, `javac`, `mvn`, and `tesseract` in `/usr/bin`, which is already on PATH. For a manually unpacked JDK or Maven, add the actual versioned directories to your shell startup file (`~/.profile`, `~/.bashrc`, or `~/.zshrc`). For example:

```sh
export JAVA_HOME="/path/to/jdk-17"
export MAVEN_HOME="/path/to/apache-maven"
export PATH="$JAVA_HOME/bin:$MAVEN_HOME/bin:/path/to/tesseract:$PATH"
```

Replace the example paths with the directories on your system. If Tesseract came from your distribution's package manager, omit `/path/to/tesseract` because its executable is already in `/usr/bin`.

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

Use **Upload puzzle image** to select a PNG, JPEG, or BMP image. The app previews the selected image but waits for you to click **Solve** before it starts OCR and solving. Click **Clear** to return the preview, selected image, and solution grid to their initial state. The grid should be straight-on, fully visible, and high contrast. The reader first analyzes the full image, then retries cell by cell if it recognizes too few clues.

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

## Source code documentation

Java classes and methods include Javadoc, with inline comments explaining the important statements. See [the Java code guide](docs/CODE_GUIDE.md) for an execution-order walkthrough of each class and method.
