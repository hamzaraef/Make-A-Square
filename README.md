# Make-A-Square

A Java program that fits 4 or 5 puzzle pieces into a 4×4 square. It finds the solutions by backtracking, and the GUI searches with several threads while showing their progress live.

Pieces may be rotated but not flipped, and must cover exactly 16 cells.

## How to run

You need JDK 17 or newer. Run these commands from the project folder.

**Compile (Windows PowerShell)**

```powershell
javac -d build/classes (Get-ChildItem -Recurse src -Filter *.java).FullName
```

**Compile (macOS or Linux)**

```bash
javac -d build/classes $(find src -name "*.java")
```

**Run the GUI**

```bash
java -cp build/classes gui.MainFrame
```

**Run the console version** (single-threaded; without a file name it lists the samples)

```bash
java -cp build/classes Main samples/sample01.txt
```

In NetBeans, **Run Project** starts the console version. For the GUI, right-click `MainFrame.java` and choose **Run File**.

## Using the GUI

1. Choose **Standard Pieces** and pick four pieces, or choose **Custom File** and browse to a puzzle file.
2. Press **Start Search**.
3. Use **Pause**, **Stop** and **Step delay** to control the search.
4. Use **Previous** and **Next** to browse the solutions.

## Input file format

The first line is the number of pieces (4 or 5). Each piece follows as a `rows columns` line and then its shape, where `1` is filled and `0` is empty.

```
4
1 4
1111
1 4
1111
2 2
11
11
2 2
11
11
```

More detail is in [docs/DOCUMENTATION.md](docs/DOCUMENTATION.md).
