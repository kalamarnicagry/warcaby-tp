package checkers.engine.rules;

import checkers.model.Board;
import checkers.model.Field;
import checkers.model.Move;
import checkers.model.MoveResult;
import checkers.model.PlayerColor;

public class PawnForwardMoveRule implements MoveRule {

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

        int dRow = move.to().row() - move.from().row();
        int dCol = Math.abs(move.to().col() - move.from().col());
        int expectedDirection = (player == PlayerColor.WHITE) ? 1 : -1;

        return dRow == expectedDirection && dCol == 1;
    }

    @Override
    public MoveResult execute(Board board, Move move) {
        board.movePiece(move.from(), move.to());
        return MoveResult.ok(false);
    }
}