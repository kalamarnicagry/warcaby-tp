package checkers.model;

public class Board {
    public static final int SIZE = 8;
    private final Field[][] fields;

    public Board() {
        this.fields = new Field[SIZE][SIZE];
        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {
                fields[row][col] = new Field(new Position(row, col));
            }
        }
    }

    public void setupInitialPieces() {
        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {
                Position pos = new Position(row, col);
                fields[row][col].setPiece(null);

                if (!pos.isDarkSquare()) {
                    continue;
                }

                if (row < 3) {
                    fields[row][col].setPiece(new Piece(PlayerColor.WHITE));
                } else if (row > 4) {
                    fields[row][col].setPiece(new Piece(PlayerColor.BLACK));
                }
            }
        }
    }

    public Field getField(Position position) {
        if (position == null || !position.isValid()) {
            throw new IllegalArgumentException("nieprawidłowa pozycja na planszy: " + position);
        }
        return fields[position.row()][position.col()];
    }

    public void movePiece(Position from, Position to) {
        Field source = getField(from);
        Field target = getField(to);

        if (source.isEmpty()) {
            throw new IllegalStateException("brak piona na polu startowym: " + from.toNotation());
        }
        if (!target.isEmpty()) {
            throw new IllegalStateException("pole docelowe jest już zajęte: " + to.toNotation());
        }

        target.setPiece(source.getPiece());
        source.setPiece(null);
    }

    public void removePiece(Position position) {
        getField(position).setPiece(null);
    }

    public String toSerializedString() {
        StringBuilder sb = new StringBuilder(SIZE * SIZE);
        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {
                Piece piece = fields[row][col].getPiece();
                if (piece == null) {
                    sb.append('.');
                } else if (piece.getColor() == PlayerColor.WHITE) {
                    sb.append('w');
                } else {
                    sb.append('b');
                }
            }
        }
        return sb.toString();
    }
}