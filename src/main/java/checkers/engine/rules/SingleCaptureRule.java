package checkers.engine.rules;

import checkers.model.Board;
import checkers.model.Field;
import checkers.model.Move;
import checkers.model.MoveResult;
import checkers.model.PlayerColor;
import checkers.model.Position;

public class SingleCaptureRule implements MoveRule {

    @Override
    public boolean supports(Board board, PlayerColor player, Move move) {
        if (!move.from().isValid() || !move.to().isValid() || !move.to().isDarkSquare()) {
            return false;
        }

        Field fromField = board.getField(move.from());
        Field toField = board.getField(move.to());

        if (fromField.isEmpty() || fromField.getPiece().getColor() != player) {
            return false;
        }
        if (!toField.isEmpty()) {
            return false;
        }

        int dRow = Math.abs(move.to().row() - move.from().row());
        int dCol = Math.abs(move.to().col() - move.from().col());

        if (dRow != 2 || dCol != 2) {
            return false;
        }

        Position middlePos = getMiddlePosition(move);
        Field middleField = board.getField(middlePos);

        return !middleField.isEmpty() && middleField.getPiece().getColor() == player.opposite();
    }

    @Override
    public MoveResult execute(Board board, Move move) {
        Position middlePos = getMiddlePosition(move);
        board.removePiece(middlePos);
        board.movePiece(move.from(), move.to());
        return MoveResult.ok(true);
    }

    private Position getMiddlePosition(Move move) {
        int midRow = (move.from().row() + move.to().row()) / 2;
        int midCol = (move.from().col() + move.to().col()) / 2;
        return new Position(midRow, midCol);
    }
}