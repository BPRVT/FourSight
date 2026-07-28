package com.foursight.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Minimax search with alpha-beta pruning for Connect Four.
 *
 * <p>The AI is the <em>maximizing</em> player and its opponent is the
 * <em>minimizing</em> player. {@link #search(Board, int, int)} explores the game
 * tree up to a fixed depth, scoring leaf nodes with {@link Heuristic}. Alpha-beta
 * pruning discards branches that cannot influence the final decision, which — with
 * center-out {@linkplain Board#MOVE_ORDER move ordering} — cuts the number of
 * nodes explored by roughly an order of magnitude at the deeper difficulties.
 *
 * <p>Terminal wins are scored as {@code WIN_SCORE} offset by the remaining depth
 * so the AI prefers to win <em>sooner</em> and to delay a forced loss.
 */
public final class Minimax {

    public static final int WIN_SCORE = 1_000_000;

    private long nodesEvaluated;

    /**
     * The chosen move plus some search telemetry (handy for the UI / README demo).
     *
     * @param column         best column to play, or {@code -1} if no move exists
     * @param score          minimax value of that move (AI's perspective)
     * @param nodesEvaluated number of tree nodes visited
     * @param depth          search depth used
     */
    public record Result(int column, int score, long nodesEvaluated, int depth) {
    }

    /**
     * Pick the best column for {@code aiPlayer} searching to {@code depth} plies.
     *
     * <p>Among moves that share the top score, one is chosen at random so repeat
     * games are not identical.
     */
    public Result search(Board board, int aiPlayer, int depth) {
        if (depth < 1) {
            throw new IllegalArgumentException("Depth must be >= 1");
        }
        nodesEvaluated = 0;
        int opponent = Heuristic.opponent(aiPlayer);

        List<Integer> moves = board.validMoves();
        if (moves.isEmpty()) {
            return new Result(-1, 0, 0, depth);
        }

        int bestScore = Integer.MIN_VALUE;
        List<Integer> bestColumns = new ArrayList<>();
        int alpha = Integer.MIN_VALUE;
        int beta = Integer.MAX_VALUE;

        for (int col : moves) {
            board.play(col, aiPlayer);
            int score = minimax(board, depth - 1, alpha, beta, false, aiPlayer, opponent);
            board.undo(col);

            if (score > bestScore) {
                bestScore = score;
                bestColumns.clear();
                bestColumns.add(col);
            } else if (score == bestScore) {
                bestColumns.add(col);
            }
            alpha = Math.max(alpha, bestScore);
        }

        int chosen = bestColumns.get(ThreadLocalRandom.current().nextInt(bestColumns.size()));
        return new Result(chosen, bestScore, nodesEvaluated, depth);
    }

    private int minimax(Board board, int depth, int alpha, int beta,
                        boolean maximizing, int aiPlayer, int opponent) {
        nodesEvaluated++;

        // Terminal checks. Offsetting by depth rewards faster wins / slower losses.
        if (WinDetector.hasWon(board, aiPlayer)) {
            return WIN_SCORE + depth;
        }
        if (WinDetector.hasWon(board, opponent)) {
            return -WIN_SCORE - depth;
        }
        if (board.isFull()) {
            return 0;
        }
        if (depth == 0) {
            return Heuristic.evaluate(board, aiPlayer);
        }

        if (maximizing) {
            int value = Integer.MIN_VALUE;
            for (int col : board.validMoves()) {
                board.play(col, aiPlayer);
                value = Math.max(value,
                        minimax(board, depth - 1, alpha, beta, false, aiPlayer, opponent));
                board.undo(col);
                alpha = Math.max(alpha, value);
                if (alpha >= beta) {
                    break; // beta cut-off: opponent would never let us reach here
                }
            }
            return value;
        } else {
            int value = Integer.MAX_VALUE;
            for (int col : board.validMoves()) {
                board.play(col, opponent);
                value = Math.min(value,
                        minimax(board, depth - 1, alpha, beta, true, aiPlayer, opponent));
                board.undo(col);
                beta = Math.min(beta, value);
                if (alpha >= beta) {
                    break; // alpha cut-off: we already have a better line elsewhere
                }
            }
            return value;
        }
    }
}
