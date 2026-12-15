package checkers.engine;

import checkers.model.Board;
import checkers.model.Move;
import checkers.model.MoveResult;
import checkers.model.PlayerColor;
import checkers.rules.GameRules;

public class CheckersGameEngine implements GameEngine {
    private final Board board;
    private final GameRules gameRules;
    private PlayerColor currentTurn;

    public CheckersGameEngine() {
        this(new Board(), new GameRules());
    }

    public CheckersGameEngine(Board board, GameRules gameRules) {
        this.board = board;
        this.gameRules = gameRules;
        this.currentTurn = PlayerColor.WHITE;
    }

    @Override
    public void initializeBoard() {
        board.setupInitialPieces();
        currentTurn = PlayerColor.WHITE;
    }

    @Override
    public MoveResult applyMove(PlayerColor player, Move move) {
        if (player == null) {
            return MoveResult.error("Nie określono gracza.");
        }
        if (player != currentTurn) {
            return MoveResult.error("Teraz tura przeciwnika (" + currentTurn + ").");
        }

        MoveResult result = gameRules.validateAndApplyMove(board, move, player);
        if (result.valid()) {
            currentTurn = currentTurn.opposite();
        }
        return result;
    }

    @Override
    public PlayerColor getCurrentTurn() {
        return currentTurn;
    }

    @Override
    public String serializeBoard() {
        return board.toSerializedString();
    }

    public Board getBoard() {
        return board;
    }
}
