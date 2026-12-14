package checkers.engine;

import checkers.model.Move;
import checkers.model.MoveResult;
import checkers.model.PlayerColor;

public interface GameEngine {
    void initializeBoard();
    MoveResult applyMove(PlayerColor player, Move move);
    PlayerColor getCurrentTurn();
    String serializeBoard();
}