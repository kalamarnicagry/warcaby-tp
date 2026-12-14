package checkers.server;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

import checkers.engine.GameEngine;
import checkers.model.PlayerColor;

public class Server {
    private final int port;
    private final boolean singleSessionMode;
    private final Supplier<GameEngine> engineFactory;
    private final List<GameSession> sessions;
    private final ExecutorService clientPool;
    private ServerSocket serverSocket;
    private volatile boolean running;

    public Server(int port) {
        this(port, true, () -> null);
    }

    public Server(int port, boolean singleSessionMode) {
        this(port, singleSessionMode, () -> null);
    }

    public Server(int port, boolean singleSessionMode, Supplier<GameEngine> engineFactory) {
        this.port = port;
        this.singleSessionMode = singleSessionMode;
        this.engineFactory = engineFactory != null ? engineFactory : () -> null;
        this.sessions = new ArrayList<>();
        this.clientPool = Executors.newCachedThreadPool();
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        running = true;
        System.out.println("Serwer uruchomiony na porcie " + getLocalPort());

        while (running) {
            try {
                Socket clientSocket = serverSocket.accept();
                assignClient(clientSocket);
            } catch (IOException e) {
                if (running) {
                    System.err.println("Błąd połączenia klienta: " + e.getMessage());
                }
            }
        }
    }

    private synchronized void assignClient(Socket clientSocket) throws IOException {
        GameSession session = findOrCreateSession();
        if (session == null) {
            try (clientSocket; PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true)) {
                out.println("ERROR Serwer obsługuje obecnie maksymalnie jedną sesję gry.");
            }
            return;
        }

        PlayerColor color = session.assignNextColor();
        ClientHandler handler = new ClientHandler(clientSocket, session, color);
        handler.initAndRegister();
        clientPool.execute(handler);
    }

    private GameSession findOrCreateSession() {
        for (GameSession session : sessions) {
            if (!session.isFull()) {
                return session;
            }
        }

        if (singleSessionMode && !sessions.isEmpty()) {
            return null;
        }

        GameSession newSession = new GameSession(engineFactory.get());
        sessions.add(newSession);
        return newSession;
    }

    public void stop() {
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
        }
        clientPool.shutdownNow();
    }

    public int getLocalPort() {
        return serverSocket != null ? serverSocket.getLocalPort() : port;
    }

    public synchronized List<GameSession> getSessions() {
        return List.copyOf(sessions);
    }

    public static void main(String[] args) {
        try {
            new Server(8888, true).start();
        } catch (IOException e) {
            System.err.println("Nie udało się uruchomić serwera: " + e.getMessage());
        }
    }
}