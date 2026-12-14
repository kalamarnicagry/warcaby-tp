package checkers.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

import checkers.model.PlayerColor;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private final GameSession session;
    private final PlayerColor playerColor;
    private PrintWriter out;
    private boolean registered;

    public ClientHandler(Socket socket, GameSession session, PlayerColor playerColor) {
        this.socket = socket;
        this.session = session;
        this.playerColor = playerColor;
        this.registered = false;
    }

    public PlayerColor getPlayerColor() {
        return playerColor;
    }

    public void sendMessage(String message) {
        if (out != null) {
            out.println(message);
        }
    }

    public synchronized void initAndRegister() throws IOException {
        if (out == null) {
            out = new PrintWriter(socket.getOutputStream(), true);
        }
        if (!registered) {
            registered = true;
            session.registerClient(this);
        }
    }

    @Override
    public void run() {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
            initAndRegister();

            String line;
            while ((line = in.readLine()) != null) {
                String trimmed = line.trim();
                if ("QUIT".equalsIgnoreCase(trimmed)) {
                    break;
                }
                session.handleClientMessage(playerColor, trimmed);
            }
        } catch (IOException e) {
            System.err.println("Utracono połączenie z graczem " + playerColor + ": " + e.getMessage());
        } finally {
            session.handleDisconnect(playerColor);
            close();
        }
    }

    public void close() {
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {
        }
    }
}