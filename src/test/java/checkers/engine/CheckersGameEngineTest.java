package checkers.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import checkers.model.Move;
import checkers.model.MoveResult;
import checkers.model.PlayerColor;

class CheckersGameEngineTest {
    private CheckersGameEngine engine;

    @BeforeEach
    @SuppressWarnings("unused")
    void setUp() {
        engine = new CheckersGameEngine();
        engine.initializeBoard();
    }

    @Test
    void shouldInitializeBoardWithWhiteStartingTurnAnd64CharSerialization() {
        assertEquals(PlayerColor.WHITE, engine.getCurrentTurn());
        String serialized = engine.serializeBoard();
        assertEquals(64, serialized.length());
        assertEquals(12, serialized.chars().filter(ch -> ch == 'w').count());
        assertEquals(12, serialized.chars().filter(ch -> ch == 'b').count());
    }

    @Test
    void shouldSwitchTurnsOnlyOnValidMoves() {
        MoveResult wrongTurn = engine.applyMove(PlayerColor.BLACK, Move.parse("B6-A5"));
        assertFalse(wrongTurn.valid());
        assertEquals(PlayerColor.WHITE, engine.getCurrentTurn());

        MoveResult invalidMove = engine.applyMove(PlayerColor.WHITE, Move.parse("A3-A4"));
        assertFalse(invalidMove.valid());
        assertEquals(PlayerColor.WHITE, engine.getCurrentTurn());

        MoveResult validWhite = engine.applyMove(PlayerColor.WHITE, Move.parse("A3-B4"));
        assertTrue(validWhite.valid());
        assertEquals(PlayerColor.BLACK, engine.getCurrentTurn());

        MoveResult validBlack = engine.applyMove(PlayerColor.BLACK, Move.parse("B6-A5"));
        assertTrue(validBlack.valid());
        assertEquals(PlayerColor.WHITE, engine.getCurrentTurn());
    }
}
