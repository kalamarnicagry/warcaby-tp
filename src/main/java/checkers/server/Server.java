package checkers.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import checkers.engine.CheckersGameEngine;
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
        this(port, true, CheckersGameEngine::new);
    }

    public Server(int port, boolean singleSessionMode) {
        this(port, singleSessionMode, CheckersGameEngine::new);
    }

    public Server(int port, boolean singleSessionMode, Supplier<GameEngine> engineFactory) {
        this.port = port;
        this.singleSessionMode = singleSessionMode;
        this.engineFactory = engineFactory != null ? engineFactory : CheckersGameEngine::new;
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
        int port = 8888;
        try {
            startPublicTunnel(port);
            new Server(port, true).start();
        } catch (IOException e) {
            System.err.println("Nie udało się uruchomić serwera: " + e.getMessage());
        }
    }

    private static void startPublicTunnel(int localPort) throws IOException {
        ProcessBuilder pb = new ProcessBuilder(
                "ssh", "-T",
                "-o", "StrictHostKeyChecking=no",
                "-o", "UserKnownHostsFile=/dev/null",
                "-o", "ServerAliveInterval=30",
                "-p", "443",
                "-R0:localhost:" + localPort,
                "tcp@a.pinggy.io"
        );
        pb.redirectErrorStream(true);
        pb.environment().put("SSH_ASKPASS", "/bin/echo");
        pb.environment().put("SSH_ASKPASS_REQUIRE", "force");
        pb.environment().put("DISPLAY", ":0");

        Process process = pb.start();

        Thread outputReader = new Thread(() -> {
            Pattern urlPattern = Pattern.compile("tcp://([a-zA-Z0-9.-]+):(\\d+)");
            boolean linkPrinted = false;

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String cleanLine = line.replaceAll("\\u001B\\[[;\\d]*[ -/]*[@-~]", "");
                    if (!linkPrinted) {
                        Matcher matcher = urlPattern.matcher(cleanLine);
                        if (matcher.find()) {
                            String remoteLink = matcher.group(0);
                            String host = matcher.group(1);
                            String remotePort = matcher.group(2);

                            System.out.println("\n=== LINKI DO GRY ===");
                            System.out.println("Gracz 1 (lokalnie): tcp://localhost:" + localPort);
                            System.out.println("Gracz 2 (internet): " + remoteLink);
                            System.out.println("Komenda nc (G2):    nc " + host + " " + remotePort);
                            System.out.println("====================\n");
                            linkPrinted = true;
                        } else if (cleanLine.toLowerCase().contains("error")
                                || cleanLine.toLowerCase().contains("denied")
                                || cleanLine.toLowerCase().contains("refused")) {
                            System.err.println("[TUNEL] " + cleanLine);
                        }
                    }
                }
            } catch (IOException ignored) {
            }
        });
        outputReader.setDaemon(true);
        outputReader.start();

        Runtime.getRuntime().addShutdownHook(new Thread(process::destroyForcibly));
    }
}