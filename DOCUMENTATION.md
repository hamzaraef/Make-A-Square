# Make-A-Square documentation

## Structure

| Package | Files | Role |
|---|---|---|
| `model` | `Piece`, `Board` | Piece shapes, rotations and the 4×4 board |
| `solver` | `BacktrackingSolver` | The search algorithm |
| `threading` | `ThreadManager`, `SolverThread`, `SearchControl` | Runs and controls the worker threads |
| `gui` | `MainFrame`, `BoardPanel` | Window and board drawing |
| `utils` | `InputFileReader` | Reads and validates puzzle files |
| (default) | `Main` | Console version |

## Backtracking

The solver places one piece at a time, trying every rotation and position where it fits. After exploring what follows, it removes the piece and tries the next choice. When all pieces are placed and the board is full, it records a solution.

## Splitting the work

`ThreadManager` picks a piece with more than one unique rotation and places it first. Each worker is given one of those rotations, so there are 1, 2 or 4 threads, each searching a different part of the problem.

## Threading concepts

| Concept | Where it is used |
|---|---|
| Creating threads | `SolverThread` extends `Thread`; `start()` begins it |
| Waiting for threads | `ThreadManager` calls `join()` on every worker |
| Visibility | `volatile` fields let other threads see the latest values |
| Mutual exclusion | `synchronized` methods and blocks |
| Signalling | `wait()` and `notifyAll()` implement pause and resume |
| Thread-safe collection | A concurrent set removes duplicate solutions |
| Responsive GUI | `SwingWorker` runs the search off the GUI thread |
| Safe GUI updates | `SwingUtilities.invokeLater` delivers new solutions |

## Flow of a search

1. **Start Search** launches a `SwingWorker`.
2. It calls `ThreadManager.solve()`, which starts the workers.
3. After each move, a worker saves its board, reports it if full, and calls `SearchControl.checkpoint()` to delay, pause or stop.
4. A Swing `Timer` redraws the worker boards about every 16 ms.
5. When all workers finish, the results are merged and shown.

**Stop** ends the workers early and keeps the solutions already found.
