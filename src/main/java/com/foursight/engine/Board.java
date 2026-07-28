package com.foursight.engine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A mutable Connect Four board.
 *
 * <p>The grid is stored as {@code grid[row][col]} where {@code row == 0} is the
 * <em>bottom</em> row (pieces fall down and stack upward). A per-column
 * {@code heights} array tracks the next free row in each column so that
 * {@link #play(int, int)} and {@link #undo(int)} run in O(1) — this matters
 * because the minimax search plays and un-plays millions of moves.
 *
 * <p>Cells hold one of three values: {@link #EMPTY}, or a player id
 * ({@code 1} or {@code 2}). The engine is player-agnostic: it never assumes
 * which id is the human and which is the AI.
 */
public final class Board {

    public static final int ROWS = 6;
    public static final int COLS = 7;
    public static final int EMPTY = 0;

    /** Column search order (center-out) — improves alpha-beta pruning. */
    public static final int[] MOVE_ORDER = {3, 2, 4, 1, 5, 0, 6};

    private final int[][] grid;
    private final int[] heights;

    public Board() {
        this.grid = new int[ROWS][COLS];
        this.heights = new int[COLS];
    }

    private Board(int[][] grid, int[] heights) {
        this.grid = grid;
        this.heights = heights;
    }

    /** Deep copy — used so the search never mutates the caller's board. */
    public Board copy() {
        int[][] gridCopy = new int[ROWS][];
        for (int r = 0; r < ROWS; r++) {
            gridCopy[r] = Arrays.copyOf(grid[r], COLS);
        }
        return new Board(gridCopy, Arrays.copyOf(heights, COLS));
    }

    /**
     * Rebuild a board from an external 6x7 grid (e.g. JSON from the browser).
     * {@code source[0]} is treated as the bottom row to match this class.
     */
    public static Board fromGrid(int[][] source) {
        if (source == null || source.length != ROWS) {
            throw new IllegalArgumentException("Grid must have " + ROWS + " rows");
        }
        Board board = new Board();
        for (int r = 0; r < ROWS; r++) {
            if (source[r].length != COLS) {
                throw new IllegalArgumentException("Grid must have " + COLS + " columns");
            }
            for (int c = 0; c < COLS; c++) {
                int v = source[r][c];
                if (v != EMPTY && v != 1 && v != 2) {
                    throw new IllegalArgumentException("Invalid cell value: " + v);
                }
                board.grid[r][c] = v;
                if (v != EMPTY) {
                    board.heights[c] = r + 1;
                }
            }
        }
        return board;
    }

    public int get(int row, int col) {
        return grid[row][col];
    }

    /** True if a piece can still be dropped into {@code col}. */
    public boolean canPlay(int col) {
        return col >= 0 && col < COLS && heights[col] < ROWS;
    }

    /**
     * Drop {@code player}'s piece into {@code col}.
     *
     * @return the row the piece landed in
     * @throws IllegalStateException if the column is full
     */
    public int play(int col, int player) {
        if (!canPlay(col)) {
            throw new IllegalStateException("Column " + col + " is not playable");
        }
        int row = heights[col];
        grid[row][col] = player;
        heights[col]++;
        return row;
    }

    /** Remove the top piece from {@code col} (inverse of {@link #play}). */
    public void undo(int col) {
        if (heights[col] <= 0) {
            throw new IllegalStateException("Column " + col + " is already empty");
        }
        heights[col]--;
        grid[heights[col]][col] = EMPTY;
    }

    /** Columns that still accept a piece, in center-out order. */
    public List<Integer> validMoves() {
        List<Integer> moves = new ArrayList<>(COLS);
        for (int col : MOVE_ORDER) {
            if (canPlay(col)) {
                moves.add(col);
            }
        }
        return moves;
    }

    public boolean isFull() {
        for (int col = 0; col < COLS; col++) {
            if (heights[col] < ROWS) {
                return false;
            }
        }
        return true;
    }

    /** Number of pieces currently in {@code col}. */
    public int height(int col) {
        return heights[col];
    }

    /** A copy of the raw grid — bottom row first. */
    public int[][] toGrid() {
        int[][] out = new int[ROWS][];
        for (int r = 0; r < ROWS; r++) {
            out[r] = Arrays.copyOf(grid[r], COLS);
        }
        return out;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (int r = ROWS - 1; r >= 0; r--) {
            for (int c = 0; c < COLS; c++) {
                char ch = switch (grid[r][c]) {
                    case 1 -> 'X';
                    case 2 -> 'O';
                    default -> '.';
                };
                sb.append(ch).append(' ');
            }
            sb.append('\n');
        }
        sb.append("0 1 2 3 4 5 6\n");
        return sb.toString();
    }
}
