package checkers.rules;

import checkers.model.Board;
import checkers.model.Move;
import checkers.model.MoveResult;
import checkers.model.PlayerColor;

public interface MoveRuleStrategy {
    boolean isValid(Board board, Move move, PlayerColor player);
    MoveResult execute(Board board, Move move);
}