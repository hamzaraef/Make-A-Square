package threading;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.function.Consumer;
import model.Board;
import model.Piece;
import solver.BacktrackingSolver;

public class SolverThread extends Thread {

    private final List<Piece> pieces;
    private final int rotationIndex;
    private volatile int[][] boardSnapshot = new int[Board.SIZE][Board.SIZE];
    private volatile List<int[][]> solutions = List.of();
    private volatile Throwable failure;
    private volatile int steps; // Written only by this thread.
    private final SearchControl control;
    private final Consumer<int[][]> onSolution;

    public SolverThread(List<Piece> pieces, int rotationIndex,
            SearchControl control, Consumer<int[][]> onSolution) {
        this.control = control;
        this.onSolution = onSolution;
        this.pieces = List.copyOf(pieces);
        this.rotationIndex = rotationIndex;
    }

    @Override
    public void run() {
        try {
            BacktrackingSolver solver = new BacktrackingSolver(pieces, rotationIndex,
                    this::onStep);
            solutions = solver.solve();
        } catch (CancellationException exception) {
            // The user pressed Stop: end quietly.
        } catch (Throwable exception) {
            failure = exception;
            throw exception;
        }
    }

    private void onStep(int[][] snapshot) {
        boardSnapshot = snapshot;
        steps++;
        // The pieces cover exactly 16 cells, so a full board is a solution.
        if (Arrays.stream(snapshot).flatMapToInt(Arrays::stream).allMatch(id -> id != 0)) {
            onSolution.accept(copyBoard(snapshot));
        }
        control.checkpoint();
    }

    public int getSteps() {
        return steps;
    }

    public int[][] getBoardSnapshot() {
        return copyBoard(boardSnapshot);
    }

    public List<int[][]> getSolutions() {
        List<int[][]> copies = new ArrayList<>();
        for (int[][] solution : solutions) {
            copies.add(copyBoard(solution));
        }
        return copies;
    }

    public Throwable getFailure() {
        return failure;
    }

    private static int[][] copyBoard(int[][] board) {
        int[][] copy = new int[Board.SIZE][];
        for (int row = 0; row < Board.SIZE; row++) {
            copy[row] = board[row].clone();
        }
        return copy;
    }
}
