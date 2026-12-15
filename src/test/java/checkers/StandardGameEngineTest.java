package checkers;

import checkers.engine.StandardGameEngine;
import checkers.model.Board;
import checkers.model.Move;
import checkers.model.MoveResult;
import checkers.model.Piece;
import checkers.model.PlayerColor;
import checkers.model.Position;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StandardGameEngineTest {

    @Test
    void shouldInitializeBoardWith12PiecesPerPlayerAndWhiteTurn() {
        StandardGameEngine engine = new StandardGameEngine();
        String serialized = engine.serializeBoard();

        long whiteCount = serialized.chars().filter(ch -> ch == 'w').count();
        long blackCount = serialized.chars().filter(ch -> ch == 'b').count();
        long emptyCount = serialized.chars().filter(ch -> ch == '.').count();

        assertEquals(12, whiteCount);
        assertEquals(12, blackCount);
        assertEquals(40, emptyCount);
        assertEquals(PlayerColor.WHITE, engine.getCurrentTurn());
    }

    @Test
    void shouldAllowValidForwardMovesAndAlternateTurns() {
        StandardGameEngine engine = new StandardGameEngine();

        MoveResult whiteMove = engine.applyMove(PlayerColor.WHITE, Move.parse("A3-B4"));
        assertTrue(whiteMove.valid());
        assertFalse(whiteMove.pieceCaptured());
        assertEquals(PlayerColor.BLACK, engine.getCurrentTurn());

        MoveResult blackMove = engine.applyMove(PlayerColor.BLACK, Move.parse("B6-A5"));
        assertTrue(blackMove.valid());
        assertFalse(blackMove.pieceCaptured());
        assertEquals(PlayerColor.WHITE, engine.getCurrentTurn());
    }

    @Test
    void shouldRejectMoveOutOfTurnAndKeepCurrentTurn() {
        StandardGameEngine engine = new StandardGameEngine();

        MoveResult result = engine.applyMove(PlayerColor.BLACK, Move.parse("B6-A5"));

        assertFalse(result.valid());
        assertEquals(PlayerColor.WHITE, engine.getCurrentTurn());
    }

    @Test
    void shouldRejectBackwardMoveWithoutCapture() {
        Board board = new Board();
        board.getField(Position.fromNotation("B4")).setPiece(new Piece(PlayerColor.WHITE));
        StandardGameEngine engine = new StandardGameEngine(board);

        MoveResult result = engine.applyMove(PlayerColor.WHITE, Move.parse("B4-A3"));

        assertFalse(result.valid());
        assertFalse(board.getField(Position.fromNotation("B4")).isEmpty());
        assertTrue(board.getField(Position.fromNotation("A3")).isEmpty());
    }

    @Test
    void shouldAllowSingleCaptureForwardAndRemoveOpponentPiece() {
        Board board = new Board();
        board.getField(Position.fromNotation("C3")).setPiece(new Piece(PlayerColor.WHITE));
        board.getField(Position.fromNotation("D4")).setPiece(new Piece(PlayerColor.BLACK));
        StandardGameEngine engine = new StandardGameEngine(board);

        MoveResult result = engine.applyMove(PlayerColor.WHITE, Move.parse("C3-E5"));

        assertTrue(result.valid());
        assertTrue(result.pieceCaptured());
        assertTrue(board.getField(Position.fromNotation("C3")).isEmpty());
        assertTrue(board.getField(Position.fromNotation("D4")).isEmpty());
        assertEquals(PlayerColor.WHITE, board.getField(Position.fromNotation("E5")).getPiece().getColor());
        assertEquals(PlayerColor.BLACK, engine.getCurrentTurn());
    }

    @Test
    void shouldAllowSingleCaptureBackward() {
        Board board = new Board();
        board.getField(Position.fromNotation("E5")).setPiece(new Piece(PlayerColor.WHITE));
        board.getField(Position.fromNotation("D4")).setPiece(new Piece(PlayerColor.BLACK));
        StandardGameEngine engine = new StandardGameEngine(board);

        MoveResult result = engine.applyMove(PlayerColor.WHITE, Move.parse("E5-C3"));

        assertTrue(result.valid());
        assertTrue(result.pieceCaptured());
        assertTrue(board.getField(Position.fromNotation("D4")).isEmpty());
        assertEquals(PlayerColor.WHITE, board.getField(Position.fromNotation("C3")).getPiece().getColor());
    }

    @Test
    void shouldRejectJumpOverOwnPieceOrIntoOccupiedSquare() {
        Board board = new Board();
        board.getField(Position.fromNotation("C3")).setPiece(new Piece(PlayerColor.WHITE));
        board.getField(Position.fromNotation("D4")).setPiece(new Piece(PlayerColor.WHITE));
        board.getField(Position.fromNotation("B4")).setPiece(new Piece(PlayerColor.BLACK));
        board.getField(Position.fromNotation("A5")).setPiece(new Piece(PlayerColor.BLACK));
        StandardGameEngine engine = new StandardGameEngine(board);

        assertFalse(engine.applyMove(PlayerColor.WHITE, Move.parse("C3-E5")).valid());
        assertFalse(engine.applyMove(PlayerColor.WHITE, Move.parse("C3-A5")).valid());
    }

    @Test
    void shouldThrowExceptionForInvalidMoveNotation() {
        assertThrows(IllegalArgumentException.class, () -> Move.parse("A9-B8"));
        assertThrows(IllegalArgumentException.class, () -> Move.parse("I1-H2"));
        assertThrows(IllegalArgumentException.class, () -> Move.parse("A3B4"));
    }
}