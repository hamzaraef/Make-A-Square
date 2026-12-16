package gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import model.Board;
import model.Piece;
import model.Piece.PieceType;
import threading.SearchControl;
import threading.SolverThread;
import threading.ThreadManager;
import utils.InputFileReader;

@SuppressWarnings("serial")
public final class MainFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private final JRadioButton standardInput = new JRadioButton("Standard Pieces", true);
    private final JRadioButton customInput = new JRadioButton("Custom File");
    private final List<JComboBox<PieceType>> pieceChoices = new ArrayList<>();
    private final JTextField filePath = new JTextField(30);
    private final JButton browse = new JButton("Browse");
    private final JButton start = new JButton("Start Search");
    private final JButton reset = new JButton("Reset");
    private final JTextArea status = new JTextArea(2, 0);
    private final JLabel workerCount = new JLabel("Workers: 0");
    private final JPanel workerGrid = new JPanel();
    private final List<BoardPanel> workerBoards = new ArrayList<>();
    private final List<JLabel> workerLabels = new ArrayList<>();
    private final JLabel total = new JLabel();
    private final JLabel position = new JLabel();
    private final JButton previous = new JButton("Previous");
    private final JButton next = new JButton("Next");
    private final BoardPanel finalBoard = new BoardPanel();
    private final Timer progressTimer = new Timer(16, event -> updateWorkers());

    private final JButton pause = new JButton("Pause");
    private final JButton stop = new JButton("Stop");
    private final JSlider delay = new JSlider(0, 500, 100);
    private final JLabel delayLabel = new JLabel();

    private SearchControl control;
    private File selectedFile;
    private ThreadManager manager;
    private List<int[][]> solutions = List.of();
    private int solutionIndex;

    public MainFrame() {
        super("Make-A-Square");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        setContentPane(content);

        JPanel controls = createControls();
        status.setEditable(false);
        status.setOpaque(false);
        status.setLineWrap(true);
        status.setWrapStyleWord(true);
        status.setFont(workerCount.getFont());
        JPanel summary = new JPanel(new BorderLayout(10, 0));
        summary.setBorder(BorderFactory.createEmptyBorder(4, 6, 0, 6));
        summary.add(status, BorderLayout.CENTER);
        summary.add(workerCount, BorderLayout.EAST);
        controls.add(summary);
        content.add(controls, BorderLayout.NORTH);

        JPanel results = new JPanel();
        results.setLayout(new BoxLayout(results, BoxLayout.Y_AXIS));
        results.add(titledPanel("Worker progress", workerGrid));
        results.add(createSolutionPanel());
        JScrollPane scroll = new JScrollPane(results);
        scroll.setPreferredSize(new Dimension(560, 500));
        content.add(scroll, BorderLayout.CENTER);

        standardInput.addActionListener(event -> updateControls());
        customInput.addActionListener(event -> updateControls());
        browse.addActionListener(event -> chooseFile());
        start.addActionListener(event -> startSearch());
        reset.addActionListener(event -> resetForm());
        pause.addActionListener(event -> togglePause());
        stop.addActionListener(event -> {
            control.stop();
            pause.setEnabled(false);
            stop.setEnabled(false);
        });
        delay.addChangeListener(event -> updateDelay());
        previous.addActionListener(event -> showSolution(solutionIndex - 1));
        next.addActionListener(event -> showSolution(solutionIndex + 1));
        updateDelay();
        resetForm();
        pack();
        setMinimumSize(new Dimension(485, 455));
        setLocationRelativeTo(null);
    }

    private JPanel createControls() {
        JPanel controls = new JPanel();
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("MAKE-A-SQUARE", SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        JPanel heading = new JPanel(new GridLayout(2, 1));
        heading.add(title);
        heading.add(new JLabel("Multithreaded Puzzle Solver", SwingConstants.CENTER));
        controls.add(heading);

        ButtonGroup inputModes = new ButtonGroup();
        inputModes.add(standardInput);
        inputModes.add(customInput);
        controls.add(row(new JLabel("Input:"), standardInput, customInput));

        JPanel pieces = new JPanel();
        for (int index = 0; index < 4; index++) {
            JComboBox<PieceType> choice = new JComboBox<>(PieceType.values());
            JLabel label = new JLabel("Piece " + (index + 1));
            label.setLabelFor(choice);
            pieceChoices.add(choice);
            pieces.add(label);
            pieces.add(choice);
        }
        controls.add(pieces);

        JLabel fileLabel = new JLabel("Custom file:");
        fileLabel.setLabelFor(filePath);
        filePath.setEditable(false);
        controls.add(row(fileLabel, filePath, browse));
        controls.add(row(start, pause, stop, reset));
        controls.add(row(new JLabel("Step delay:"), delay, delayLabel));
        return controls;
    }

    private JPanel createSolutionPanel() {
        JPanel panel = titledPanel("Final solution", finalBoard);
        panel.add(row(total, previous, position, next), BorderLayout.NORTH);
        return panel;
    }

    private static JPanel row(Component... components) {
        JPanel panel = new JPanel();
        for (Component component : components) {
            panel.add(component);
        }
        return panel;
    }

    private static JPanel titledPanel(String title, Component center) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(title));
        panel.add(center, BorderLayout.CENTER);
        return panel;
    }

    private void chooseFile() {
        JFileChooser chooser = new JFileChooser(new File(System.getProperty("user.dir")));
        chooser.setSelectedFile(selectedFile);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            selectedFile = chooser.getSelectedFile();
            filePath.setText(selectedFile.toPath().toString());
            filePath.setCaretPosition(0);
        }
    }

    private void startSearch() {
        if (manager != null) {
            return;
        }
        clearResults();
        boolean fromFile = customInput.isSelected();
        File inputFile = selectedFile;
        if (fromFile && inputFile == null) {
            status.setText("Invalid input: Choose a custom puzzle file.");
            return;
        }
        List<Piece> standardPieces = new ArrayList<>();
        if (!fromFile) {
            for (int index = 0; index < pieceChoices.size(); index++) {
                PieceType type = (PieceType) pieceChoices.get(index).getSelectedItem();
                standardPieces.add(new Piece(index + 1, type));
            }
        }

        SearchControl searchControl = new SearchControl();
        control = searchControl;
        updateDelay();
        List<int[][]> live = new ArrayList<>(); // Touched only on the GUI thread.
        solutions = live;
        // Worker threads hand each solution to the GUI thread with invokeLater.
        ThreadManager searchManager = new ThreadManager(searchControl,
                board -> SwingUtilities.invokeLater(() -> {
                    if (control == searchControl && manager != null) {
                        live.add(board);
                        showSolution(solutionIndex);
                    }
                }));
        manager = searchManager;
        status.setText("Status: Searching...");
        updateControls();
        SwingWorker<List<int[][]>, Void> search = new SwingWorker<>() {
            @Override
            protected List<int[][]> doInBackground() throws IOException, InterruptedException {
                List<Piece> pieces = fromFile
                        ? InputFileReader.readPieces(inputFile.toPath()) : standardPieces;
                long area = pieces.stream().mapToLong(Piece::getOccupiedCellCount).sum();
                if (area != Board.SIZE * Board.SIZE) {
                    throw new IllegalArgumentException("The pieces must occupy 16 cells (found "
                            + area + ").");
                }
                return searchManager.solve(pieces);
            }

            @Override
            protected void done() {
                progressTimer.stop();
                updateWorkers();
                try {
                    List<int[][]> result = get();
                    if (searchControl.isStopped()) {
                        solutions = live;
                        status.setText("Status: Stopped (partial results)");
                    } else {
                        // Keep showing the board the user was looking at.
                        int[][] viewed = live.isEmpty() ? null : live.get(solutionIndex);
                        solutions = result;
                        solutionIndex = 0;
                        for (int i = 0; i < result.size(); i++) {
                            if (java.util.Arrays.deepEquals(result.get(i), viewed)) {
                                solutionIndex = i;
                            }
                        }
                        status.setText(result.isEmpty() ? "No solution possible" : "Status: Finished");
                    }
                    showSolution(solutionIndex);
                } catch (InterruptedException | ExecutionException exception) {
                    if (exception instanceof InterruptedException) {
                        Thread.currentThread().interrupt();
                    }
                    Throwable cause = exception instanceof ExecutionException
                            ? exception.getCause() : exception;
                    status.setText(searchError(cause));
                } finally {
                    manager = null;
                    updateControls();
                }
            }
        };
        search.execute();
        progressTimer.start();
    }

    private void togglePause() {
        boolean paused = !control.isPaused();
        control.setPaused(paused);
        pause.setText(paused ? "Resume" : "Pause");
        status.setText(paused ? "Status: Paused" : "Status: Searching...");
    }

    private void updateDelay() {
        delayLabel.setText(delay.getValue() + " ms");
        if (control != null) {
            control.setDelayMillis(delay.getValue());
        }
    }

    private static String searchError(Throwable cause) {
        if (cause instanceof InterruptedException) {
            return "Search interrupted.";
        }
        if (cause instanceof IOException) {
            return "Could not read puzzle file: " + cause.getMessage();
        }
        String prefix = cause instanceof IllegalArgumentException
                ? "Invalid input: " : "Search failed: ";
        return prefix + cause.getMessage();
    }

    private void updateWorkers() {
        SolverThread[] workers = manager.getWorkers();
        if (workerBoards.isEmpty() && workers.length > 0) {
            workerGrid.setLayout(new GridLayout(0, Math.min(workers.length, 2), 8, 4));
            for (int index = 0; index < workers.length; index++) {
                BoardPanel board = new BoardPanel();
                JLabel label = new JLabel("", SwingConstants.CENTER);
                JPanel panel = new JPanel(new BorderLayout());
                panel.add(label, BorderLayout.NORTH);
                panel.add(board, BorderLayout.CENTER);
                workerBoards.add(board);
                workerLabels.add(label);
                workerGrid.add(panel);
            }
            workerCount.setText("Workers: " + workers.length);
            workerGrid.revalidate();
        }
        for (int index = 0; index < workers.length; index++) {
            SolverThread worker = workers[index];
            Thread.State state = worker.getState();
            String workerStatus = "Searching";
            if (worker.getFailure() != null || state == Thread.State.NEW) {
                workerStatus = "Failed";
            } else if (state == Thread.State.TERMINATED) {
                workerStatus = control.isStopped() ? "Stopped" : "Finished";
            } else if (control.isPaused()) {
                workerStatus = "Paused";
            }
            int number = index + 1; // The manager creates workers in rotation order.
            workerLabels.get(index).setText("Thread " + number + " - Rotation " + number
                    + " - " + workerStatus + " - " + worker.getSteps() + " steps");
            workerBoards.get(index).setSnapshot(worker.getBoardSnapshot());
        }
    }

    private void showSolution(int index) {
        int count = solutions.size();
        solutionIndex = Math.max(0, Math.min(index, count - 1));
        int displayedNumber = count == 0 ? 0 : solutionIndex + 1;
        position.setText(displayedNumber + " / " + count);
        finalBoard.setSnapshot(count == 0 ? null : solutions.get(solutionIndex));
        total.setText("Total solutions: " + count);
        previous.setEnabled(solutionIndex > 0);
        next.setEnabled(displayedNumber < count);
    }

    private void clearResults() {
        workerGrid.removeAll();
        workerBoards.clear();
        workerLabels.clear();
        workerCount.setText("Workers: 0");
        workerGrid.revalidate();
        workerGrid.repaint();
        solutions = List.of();
        showSolution(0);
    }

    private void resetForm() {
        standardInput.setSelected(true);
        PieceType[] defaults = {PieceType.L, PieceType.L, PieceType.J, PieceType.J};
        for (int index = 0; index < pieceChoices.size(); index++) {
            pieceChoices.get(index).setSelectedItem(defaults[index]);
        }
        selectedFile = null;
        filePath.setText("");
        clearResults();
        status.setText("Status: Ready");
        updateControls();
    }

    private void updateControls() {
        boolean idle = manager == null;
        standardInput.setEnabled(idle);
        customInput.setEnabled(idle);
        boolean standardEnabled = idle && standardInput.isSelected();
        pieceChoices.forEach(choice -> choice.setEnabled(standardEnabled));
        boolean customEnabled = idle && customInput.isSelected();
        filePath.setEnabled(customEnabled);
        browse.setEnabled(customEnabled);
        start.setEnabled(idle);
        reset.setEnabled(idle);
        pause.setEnabled(!idle);
        pause.setText("Pause");
        stop.setEnabled(!idle);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
