package com.foursight.engine;

/**
 * Win detection for Connect Four: four of the same piece in a row in any of the
 * four directions (horizontal, vertical, and both diagonals).
 */
public final class WinDetector {

    /** Direction vectors: right, up, up-right, up-left. */
    private static final int[][] DIRECTIONS = {
            {0, 1},   // horizontal
            {1, 0},   // vertical
            {1, 1},   // diagonal /
            {1, -1}   // diagonal \
    };

    private WinDetector() {
    }

    /** True if {@code player} has four connected pieces anywhere on the board. */
    public static boolean hasWon(Board board, int player) {
        return findWin(board, player) != null;
    }

    /**
     * Locate a winning line for {@code player}.
     *
     * @return the four winning cells as {@code [row, col]} pairs, or {@code null}
     *         if {@code player} has not won. Handy for the UI to highlight the win.
     */
    public static int[][] findWin(Board board, int player) {
        for (int row = 0; row < Board.ROWS; row++) {
            for (int col = 0; col < Board.COLS; col++) {
                if (board.get(row, col) != player) {
                    continue;
                }
                for (int[] dir : DIRECTIONS) {
                    int[][] line = lineFrom(board, row, col, dir[0], dir[1], player);
                    if (line != null) {
                        return line;
                    }
                }
            }
        }
        return null;
    }

    private static int[][] lineFrom(Board board, int row, int col, int dRow, int dCol, int player) {
        int endRow = row + 3 * dRow;
        int endCol = col + 3 * dCol;
        if (endRow < 0 || endRow >= Board.ROWS || endCol < 0 || endCol >= Board.COLS) {
            return null;
        }
        int[][] cells = new int[4][2];
        for (int i = 0; i < 4; i++) {
            int r = row + i * dRow;
            int c = col + i * dCol;
            if (board.get(r, c) != player) {
                return null;
            }
            cells[i][0] = r;
            cells[i][1] = c;
        }
        return cells;
    }
}
