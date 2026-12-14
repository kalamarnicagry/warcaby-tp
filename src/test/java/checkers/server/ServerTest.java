package checkers.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class ServerTest {
    private Server server;

    @AfterEach
    @SuppressWarnings("unused")
    void tearDown() {
        if (server != null) {
            server.stop();
        }
    }

    private void startServerAsync(Server srv) throws InterruptedException {
        Thread serverThread = new Thread(() -> {
            try {
                srv.start();
            } catch (IOException ignored) {
            }
        });
        serverThread.setDaemon(true);
        serverThread.start();
        Thread.sleep(100);
    }

    private Socket connectClient(int port) throws IOException {
        Socket socket = new Socket("localhost", port);
        socket.setSoTimeout(2000);
        return socket;
    }

    @Test
    void shouldHandleSingleSessionFlowAndRejectThirdPlayer() throws Exception {
        server = new Server(0, true);
        startServerAsync(server);
        int port = server.getLocalPort();

        try (Socket s1 = connectClient(port);
             BufferedReader in1 = new BufferedReader(new InputStreamReader(s1.getInputStream()));
             PrintWriter out1 = new PrintWriter(s1.getOutputStream(), true);
             Socket s2 = connectClient(port);
             BufferedReader in2 = new BufferedReader(new InputStreamReader(s2.getInputStream()))) {

            assertEquals("WELCOME WHITE", in1.readLine());
            assertEquals("INFO Oczekiwanie na drugiego gracza...", in1.readLine());

            assertEquals("WELCOME BLACK", in2.readLine());
            assertEquals("START Rozpoczynamy grę! Zaczyna WHITE.", in2.readLine());
            assertEquals("WAIT", in2.readLine());

            assertEquals("START Rozpoczynamy grę! Zaczyna WHITE.", in1.readLine());
            assertEquals("YOUR_TURN", in1.readLine());

            // 3. klient odrzucony w trybie pojedynczej sesji
            try (Socket s3 = connectClient(port);
                 BufferedReader in3 = new BufferedReader(new InputStreamReader(s3.getInputStream()))) {
                String error = in3.readLine();
                assertNotNull(error);
                assertTrue(error.startsWith("ERROR"));
                assertNull(in3.readLine());
            }

            // Błędny ruch zwraca błąd tylko do nadawcy
            out1.println("Z9-X0");
            assertTrue(in1.readLine().startsWith("ERROR"));

            // Poprawny ruch trafia do obu graczy
            out1.println("b3-c4");
            assertEquals("MOVE WHITE B3-C4", in1.readLine());
            assertEquals("WAIT", in1.readLine());
            assertEquals("MOVE WHITE B3-C4", in2.readLine());
            assertEquals("YOUR_TURN", in2.readLine());
        }
    }

    @Test
    void shouldIsolateMultipleSessionsWhenSingleSessionModeIsDisabled() throws Exception {
        server = new Server(0, false);
        startServerAsync(server);
        int port = server.getLocalPort();

        try (Socket g1p1 = connectClient(port);
             BufferedReader inG1P1 = new BufferedReader(new InputStreamReader(g1p1.getInputStream()));
             PrintWriter outG1P1 = new PrintWriter(g1p1.getOutputStream(), true);
             Socket g1p2 = connectClient(port);
             BufferedReader inG1P2 = new BufferedReader(new InputStreamReader(g1p2.getInputStream()));
             Socket g2p1 = connectClient(port);
             BufferedReader inG2P1 = new BufferedReader(new InputStreamReader(g2p1.getInputStream()));
             Socket g2p2 = connectClient(port);
             BufferedReader inG2P2 = new BufferedReader(new InputStreamReader(g2p2.getInputStream()))) {

            assertEquals("WELCOME WHITE", inG1P1.readLine());
            assertEquals("INFO Oczekiwanie na drugiego gracza...", inG1P1.readLine());
            assertEquals("WELCOME BLACK", inG1P2.readLine());
            assertEquals("START Rozpoczynamy grę! Zaczyna WHITE.", inG1P2.readLine());
            assertEquals("WAIT", inG1P2.readLine());
            assertEquals("START Rozpoczynamy grę! Zaczyna WHITE.", inG1P1.readLine());
            assertEquals("YOUR_TURN", inG1P1.readLine());

            assertEquals("WELCOME WHITE", inG2P1.readLine());
            assertEquals("INFO Oczekiwanie na drugiego gracza...", inG2P1.readLine());
            assertEquals("WELCOME BLACK", inG2P2.readLine());
            assertEquals("START Rozpoczynamy grę! Zaczyna WHITE.", inG2P2.readLine());
            assertEquals("WAIT", inG2P2.readLine());
            assertEquals("START Rozpoczynamy grę! Zaczyna WHITE.", inG2P1.readLine());
            assertEquals("YOUR_TURN", inG2P1.readLine());

            assertEquals(2, server.getSessions().size());

            outG1P1.println("C3-D4");
            assertEquals("MOVE WHITE C3-D4", inG1P2.readLine());
            assertEquals("YOUR_TURN", inG1P2.readLine());
            assertFalse(inG2P1.ready());
            assertFalse(inG2P2.ready());
        }
    }
}
