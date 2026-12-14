package checkers.model;

import java.util.Objects;

public class Field {
    private final Position position;
    private Piece piece;

    public Field(Position position) {
        this.position = Objects.requireNonNull(position, "pozycja pola nie może być nullem");
    }

    public Position getPosition() {
        return position;
    }

    public Piece getPiece() {
        return piece;
    }

    public void setPiece(Piece piece) {
        this.piece = piece;
    }

    public boolean isEmpty() {
        return piece == null;
    }
}