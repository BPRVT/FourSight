package com.foursight.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WinDetectorTest {

    private static final int P = 1; // player under test
    private static final int O = 2; // opponent

    @Test
    void detectsHorizontalWin() {
        Board board = new Board();
        for (int col = 0; col < 4; col++) {
            board.play(col, P);
        }
        assertTrue(WinDetector.hasWon(board, P));
        assertFalse(WinDetector.hasWon(board, O));
    }

    @Test
    void detectsVerticalWin() {
        Board board = new Board();
        for (int i = 0; i < 4; i++) {
            board.play(2, P);
        }
        assertTrue(WinDetector.hasWon(board, P));
    }

    @Test
    void detectsAscendingDiagonalWin() {
        // Build a "/" diagonal at columns 0..3 by stacking supports underneath.
        Board board = new Board();
        board.play(0, P);                 // (0,0)
        board.play(1, O);
        board.play(1, P);                 // (1,1)
        board.play(2, O);
        board.play(2, O);
        board.play(2, P);                 // (2,2)
        board.play(3, O);
        board.play(3, O);
        board.play(3, O);
        board.play(3, P);                 // (3,3)
        assertTrue(WinDetector.hasWon(board, P));
    }

    @Test
    void detectsDescendingDiagonalWin() {
        // "\" diagonal: (3,0),(2,1),(1,2),(0,3)
        Board board = new Board();
        board.play(0, O);
        board.play(0, O);
        board.play(0, O);
        board.play(0, P);                 // (3,0)
        board.play(1, O);
        board.play(1, O);
        board.play(1, P);                 // (2,1)
        board.play(2, O);
        board.play(2, P);                 // (1,2)
        board.play(3, P);                 // (0,3)
        assertTrue(WinDetector.hasWon(board, P));
    }

    @Test
    void noWinOnEmptyBoard() {
        Board board = new Board();
        assertFalse(WinDetector.hasWon(board, P));
        assertNull(WinDetector.findWin(board, P));
    }

    @Test
    void threeInARowIsNotAWin() {
        Board board = new Board();
        board.play(0, P);
        board.play(1, P);
        board.play(2, P);
        assertFalse(WinDetector.hasWon(board, P));
    }

    @Test
    void gapBreaksTheLine() {
        Board board = new Board();
        board.play(0, P);
        board.play(1, P);
        // column 2 left empty
        board.play(3, P);
        board.play(4, P);
        assertFalse(WinDetector.hasWon(board, P));
    }

    @Test
    void findWinReturnsTheFourCells() {
        Board board = new Board();
        for (int col = 0; col < 4; col++) {
            board.play(col, P);
        }
        int[][] line = WinDetector.findWin(board, P);
        assertNotNull(line);
        assertEquals(4, line.length);
        for (int i = 0; i < 4; i++) {
            assertEquals(0, line[i][0], "row");
            assertEquals(i, line[i][1], "col");
        }
    }
}
