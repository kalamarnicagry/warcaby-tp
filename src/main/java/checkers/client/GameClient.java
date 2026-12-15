package checkers.client;

import checkers.ui.UserInterface;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Objects;

public class GameClient {
    private final String host;
    private final int port;
    private final UserInterface ui;

    public GameClient(String host, int port, UserInterface ui) {
        this.host = Objects.requireNonNull(host, "host nie może być nullem");
        this.port = port;
        this.ui = Objects.requireNonNull(ui, "interfejs użytkownika nie może być nullem");
    }

    public void start() throws IOException {
        try (Socket socket = new Socket(host, port);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            ui.showMessage("połączono z serwerem " + host + ":" + port);
            runSessionLoop(in, out);
        }
    }

    void runSessionLoop(BufferedReader in, PrintWriter out) throws IOException {
        boolean myTurn = false;
        String line;

        while ((line = in.readLine()) != null) {
            String trimmed = line.trim();

            if (trimmed.equals("BOARD")) {
                String boardData = in.readLine();
                if (boardData != null) {
                    ui.renderBoard(boardData.trim());
                }
            } else if (trimmed.startsWith("WELCOME ")) {
                String color = trimmed.substring("WELCOME ".length());
                ui.showMessage("Przydzielono kolor: " + color);
            } else if (trimmed.startsWith("INFO ")) {
                ui.showMessage("[INFO] " + trimmed.substring("INFO ".length()));
            } else if (trimmed.startsWith("START ")) {
                ui.showMessage("[START] " + trimmed.substring("START ".length()));
            } else if (trimmed.startsWith("MOVE ")) {
                ui.showMessage("[RUCH] " + trimmed.substring("MOVE ".length()));
            } else if (trimmed.startsWith("ERROR ")) {
                ui.showMessage("[BŁĄD] " + trimmed.substring("ERROR ".length()));
                if (myTurn && !handlePlayerInput(out)) {
                    break;
                }
            } else if (trimmed.equals("YOUR_TURN")) {
                myTurn = true;
                ui.showMessage("twoja tura!");
                if (!handlePlayerInput(out)) {
                    break;
                }
            } else if (trimmed.equals("WAIT")) {
                myTurn = false;
                ui.showMessage("tura przeciwnika...oczekiwanie na ruch...");
            } else if (!trimmed.isEmpty()) {
                ui.showMessage(trimmed);
            }
        }

        ui.showMessage("rozłączono z serwerem");
    }

    private boolean handlePlayerInput(PrintWriter out) {
        while (true) {
            String input = ui.promptMove();
            if (input == null || input.isBlank()) {
                ui.showMessage("wpisz ruch w formacie np. A3-B4 lub komendę QUIT");
                continue;
            }

            String normalized = input.trim();
            out.println(normalized);

            if ("QUIT".equalsIgnoreCase(normalized)) {
                ui.showMessage("opuszczanie gry...");
                return false;
            }
            return true;
        }
    }
}