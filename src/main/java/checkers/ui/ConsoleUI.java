package checkers.ui;

import java.io.InputStream;
import java.io.PrintStream;
import java.util.Objects;
import java.util.Scanner;

public class ConsoleUI implements UserInterface {
    private static final int BOARD_SIZE = 8;

    private final Scanner scanner;
    private final PrintStream out;

    public ConsoleUI() {
        this(System.in, System.out);
    }

    public ConsoleUI(InputStream in, PrintStream out) {
        this.scanner = new Scanner(Objects.requireNonNull(in, "strumień wejściowy nie może być nullem"));
        this.out = Objects.requireNonNull(out, "strumień wyjściowy nie może być nullem");
    }

    @Override
    public void renderBoard(String serializedBoard) {
        if (serializedBoard == null || serializedBoard.length() != BOARD_SIZE * BOARD_SIZE) {
            showMessage("nieprawidłowe dane planszy: " + serializedBoard);
            return;
        }

        out.println();
        out.println("    A B C D E F G H");
        out.println("  +-----------------+");

        for (int row = BOARD_SIZE - 1; row >= 0; row--) {
            out.print((row + 1) + " | ");
            for (int col = 0; col < BOARD_SIZE; col++) {
                char cell = serializedBoard.charAt(row * BOARD_SIZE + col);
                out.print(cell + " ");
            }
            out.println("| " + (row + 1));
        }

        out.println("  +-----------------+");
        out.println("    A B C D E F G H");
        out.println();
    }

    @Override
    public void showMessage(String message) {
        out.println(message);
    }

    @Override
    public String promptMove() {
        out.print("podaj ruch (np. A3-B4) lub QUIT aby wyjść: ");
        out.flush();
        if (!scanner.hasNextLine()) {
            return "QUIT";
        }
        return scanner.nextLine().trim();
    }
}