package checkers.rules;

import java.util.List;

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

class GameRulesTest {
    private Board board;
    private GameRules gameRules;

    @BeforeEach
    @SuppressWarnings("unused")
    void setUp() {
        board = new Board();
        board.setupInitialPieces();
        gameRules = new GameRules();
    }

    @Test
    void shouldRejectNullAndOutOfBoundsInputs() {
        Move validMove = Move.parse("A3-B4");
        assertFalse(gameRules.validateAndApplyMove(null, validMove, PlayerColor.WHITE).valid());
        assertFalse(gameRules.validateAndApplyMove(board, null, PlayerColor.WHITE).valid());
        assertFalse(gameRules.validateAndApplyMove(board, validMove, null).valid());

        Move outOfBounds = new Move(new Position(2, 0), new Position(8, 1));
        assertFalse(gameRules.validateAndApplyMove(board, outOfBounds, PlayerColor.WHITE).valid());
    }

    @Test
    void shouldEnforceRule1DarkSquaresOnly() {
        Move lightSquareMove = Move.parse("B3-C4");
        MoveResult result = gameRules.validateAndApplyMove(board, lightSquareMove, PlayerColor.WHITE);

        assertFalse(result.valid());
        assertEquals("Dozwolone są wyłącznie ciemne pola.", result.message());
    }

    @Test
    void shouldEnforceRule2PieceOwnershipAndNonEmptySource() {
        Move emptySource = Move.parse("B4-C5");
        assertFalse(gameRules.validateAndApplyMove(board, emptySource, PlayerColor.WHITE).valid());

        Move opponentPiece = Move.parse("B6-A5");
        MoveResult result = gameRules.validateAndApplyMove(board, opponentPiece, PlayerColor.WHITE);
        assertFalse(result.valid());
        assertEquals("Wybrany pion należy do przeciwnika.", result.message());
    }

    @Test
    void shouldApplyStandardMoveAndCaptureWithoutMandatoryCaptureInIteration1() {
        assertTrue(gameRules.validateAndApplyMove(board, Move.parse("C3-D4"), PlayerColor.WHITE).valid());
        assertTrue(gameRules.validateAndApplyMove(board, Move.parse("B6-C5"), PlayerColor.BLACK).valid());

        MoveResult normalMoveInsteadOfCapture = gameRules.validateAndApplyMove(board, Move.parse("A3-B4"), PlayerColor.WHITE);
        assertTrue(normalMoveInsteadOfCapture.valid());
        assertFalse(normalMoveInsteadOfCapture.pieceCaptured());

        MoveResult captureResult = gameRules.validateAndApplyMove(board, Move.parse("C5-A3"), PlayerColor.BLACK);
        assertTrue(captureResult.valid());
        assertTrue(captureResult.pieceCaptured());
        assertTrue(board.getField(Position.fromNotation("B4")).isEmpty());
    }

    @Test
    void shouldSupportCustomStrategyList() {
        GameRules stepOnlyRules = new GameRules(List.of(new StandardStepStrategy()));
        board.getField(Position.fromNotation("D4")).setPiece(new Piece(PlayerColor.BLACK));

        assertFalse(stepOnlyRules.validateAndApplyMove(board, Move.parse("C3-E5"), PlayerColor.WHITE).valid());
    }
}
