package checkers.rules;

import checkers.model.Board;
import checkers.model.Move;
import checkers.model.MoveResult;
import checkers.model.PlayerColor;

public class StandardStepStrategy implements MoveRuleStrategy {

    @Override
    public boolean isValid(Board board, Move move, PlayerColor player) {
        int dRow = move.to().row() - move.from().row();
        int dCol = Math.abs(move.to().col() - move.from().col());

        int expectedDirection = (player == PlayerColor.WHITE) ? 1 : -1;
        if (dRow != expectedDirection || dCol != 1) {
            return false;
        }

        return board.getField(move.to()).isEmpty();
    }

    @Override
    public MoveResult execute(Board board, Move move) {
        board.movePiece(move.from(), move.to());
        return MoveResult.ok(false);
    }
}
