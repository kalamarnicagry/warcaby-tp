package checkers.model;

public record Move(Position from, Position to) {

    public static Move parse(String text) {
        if (text == null || !text.trim().matches("(?i)^[A-H][1-8]-[A-H][1-8]$")) {
            throw new IllegalArgumentException("oczekiwany format ruchu np. A3-B4");
        }
        String[] parts = text.trim().split("-");
        return new Move(
                Position.fromNotation(parts[0]),
                Position.fromNotation(parts[1])
        );
    }
}