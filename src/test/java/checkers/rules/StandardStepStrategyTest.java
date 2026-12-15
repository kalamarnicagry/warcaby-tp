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

class StandardStepStrategyTest {
    private Board board;
    private StandardStepStrategy strategy;

    @BeforeEach
    @SuppressWarnings("unused")
    void setUp() {
        board = new Board();
        strategy = new StandardStepStrategy();
    }

    @Test
    void shouldAllowForwardDiagonalStepOntoEmptyFieldForWhiteAndBlack() {
        Position whiteFrom = Position.fromNotation("C3");
        Position whiteTo = Position.fromNotation("D4");
        board.getField(whiteFrom).setPiece(new Piece(PlayerColor.WHITE));

        Move whiteMove = new Move(whiteFrom, whiteTo);
        assertTrue(strategy.isValid(board, whiteMove, PlayerColor.WHITE));
        MoveResult whiteRes = strategy.execute(board, whiteMove);
        assertTrue(whiteRes.valid());
        assertFalse(whiteRes.pieceCaptured());
        assertTrue(board.getField(whiteFrom).isEmpty());
        assertEquals(PlayerColor.WHITE, board.getField(whiteTo).getPiece().getColor());

        Position blackFrom = Position.fromNotation("B6");
        Position blackTo = Position.fromNotation("A5");
        board.getField(blackFrom).setPiece(new Piece(PlayerColor.BLACK));

        Move blackMove = new Move(blackFrom, blackTo);
        assertTrue(strategy.isValid(board, blackMove, PlayerColor.BLACK));
        assertTrue(strategy.execute(board, blackMove).valid());
        assertTrue(board.getField(blackFrom).isEmpty());
        assertEquals(PlayerColor.BLACK, board.getField(blackTo).getPiece().getColor());
    }

    @Test
    void shouldRejectBackwardStepOccupiedTargetAndJumpDistance() {
        Position pos = Position.fromNotation("D4");
        board.getField(pos).setPiece(new Piece(PlayerColor.WHITE));

        assertFalse(strategy.isValid(board, new Move(pos, Position.fromNotation("C3")), PlayerColor.WHITE));
        assertFalse(strategy.isValid(board, new Move(pos, Position.fromNotation("F6")), PlayerColor.WHITE));

        Position target = Position.fromNotation("E5");
        board.getField(target).setPiece(new Piece(PlayerColor.BLACK));
        assertFalse(strategy.isValid(board, new Move(pos, target), PlayerColor.WHITE));
    }
}
