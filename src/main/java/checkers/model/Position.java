package checkers.model;

public record Position(int row, int col) {

    public boolean isValid() {
        return row >= 0 && row < 8 && col >= 0 && col < 8;
    }

    public boolean isDarkSquare() {
        return (row + col) % 2 == 0;
    }

    public static Position fromNotation(String notation) {
        if (notation == null || notation.length() != 2) {
            throw new IllegalArgumentException("niepoprawny zapis pola: " + notation);
        }
        int col = Character.toUpperCase(notation.charAt(0)) - 'A';
        int row = notation.charAt(1) - '1';
        Position pos = new Position(row, col);
        if (!pos.isValid()) {
            throw new IllegalArgumentException("pole poza planszą: " + notation);
        }
        return pos;
    }

    public String toNotation() {
        return "" + (char) ('A' + col) + (char) ('1' + row);
    }
}