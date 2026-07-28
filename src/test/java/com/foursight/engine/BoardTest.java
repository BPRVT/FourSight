package com.foursight.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardTest {

    @Test
    void piecesStackFromTheBottom() {
        Board board = new Board();
        assertEquals(0, board.play(3, 1), "first piece lands on row 0");
        assertEquals(1, board.play(3, 2), "second piece lands on row 1");
        assertEquals(1, board.get(0, 3));
        assertEquals(2, board.get(1, 3));
    }

    @Test
    void undoRestoresPreviousState() {
        Board board = new Board();
        board.play(4, 1);
        board.undo(4);
        assertEquals(Board.EMPTY, board.get(0, 4));
        assertEquals(0, board.height(4));
        assertTrue(board.canPlay(4));
    }

    @Test
    void columnFillsToCapacity() {
        Board board = new Board();
        for (int i = 0; i < Board.ROWS; i++) {
            assertTrue(board.canPlay(0));
            board.play(0, 1);
        }
        assertFalse(board.canPlay(0));
        assertThrows(IllegalStateException.class, () -> board.play(0, 1));
    }

    @Test
    void validMovesUsesCenterOutOrder() {
        Board board = new Board();
        assertEquals(Board.MOVE_ORDER.length, board.validMoves().size());
        assertEquals(3, board.validMoves().get(0), "center column comes first");
    }

    @Test
    void isFullDetectsCompleteBoard() {
        Board board = new Board();
        assertFalse(board.isFull());
        for (int col = 0; col < Board.COLS; col++) {
            for (int row = 0; row < Board.ROWS; row++) {
                board.play(col, (row + col) % 2 + 1);
            }
        }
        assertTrue(board.isFull());
    }

    @Test
    void copyIsIndependentOfOriginal() {
        Board board = new Board();
        board.play(2, 1);
        Board copy = board.copy();
        copy.play(2, 2);
        assertEquals(1, board.height(2), "original is untouched by copy's move");
        assertEquals(2, copy.height(2));
    }

    @Test
    void fromGridRoundTrips() {
        Board board = new Board();
        board.play(0, 1);
        board.play(0, 2);
        board.play(3, 1);
        int[][] grid = board.toGrid();

        Board rebuilt = Board.fromGrid(grid);
        assertEquals(2, rebuilt.height(0));
        assertEquals(1, rebuilt.height(3));
        assertEquals(1, rebuilt.get(0, 0));
        assertEquals(2, rebuilt.get(1, 0));
    }

    @Test
    void fromGridRejectsBadDimensions() {
        assertThrows(IllegalArgumentException.class, () -> Board.fromGrid(new int[5][7]));
        assertThrows(IllegalArgumentException.class, () -> Board.fromGrid(new int[6][8]));
    }
}
