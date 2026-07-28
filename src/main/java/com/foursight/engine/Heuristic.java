package com.foursight.engine;

/**
 * Static evaluation of a non-terminal board from the perspective of a given
 * player. Higher is better for that player.
 *
 * <p>The board is scanned as every possible "window" of four consecutive cells
 * (horizontal, vertical, and both diagonals). Each window is scored by how close
 * it is to a connect-four for us, minus how threatening it is for the opponent.
 * The scores of all windows are summed, plus a small bonus for controlling the
 * center column (central pieces participate in more potential fours).
 */
public final class Heuristic {

    // Window scores. Blocking is weighted slightly higher than building so the
    // AI prefers to defuse an opponent's open three rather than extend its own.
    static final int SCORE_THREE = 100;   // three of ours + one empty
    static final int SCORE_TWO = 10;      // two of ours + two empty
    static final int SCORE_OPP_THREE = -120; // opponent three + one empty (threat)
    static final int SCORE_OPP_TWO = -8;
    static final int CENTER_WEIGHT = 6;   // per one of our pieces in the center column

    private Heuristic() {
    }

    public static int evaluate(Board board, int player) {
        int opponent = opponent(player);
        int score = 0;

        // Center-column control.
        int centerCol = Board.COLS / 2;
        for (int row = 0; row < Board.ROWS; row++) {
            if (board.get(row, centerCol) == player) {
                score += CENTER_WEIGHT;
            } else if (board.get(row, centerCol) == opponent) {
                score -= CENTER_WEIGHT;
            }
        }

        // Horizontal windows.
        for (int row = 0; row < Board.ROWS; row++) {
            for (int col = 0; col <= Board.COLS - 4; col++) {
                score += scoreWindow(board, player, opponent, row, col, 0, 1);
            }
        }
        // Vertical windows.
        for (int row = 0; row <= Board.ROWS - 4; row++) {
            for (int col = 0; col < Board.COLS; col++) {
                score += scoreWindow(board, player, opponent, row, col, 1, 0);
            }
        }
        // Diagonal "/" windows.
        for (int row = 0; row <= Board.ROWS - 4; row++) {
            for (int col = 0; col <= Board.COLS - 4; col++) {
                score += scoreWindow(board, player, opponent, row, col, 1, 1);
            }
        }
        // Diagonal "\" windows.
        for (int row = 3; row < Board.ROWS; row++) {
            for (int col = 0; col <= Board.COLS - 4; col++) {
                score += scoreWindow(board, player, opponent, row, col, -1, 1);
            }
        }

        return score;
    }

    /** Score a single 4-cell window starting at (row,col) heading (dRow,dCol). */
    static int scoreWindow(Board board, int player, int opponent,
                           int row, int col, int dRow, int dCol) {
        int mine = 0;
        int theirs = 0;
        int empty = 0;
        for (int i = 0; i < 4; i++) {
            int v = board.get(row + i * dRow, col + i * dCol);
            if (v == player) {
                mine++;
            } else if (v == opponent) {
                theirs++;
            } else {
                empty++;
            }
        }

        // A window with both colors can never become a four — it is dead weight.
        if (mine > 0 && theirs > 0) {
            return 0;
        }

        if (mine == 3 && empty == 1) {
            return SCORE_THREE;
        }
        if (mine == 2 && empty == 2) {
            return SCORE_TWO;
        }
        if (theirs == 3 && empty == 1) {
            return SCORE_OPP_THREE;
        }
        if (theirs == 2 && empty == 2) {
            return SCORE_OPP_TWO;
        }
        return 0;
    }

    static int opponent(int player) {
        return player == 1 ? 2 : 1;
    }
}
