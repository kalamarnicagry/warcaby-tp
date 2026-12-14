package checkers.server;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import checkers.engine.GameEngine;
import checkers.model.Move;
import checkers.model.MoveResult;
import checkers.model.PlayerColor;

public class GameSession {
    private final String sessionId;
    private final GameEngine engine;
    private final Map<PlayerColor, ClientHandler> clients;
    private final Set<PlayerColor> assignedColors;
    private PlayerColor fallbackTurn;
    private boolean started;
    private boolean finished;

    public GameSession() {
        this(null);
    }

    public GameSession(GameEngine engine) {
        this.sessionId = UUID.randomUUID().toString();
        this.engine = engine;
        this.clients = new EnumMap<>(PlayerColor.class);
        this.assignedColors = EnumSet.noneOf(PlayerColor.class);
        this.fallbackTurn = PlayerColor.WHITE;
        this.started = false;
        this.finished = false;
    }

    public String getSessionId() {
        return sessionId;
    }

    public synchronized boolean isFull() {
        return assignedColors.size() >= 2;
    }

    public synchronized PlayerColor assignNextColor() {
        if (!assignedColors.contains(PlayerColor.WHITE)) {
            assignedColors.add(PlayerColor.WHITE);
            return PlayerColor.WHITE;
        }
        if (!assignedColors.contains(PlayerColor.BLACK)) {
            assignedColors.add(PlayerColor.BLACK);
            return PlayerColor.BLACK;
        }
        throw new IllegalStateException("Sesja jest już pełna.");
    }

    public synchronized void registerClient(ClientHandler handler) {
        PlayerColor color = handler.getPlayerColor();
        assignedColors.add(color);
        clients.put(color, handler);
        handler.sendMessage("WELCOME " + color);

        if (clients.size() == 1) {
            handler.sendMessage("INFO Oczekiwanie na drugiego gracza...");
        } else if (clients.size() == 2) {
            if (engine != null) {
                engine.initializeBoard();
            }
            started = true;
            broadcast("START Rozpoczynamy grę! Zaczyna " + getCurrentTurn() + ".");
            broadcastBoardIfAvailable();
            notifyTurn();
        }
    }

    public synchronized MoveResult handleClientMessage(PlayerColor sender, String rawMessage) {
        if (!started || finished) {
            MoveResult err = MoveResult.error("Gra nie jest aktywna.");
            sendTo(sender, "ERROR " + err.message());
            return err;
        }

        if (sender != getCurrentTurn()) {
            MoveResult err = MoveResult.error("Teraz tura przeciwnika (" + getCurrentTurn() + ").");
            sendTo(sender, "ERROR " + err.message());
            return err;
        }

        Move move;
        try {
            move = Move.parse(rawMessage);
        } catch (IllegalArgumentException e) {
            MoveResult err = MoveResult.error(e.getMessage());
            sendTo(sender, "ERROR " + err.message());
            return err;
        }

        MoveResult result;
        if (engine != null) {
            result = engine.applyMove(sender, move);
            if (!result.valid()) {
                sendTo(sender, "ERROR " + result.message());
                return result;
            }
        } else {
            fallbackTurn = fallbackTurn.opposite();
            result = MoveResult.ok(false);
        }

        String formattedMove = move.from().toNotation() + "-" + move.to().toNotation();
        broadcast("MOVE " + sender + " " + formattedMove);
        broadcastBoardIfAvailable();
        notifyTurn();
        return result;
    }

    public synchronized void handleDisconnect(PlayerColor disconnected) {
        if (!finished) {
            finished = true;
            sendTo(disconnected.opposite(), "INFO Przeciwnik (" + disconnected + ") opuścił grę. Koniec sesji.");
        }
    }

    private void broadcastBoardIfAvailable() {
        if (engine != null) {
            String serialized = engine.serializeBoard();
            if (serialized != null && !serialized.isBlank()) {
                broadcast("BOARD\n" + serialized);
            }
        }
    }

    private void notifyTurn() {
        PlayerColor active = getCurrentTurn();
        sendTo(active, "YOUR_TURN");
        sendTo(active.opposite(), "WAIT");
    }

    private void broadcast(String message) {
        for (ClientHandler handler : clients.values()) {
            handler.sendMessage(message);
        }
    }

    private void sendTo(PlayerColor color, String message) {
        ClientHandler handler = clients.get(color);
        if (handler != null) {
            handler.sendMessage(message);
        }
    }

    public synchronized PlayerColor getCurrentTurn() {
        return engine != null ? engine.getCurrentTurn() : fallbackTurn;
    }

    public synchronized boolean isStarted() {
        return started;
    }
}