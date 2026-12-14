package checkers.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import checkers.model.MoveResult;
import checkers.model.PlayerColor;

class ClientHandlerTest {
    private ServerSocket testServerSocket;
    private Socket clientSideSocket;
    private Socket serverSideSocket;
    private RecordingGameSession recordingSession;

    private static class RecordingGameSession extends GameSession {
        final List<PlayerColor> registeredPlayers = new ArrayList<>();
        final List<String> receivedMessages = new ArrayList<>();
        final List<PlayerColor> disconnectedPlayers = new ArrayList<>();

        @Override
        public synchronized void registerClient(ClientHandler handler) {
            registeredPlayers.add(handler.getPlayerColor());
            handler.sendMessage("REGISTERED " + handler.getPlayerColor());
        }

        @Override
        public synchronized MoveResult handleClientMessage(PlayerColor sender, String message) {
            receivedMessages.add(sender + ":" + message);
            return MoveResult.ok(false);
        }

        @Override
        public synchronized void handleDisconnect(PlayerColor disconnected) {
            disconnectedPlayers.add(disconnected);
        }
    }

    @BeforeEach
    @SuppressWarnings("unused")
    void setUp() throws IOException {
        testServerSocket = new ServerSocket(0);
        clientSideSocket = new Socket("localhost", testServerSocket.getLocalPort());
        clientSideSocket.setSoTimeout(2000);
        serverSideSocket = testServerSocket.accept();
        recordingSession = new RecordingGameSession();
    }

    @AfterEach
    @SuppressWarnings("unused")
    void tearDown() throws IOException {
        if (clientSideSocket != null && !clientSideSocket.isClosed()) clientSideSocket.close();
        if (serverSideSocket != null && !serverSideSocket.isClosed()) serverSideSocket.close();
        if (testServerSocket != null && !testServerSocket.isClosed()) testServerSocket.close();
    }

    @Test
    void shouldReturnAssignedColorAndIgnoreSendBeforeRun() {
        ClientHandler handler = new ClientHandler(serverSideSocket, recordingSession, PlayerColor.WHITE);

        assertEquals(PlayerColor.WHITE, handler.getPlayerColor());
        assertDoesNotThrow(() -> handler.sendMessage("BEFORE_RUN"));
    }

    @Test
    void shouldForwardTrimmedMessagesAndExitOnQuit() throws Exception {
        ClientHandler handler = new ClientHandler(serverSideSocket, recordingSession, PlayerColor.WHITE);
        Thread thread = new Thread(handler);
        thread.start();

        BufferedReader clientIn = new BufferedReader(new InputStreamReader(clientSideSocket.getInputStream()));
        PrintWriter clientOut = new PrintWriter(clientSideSocket.getOutputStream(), true);

        assertEquals("REGISTERED WHITE", clientIn.readLine());
        assertEquals(List.of(PlayerColor.WHITE), recordingSession.registeredPlayers);

        clientOut.println("  B3-C4  ");
        clientOut.println("quit");

        thread.join(2000);
        assertFalse(thread.isAlive());
        assertEquals(List.of("WHITE:B3-C4"), recordingSession.receivedMessages);
        assertEquals(List.of(PlayerColor.WHITE), recordingSession.disconnectedPlayers);
        assertTrue(serverSideSocket.isClosed());
    }

    @Test
    void shouldHandleAbruptSocketClose() throws Exception {
        ClientHandler handler = new ClientHandler(serverSideSocket, recordingSession, PlayerColor.BLACK);
        Thread thread = new Thread(handler);
        thread.start();

        BufferedReader clientIn = new BufferedReader(new InputStreamReader(clientSideSocket.getInputStream()));
        assertEquals("REGISTERED BLACK", clientIn.readLine());

        clientSideSocket.close();

        thread.join(2000);
        assertFalse(thread.isAlive());
        assertEquals(List.of(PlayerColor.BLACK), recordingSession.disconnectedPlayers);
        assertTrue(serverSideSocket.isClosed());
    }
}
