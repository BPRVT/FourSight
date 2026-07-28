package com.foursight.web;

/**
 * Response body for {@code POST /api/ai-move}.
 *
 * @param column         column the AI chose to play (0-6), or -1 if the board is full
 * @param score          minimax value of the chosen move, from the AI's perspective
 * @param depth          search depth actually used
 * @param nodesEvaluated number of game-tree nodes the search visited
 * @param elapsedMs      wall-clock time spent searching, in milliseconds
 */
public record MoveResponse(int column, int score, int depth, long nodesEvaluated, long elapsedMs) {
}
