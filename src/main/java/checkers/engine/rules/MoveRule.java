package checkers.engine.rules;

import checkers.model.Board;
import checkers.model.Move;
import checkers.model.MoveResult;
import checkers.model.PlayerColor;

public interface MoveRule {
    boolean supports(Board board, PlayerColor player, Move move);
    MoveResult execute(Board board, Move move);
}