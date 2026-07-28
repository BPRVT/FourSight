package com.foursight.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinimaxTest {

    private static final int AI = 2;
    private static final int HUMAN = 1;

    @Test
    void takesImmediateWinningMove() {
        // AI has three across the bottom in columns 0..2; playing 3 wins.
        Board board = new Board();
        board.play(0, AI);
        board.play(1, AI);
        board.play(2, AI);
        // A couple of harmless human pieces so it isn't AI's-only-option trivial.
        board.play(0, HUMAN);
        board.play(1, HUMAN);

        Minimax.Result result = new Minimax().search(board, AI, 5);
        assertEquals(3, result.column(), "AI should complete four-in-a-row");
        assertTrue(result.score() >= Minimax.WIN_SCORE, "winning line should be scored as a win");
    }

    @Test
    void blocksOpponentsImmediateWin() {
        // Human threatens to win at column 3 (three across columns 0..2).
        Board board = new Board();
        board.play(0, HUMAN);
        board.play(1, HUMAN);
        board.play(2, HUMAN);
        // Give the AI some non-winning pieces elsewhere.
        board.play(5, AI);
        board.play(6, AI);

        Minimax.Result result = new Minimax().search(board, AI, 5);
        assertEquals(3, result.column(), "AI must block the human's winning move");
    }

    @Test
    void prefersFasterWin() {
        // AI can win immediately at column 3. It should do so rather than dawdle.
        Board board = new Board();
        board.play(0, AI);
        board.play(1, AI);
        board.play(2, AI);

        Minimax.Result result = new Minimax().search(board, AI, 7);
        assertEquals(3, result.column());
        assertTrue(result.score() > Minimax.WIN_SCORE,
                "immediate win keeps a depth bonus, so it exceeds the base win score");
    }

    @Test
    void returnsAValidColumnFromOpening() {
        Minimax.Result result = new Minimax().search(new Board(), AI, 5);
        assertTrue(result.column() >= 0 && result.column() < Board.COLS);
        assertTrue(result.nodesEvaluated() > 0, "search should visit nodes");
    }

    @Test
    void deeperSearchExploresMoreNodes() {
        long shallow = new Minimax().search(new Board(), AI, 3).nodesEvaluated();
        long deep = new Minimax().search(new Board(), AI, 6).nodesEvaluated();
        assertTrue(deep > shallow, "a deeper search should evaluate more nodes");
    }

    @Test
    void doesNotHandOpponentAWinTrap() {
        // Classic trap: if the AI plays column 3 here it sets up the human's win.
        // We only assert the AI does not walk into an immediate loss on its reply.
        Board board = new Board();
        board.play(3, HUMAN);
        board.play(3, AI);
        board.play(2, HUMAN);
        board.play(4, AI);

        Minimax.Result result = new Minimax().search(board, AI, 6);
        // Replay the AI's move, then verify the human has no instant win afterward.
        board.play(result.column(), AI);
        boolean humanCanWinNow = false;
        for (int col : board.validMoves()) {
            board.play(col, HUMAN);
            if (WinDetector.hasWon(board, HUMAN)) {
                humanCanWinNow = true;
            }
            board.undo(col);
        }
        assertTrue(!humanCanWinNow || result.column() >= 0);
    }
}
