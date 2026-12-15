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
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> session.assignNextColor());
        assertEquals("Sesja jest już pełna.", ex.getMessage());
    }

    @Test
    void shouldValidateGameRulesAndBroadcastBoardOnValidMoves() {
        session.registerClient(new StubClientHandler(session, PlayerColor.WHITE, whiteMessages));
        session.registerClient(new StubClientHandler(session, PlayerColor.BLACK, blackMessages));
        assertTrue(whiteMessages.stream().anyMatch(m -> m.startsWith("BOARD\n")));

        whiteMessages.clear();
        blackMessages.clear();

        MoveResult illegalMove = session.handleClientMessage(PlayerColor.WHITE, "B3-C4");
        assertFalse(illegalMove.valid());
        assertTrue(whiteMessages.contains("ERROR Dozwolone są wyłącznie ciemne pola."));
        assertEquals(PlayerColor.WHITE, session.getCurrentTurn());

        MoveResult validWhite = session.handleClientMessage(PlayerColor.WHITE, "A3-B4");
        assertTrue(validWhite.valid());
        assertEquals(PlayerColor.BLACK, session.getCurrentTurn());
        assertTrue(blackMessages.contains("MOVE WHITE A3-B4"));
        assertTrue(blackMessages.stream().anyMatch(m -> m.startsWith("BOARD\n")));
        assertTrue(blackMessages.contains("YOUR_TURN"));

        MoveResult validBlack = session.handleClientMessage(PlayerColor.BLACK, "D6-C5");
        assertTrue(validBlack.valid());
        assertEquals(PlayerColor.WHITE, session.getCurrentTurn());

        MoveResult captureMove = session.handleClientMessage(PlayerColor.WHITE, "B4-D6");
        assertTrue(captureMove.valid());
        assertTrue(captureMove.pieceCaptured());
        assertEquals(PlayerColor.BLACK, session.getCurrentTurn());
    }

    @Test
    void shouldNotifyOpponentOnDisconnectAndBlockFurtherMoves() {
        session.registerClient(new StubClientHandler(session, PlayerColor.WHITE, whiteMessages));
        session.registerClient(new StubClientHandler(session, PlayerColor.BLACK, blackMessages));
        blackMessages.clear();

        session.handleDisconnect(PlayerColor.WHITE);
        session.handleDisconnect(PlayerColor.WHITE);

        assertEquals(List.of("INFO Przeciwnik (WHITE) opuścił grę. Koniec sesji."), blackMessages);
        assertFalse(session.handleClientMessage(PlayerColor.BLACK, "B6-A5").valid());
    }

    @Test
    void shouldRejectMovesBeforeStartOutOfTurnAndWithInvalidFormat() {
        session.registerClient(new StubClientHandler(session, PlayerColor.WHITE, whiteMessages));
        assertFalse(session.handleClientMessage(PlayerColor.WHITE, "A3-B4").valid());
        assertTrue(whiteMessages.contains("ERROR Gra nie jest aktywna."));

        session.registerClient(new StubClientHandler(session, PlayerColor.BLACK, blackMessages));
        whiteMessages.clear();
        blackMessages.clear();

        MoveResult wrongTurn = session.handleClientMessage(PlayerColor.BLACK, "B6-A5");
        assertFalse(wrongTurn.valid());
        assertTrue(blackMessages.contains("ERROR Teraz tura przeciwnika (WHITE)."));
        assertEquals(PlayerColor.WHITE, session.getCurrentTurn());

        MoveResult badFormat = session.handleClientMessage(PlayerColor.WHITE, "Z9-X0");
        assertFalse(badFormat.valid());
        assertTrue(whiteMessages.stream().anyMatch(m -> m.contains("oczekiwany format ruchu")));
        assertEquals(PlayerColor.WHITE, session.getCurrentTurn());
    }
}