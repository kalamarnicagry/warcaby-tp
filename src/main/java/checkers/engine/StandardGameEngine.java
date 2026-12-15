package checkers.engine;

import checkers.engine.rules.MoveRule;
import checkers.engine.rules.PawnForwardMoveRule;
import checkers.engine.rules.SingleCaptureRule;
import checkers.model.Board;
import checkers.model.Move;
import checkers.model.MoveResult;
import checkers.model.PlayerColor;

import java.util.List;
import java.util.Objects;

public class StandardGameEngine implements GameEngine {
    private final Board board;
    private final List<MoveRule> rules;
    private PlayerColor currentTurn;

    public StandardGameEngine() {
        this(new Board());
        initializeBoard();
    }

    public StandardGameEngine(Board board) {
        this.board = Objects.requireNonNull(board, "plansza nie może być nullem");
        this.rules = List.of(
                new PawnForwardMoveRule(),
                new SingleCaptureRule()
        );
        this.currentTurn = PlayerColor.WHITE;
    }

    @Override
    public void initializeBoard() {
        board.setupInitialPieces();
        currentTurn = PlayerColor.WHITE;
    }

    @Override
    public MoveResult applyMove(PlayerColor player, Move move) {
        if (player == null || move == null) {
            return MoveResult.error("brak danych gracza lub ruchu");
        }
        if (player != currentTurn) {
            return MoveResult.error("nie twoja tura (teraz ruch: " + currentTurn + ")");
        }

        for (MoveRule rule : rules) {
            if (rule.supports(board, player, move)) {
                MoveResult result = rule.execute(board, move);
                if (result.valid()) {
                    currentTurn = currentTurn.opposite();
                }
                return result;
            }
        }

        return MoveResult.error("niedozwolony ruch");
    }

    @Override
    public PlayerColor getCurrentTurn() {
        return currentTurn;
    }

    @Override
    public String serializeBoard() {
        return board.toSerializedString();
    }
}