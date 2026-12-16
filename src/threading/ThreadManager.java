package threading;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import model.Board;
import model.Piece;

public class ThreadManager {

    private volatile SolverThread[] workers = new SolverThread[0];
    private final SearchControl control;
    private final Consumer<int[][]> onSolution;

    /** onSolution runs on a solver thread, once for each new unique solution. */
    public ThreadManager(SearchControl control, Consumer<int[][]> onSolution) {
        this.control = control;
        this.onSolution = onSolution;
    }

    public synchronized List<int[][]> solve(List<Piece> pieces) throws InterruptedException {
        workers = new SolverThread[0];
        if (Thread.interrupted()) {
            throw new InterruptedException();
        }
        if (pieces == null) {
            throw new IllegalArgumentException("Invalid piece list.");
        }

        List<Piece> orderedPieces = new ArrayList<>(pieces);
        long totalArea = 0;
        for (int i = 0; i < orderedPieces.size(); i++) {
            Piece piece = orderedPieces.get(i);
            if (piece == null) {
                throw new IllegalArgumentException("Invalid piece.");
            }
            for (int j = 0; j < i; j++) {
                if (orderedPieces.get(j).getId() == piece.getId()) {
                    throw new IllegalArgumentException("Duplicate piece ID.");
                }
            }
            totalArea += piece.getOccupiedCellCount();
        }
        if (totalArea != Board.SIZE * Board.SIZE) {
            return List.of();
        }

        int rotationCount = 1;
        for (int i = 0; i < orderedPieces.size(); i++) {
            rotationCount = orderedPieces.get(i).getUniqueRotations().length;
            if (rotationCount > 1) {
                orderedPieces.add(0, orderedPieces.remove(i));
                break;
            }
        }

        // Shared by all workers; add() is atomic, so duplicates are reported once.
        Set<String> seenBoards = ConcurrentHashMap.newKeySet();
        Consumer<int[][]> report = board -> {
            if (seenBoards.add(Arrays.deepToString(board))) {
                onSolution.accept(board);
            }
        };

        SolverThread[] newWorkers = new SolverThread[rotationCount];
        for (int i = 0; i < newWorkers.length; i++) {
            newWorkers[i] = new SolverThread(orderedPieces, i, control, report);
        }
        try {
            for (SolverThread worker : newWorkers) {
                worker.start();
            }
        } finally {
            workers = newWorkers;
            joinWorkers(newWorkers);
        }

        List<int[][]> solutions = new ArrayList<>();
        Set<String> merged = new HashSet<>();
        for (SolverThread worker : newWorkers) {
            if (worker.getFailure() != null) {
                throw new IllegalStateException("A solver worker failed.", worker.getFailure());
            }
            for (int[][] solution : worker.getSolutions()) {
                if (merged.add(Arrays.deepToString(solution))) {
                    solutions.add(solution);
                }
            }
        }
        return solutions;
    }

    public SolverThread[] getWorkers() {
        return workers.clone();
    }

    private static void joinWorkers(SolverThread[] workers) throws InterruptedException {
        boolean interrupted = false;
        for (SolverThread worker : workers) {
            while (true) {
                try {
                    worker.join();
                    break;
                } catch (InterruptedException exception) {
                    interrupted = true;
                }
            }
        }
        if (Thread.interrupted() || interrupted) {
            throw new InterruptedException();
        }
    }
}
