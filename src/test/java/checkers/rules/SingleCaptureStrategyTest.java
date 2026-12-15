package checkers.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import checkers.model.Board;
import checkers.model.Move;
import checkers.model.MoveResult;
import checkers.model.Piece;
import checkers.model.PlayerColor;
import checkers.model.Position;

class SingleCaptureStrategyTest {
    private Board board;
    private SingleCaptureStrategy strategy;

    @BeforeEach
    @SuppressWarnings("unused")
    void setUp() {
        board = new Board();
        strategy = new SingleCaptureStrategy();
    }

    @Test
    void shouldAllowCaptureForwardAndBackwardAndRemoveCapturedPiece() {
        Position c3 = Position.fromNotation("C3");
        Position d4 = Position.fromNotation("D4");
        Position e5 = Position.fromNotation("E5");

        board.getField(c3).setPiece(new Piece(PlayerColor.WHITE));
        board.getField(d4).setPiece(new Piece(PlayerColor.BLACK));

        Move forwardCapture = new Move(c3, e5);
        assertTrue(strategy.isValid(board, forwardCapture, PlayerColor.WHITE));
        MoveResult resForward = strategy.execute(board, forwardCapture);
        assertTrue(resForward.valid());
        assertTrue(resForward.pieceCaptured());
        assertTrue(board.getField(c3).isEmpty());
        assertTrue(board.getField(d4).isEmpty());
        assertEquals(PlayerColor.WHITE, board.getField(e5).getPiece().getColor());

        board.getField(d4).setPiece(new Piece(PlayerColor.BLACK));
        Move backwardCapture = new Move(e5, c3);
        assertTrue(strategy.isValid(board, backwardCapture, PlayerColor.WHITE));
        MoveResult resBackward = strategy.execute(board, backwardCapture);
        assertTrue(resBackward.valid());
        assertTrue(resBackward.pieceCaptured());
        assertTrue(board.getField(d4).isEmpty());
        assertEquals(PlayerColor.WHITE, board.getField(c3).getPiece().getColor());
    }

    @Test
    void shouldRejectCaptureOverOwnPieceEmptyMiddleOrOccupiedTarget() {
        Position c3 = Position.fromNotation("C3");
        Position d4 = Position.fromNotation("D4");
        Position e5 = Position.fromNotation("E5");

        board.getField(c3).setPiece(new Piece(PlayerColor.WHITE));
        Move jump = new Move(c3, e5);

        assertFalse(strategy.isValid(board, jump, PlayerColor.WHITE));

        board.getField(d4).setPiece(new Piece(PlayerColor.WHITE));
        assertFalse(strategy.isValid(board, jump, PlayerColor.WHITE));

        board.getField(d4).setPiece(new Piece(PlayerColor.BLACK));
        board.getField(e5).setPiece(new Piece(PlayerColor.BLACK));
        assertFalse(strategy.isValid(board, jump, PlayerColor.WHITE));
    }
}
