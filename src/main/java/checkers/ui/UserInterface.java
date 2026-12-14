package checkers.ui;

public interface UserInterface {
    void renderBoard(String serializedBoard);
    void showMessage(String message);
    String promptMove();
}