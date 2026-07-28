package com.foursight.web;

/**
 * Request body for {@code POST /api/ai-move}.
 *
 * @param board      6x7 grid, {@code board[0]} = bottom row; cells are 0/1/2
 * @param aiPlayer   which piece id the AI plays (1 or 2)
 * @param difficulty one of EASY, MEDIUM, HARD, INSANE (case-insensitive)
 * @param depth      optional explicit search depth; overrides {@code difficulty} when > 0
 */
public record MoveRequest(int[][] board, int aiPlayer, String difficulty, int depth) {
}
