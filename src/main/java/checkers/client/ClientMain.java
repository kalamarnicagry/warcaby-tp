package checkers.client;

import checkers.ui.ConsoleUI;
import checkers.ui.UserInterface;

import java.io.IOException;

public class ClientMain {
    private static final String DEFAULT_HOST = "localhost";
    private static final int DEFAULT_PORT = 8888;

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : DEFAULT_HOST;
        int port = DEFAULT_PORT;

        if (args.length > 1) {
            try {
                port = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.err.println("nieprawidłowy numer portu: " + args[1]);
                return;
            }
        }

        UserInterface ui = new ConsoleUI();
        GameClient client = new GameClient(host, port, ui);

        try {
            client.start();
        } catch (IOException e) {
            System.err.println("błąd połączenia z serwerem (" + host + ":" + port + "): " + e.getMessage());
        }
    }
}