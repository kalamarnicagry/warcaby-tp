package checkers.model;

import java.util.Objects;

public class Piece {
    private final PlayerColor color;

    public Piece(PlayerColor color) {
        this.color = Objects.requireNonNull(color, "kolor piona nie może być nullem");
    }

    public PlayerColor getColor() {
        return color;
    }
}