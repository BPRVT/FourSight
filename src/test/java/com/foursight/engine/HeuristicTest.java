package com.foursight.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeuristicTest {

    private static final int ME = 1;
    private static final int OPP = 2;

    @Test
    void emptyBoardIsBalanced() {
        assertEquals(0, Heuristic.evaluate(new Board(), ME));
    }

    @Test
    void centerColumnIsRewarded() {
        Board board = new Board();
        board.play(Board.COLS / 2, ME);
        assertEquals(Heuristic.CENTER_WEIGHT, Heuristic.evaluate(board, ME));
        // Symmetric: from the opponent's perspective the same piece is a penalty.
        assertEquals(-Heuristic.CENTER_WEIGHT, Heuristic.evaluate(board, OPP));
    }

    @Test
    void openThreeScoresHigherThanOpenTwo() {
        // Three of ours in row 0, columns 0..2, with an open fourth cell.
        Board three = new Board();
        three.play(0, ME);
        three.play(1, ME);
        three.play(2, ME);

        Board two = new Board();
        two.play(0, ME);
        two.play(1, ME);

        assertTrue(Heuristic.evaluate(three, ME) > Heuristic.evaluate(two, ME));
    }

    @Test
    void windowScoringMatchesConstants() {
        Board board = new Board();
        board.play(0, ME); // (0,0)
        board.play(1, ME); // (0,1)
        board.play(2, ME); // (0,2)
        // Horizontal window [0..3] on row 0: three ours + one empty.
        assertEquals(Heuristic.SCORE_THREE,
                Heuristic.scoreWindow(board, ME, OPP, 0, 0, 0, 1));
    }

    @Test
    void mixedWindowIsDead() {
        Board board = new Board();
        board.play(0, ME);
        board.play(1, OPP);
        // Window containing both colors can never complete — scores zero.
        assertEquals(0, Heuristic.scoreWindow(board, ME, OPP, 0, 0, 0, 1));
    }

    @Test
    void opponentThreatIsNegativeForUs() {
        Board board = new Board();
        board.play(0, OPP);
        board.play(1, OPP);
        board.play(2, OPP);
        assertTrue(Heuristic.evaluate(board, ME) < 0);
    }
}
