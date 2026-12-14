package checkers.server;

import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import checkers.engine.GameEngine;
import checkers.model.Move;
import checkers.model.MoveResult;
import checkers.model.PlayerColor;

class GameSessionTest {
    private GameSession session;
    private List<String> whiteMessages;
    private List<String> blackMessages;

    private static class StubClientHandler extends ClientHandler {
        private final List<String> inbox;

        StubClientHandler(GameSession session, PlayerColor color, List<String> inbox) {
            super(new Socket(), session, color);
            this.inbox = inbox;
        }

        @Override
        public void sendMessage(String message) {
            inbox.add(message);
        }
    }

    private static class FakeGameEngine implements GameEngine {
        boolean initialized = false;
        PlayerColor turn = PlayerColor.WHITE;
        boolean rejectNextMove = false;

        @Override
        public void initializeBoard() {
            initialized = true;
        }

        @Override
        public MoveResult applyMove(PlayerColor player, Move move) {
            if (rejectNextMove) {
                return MoveResult.error("Niedozwolony ruch wg silnika.");
            }
            turn = turn.opposite();
            return MoveResult.ok(false);
        }

        @Override
        public PlayerColor getCurrentTurn() {
            return turn;
        }

        @Override
        public String serializeBoard() {
            return "SERIALIZED_BOARD";
        }
    }

    @BeforeEach
    @SuppressWarnings("unused")
    void setUp() {
        session = new GameSession();
        whiteMessages = new ArrayList<>();
        blackMessages = new ArrayList<>();
    }

   @Test
    void shouldAssignColorsSequentiallyAndThrowWhenFull() {
        assertEquals(PlayerColor.WHITE, session.assignNextColor());
        session.registerClient(new StubClientHandler(session, PlayerColor.WHITE, whiteMessages));

        assertEquals(PlayerColor.BLACK, session.assignNextColor());
        session.registerClient(new StubClientHandler(session, PlayerColor.BLACK, blackMessages));

        assertTrue(session.isFull());
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> session.assignNextColor()
        );
        assertEquals("Sesja jest już pełna.", exception.getMessage());
    }

    @Test
    void shouldValidateMoveFormatUsingMoveParseAndEnforceTurnOrder() {
        session.registerClient(new StubClientHandler(session, PlayerColor.WHITE, whiteMessages));
        assertFalse(session.handleClientMessage(PlayerColor.WHITE, "B3-C4").valid());

        session.registerClient(new StubClientHandler(session, PlayerColor.BLACK, blackMessages));
        whiteMessages.clear();
        blackMessages.clear();

        // Tura przeciwnika
        MoveResult wrongTurn = session.handleClientMessage(PlayerColor.BLACK, "A6-B5");
        assertFalse(wrongTurn.valid());
        assertEquals(PlayerColor.WHITE, session.getCurrentTurn());

        // Błędny format (walidowany przez Move.parse)
        MoveResult badFormat = session.handleClientMessage(PlayerColor.WHITE, "Z9-X0");
        assertFalse(badFormat.valid());
        assertTrue(whiteMessages.stream().anyMatch(m -> m.contains("oczekiwany format ruchu")));
        assertEquals(PlayerColor.WHITE, session.getCurrentTurn());

        // Poprawny ruch (normalizacja do wielkich liter przez Position.toNotation)
        MoveResult okMove = session.handleClientMessage(PlayerColor.WHITE, "b3-c4");
        assertTrue(okMove.valid());
        assertEquals(PlayerColor.BLACK, session.getCurrentTurn());
        assertTrue(blackMessages.contains("MOVE WHITE B3-C4"));
        assertTrue(blackMessages.contains("YOUR_TURN"));
    }

    @Test
    void shouldDelegateToGameEngineWhenProvided() {
        FakeGameEngine fakeEngine = new FakeGameEngine();
        GameSession engineSession = new GameSession(fakeEngine);

        engineSession.registerClient(new StubClientHandler(engineSession, PlayerColor.WHITE, whiteMessages));
        engineSession.registerClient(new StubClientHandler(engineSession, PlayerColor.BLACK, blackMessages));

        assertTrue(fakeEngine.initialized);
        assertTrue(whiteMessages.contains("BOARD\nSERIALIZED_BOARD"));

        fakeEngine.rejectNextMove = true;
        MoveResult rejected = engineSession.handleClientMessage(PlayerColor.WHITE, "B3-C4");
        assertFalse(rejected.valid());
        assertTrue(whiteMessages.contains("ERROR Niedozwolony ruch wg silnika."));
        assertEquals(PlayerColor.WHITE, engineSession.getCurrentTurn());

        fakeEngine.rejectNextMove = false;
        MoveResult accepted = engineSession.handleClientMessage(PlayerColor.WHITE, "B3-C4");
        assertTrue(accepted.valid());
        assertEquals(PlayerColor.BLACK, engineSession.getCurrentTurn());
    }

    @Test
    void shouldNotifyOpponentOnDisconnectAndBlockFurtherMoves() {
        session.registerClient(new StubClientHandler(session, PlayerColor.WHITE, whiteMessages));
        session.registerClient(new StubClientHandler(session, PlayerColor.BLACK, blackMessages));
        blackMessages.clear();

        session.handleDisconnect(PlayerColor.WHITE);
        session.handleDisconnect(PlayerColor.WHITE); // brak duplikatu

        assertEquals(List.of("INFO Przeciwnik (WHITE) opuścił grę. Koniec sesji."), blackMessages);
        assertFalse(session.handleClientMessage(PlayerColor.BLACK, "A6-B5").valid());
    }
}
