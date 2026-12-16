package gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import javax.swing.JPanel;
import model.Board;

public final class BoardPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final Color[] PIECE_COLORS = {
        new Color(145, 190, 237), new Color(251, 205, 113),
        new Color(151, 210, 164), new Color(205, 170, 227),
        new Color(241, 158, 155)
    };
    private static final Color EMPTY = new Color(245, 245, 245);
    private static final Color GRID = new Color(75, 75, 75);
    private final int[][] cells = new int[Board.SIZE][Board.SIZE];

    public BoardPanel() {
        setPreferredSize(new Dimension(120, 120));
    }

    public void setSnapshot(int[][] snapshot) {
        for (int row = 0; row < Board.SIZE; row++) {
            cells[row] = snapshot == null ? new int[Board.SIZE] : snapshot[row].clone();
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        int cellSize = (Math.min(getWidth(), getHeight()) - 1) / Board.SIZE;
        if (cellSize <= 0) {
            return;
        }
        int boardSize = cellSize * Board.SIZE;
        int left = (getWidth() - boardSize) / 2;
        int top = (getHeight() - boardSize) / 2;
        FontMetrics metrics = graphics.getFontMetrics();
        for (int row = 0; row < Board.SIZE; row++) {
            for (int column = 0; column < Board.SIZE; column++) {
                int id = cells[row][column];
                int x = left + column * cellSize;
                int y = top + row * cellSize;
                graphics.setColor(id == 0 ? EMPTY : PIECE_COLORS[(id - 1) % PIECE_COLORS.length]);
                graphics.fillRect(x, y, cellSize, cellSize);
                graphics.setColor(GRID);
                graphics.drawRect(x, y, cellSize, cellSize);
                if (id != 0 && cellSize >= metrics.getHeight()) {
                    String text = Integer.toString(id);
                    graphics.setColor(Color.BLACK);
                    graphics.drawString(text, x + (cellSize - metrics.stringWidth(text)) / 2,
                            y + (cellSize - metrics.getHeight()) / 2 + metrics.getAscent());
                }
            }
        }
    }
}
