package checkers.rules;

import checkers.model.Board;
import checkers.model.Field;
import checkers.model.Move;
import checkers.model.MoveResult;
import checkers.model.PlayerColor;
import checkers.model.Position;

public class SingleCaptureStrategy implements MoveRuleStrategy {

    @Override
    public boolean isValid(Board board, Move move, PlayerColor player) {
        int dRow = move.to().row() - move.from().row();
        int dCol = move.to().col() - move.from().col();

        if (Math.abs(dRow) != 2 || Math.abs(dCol) != 2) {
            return false;
        }

        if (!board.getField(move.to()).isEmpty()) {
            return false;
        }

        Position midPos = getMiddlePosition(move);
        Field midField = board.getField(midPos);

        return !midField.isEmpty() && midField.getPiece().getColor() != player;
    }

    @Override
    public MoveResult execute(Board board, Move move) {
        Position midPos = getMiddlePosition(move);
        board.movePiece(move.from(), move.to());
        board.removePiece(midPos);
        return MoveResult.ok(true);
    }

    private Position getMiddlePosition(Move move) {
        int midRow = (move.from().row() + move.to().row()) / 2;
        int midCol = (move.from().col() + move.to().col()) / 2;
        return new Position(midRow, midCol);
    }
}