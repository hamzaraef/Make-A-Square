package threading;

import java.util.ArrayList;
import java.util.List;
import model.Board;
import model.Piece;
import solver.BacktrackingSolver;

public class SolverThread extends Thread {

    private final List<Piece> pieces;
    private final int rotationIndex;
    private volatile int[][] boardSnapshot = new int[Board.SIZE][Board.SIZE];
    private volatile List<int[][]> solutions = List.of();
    private volatile Throwable failure;

    public SolverThread(List<Piece> pieces, int rotationIndex) {
        this.pieces = List.copyOf(pieces);
        this.rotationIndex = rotationIndex;
    }

    @Override
    public void run() {
        try {
            BacktrackingSolver solver = new BacktrackingSolver(pieces, rotationIndex,
                    snapshot -> boardSnapshot = snapshot);
            solutions = solver.solve();
        } catch (Throwable exception) {
            failure = exception;
            throw exception;
        }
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
