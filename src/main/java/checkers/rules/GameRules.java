package checkers.rules;

import java.util.List;

import checkers.model.Board;
import checkers.model.Field;
import checkers.model.Move;
import checkers.model.MoveResult;
import checkers.model.PlayerColor;

public class GameRules {
    private final List<MoveRuleStrategy> strategies;

    public GameRules() {
        this.strategies = List.of(
                new StandardStepStrategy(),
                new SingleCaptureStrategy()
        );
    }

    public GameRules(List<MoveRuleStrategy> strategies) {
        this.strategies = List.copyOf(strategies);
    }

    public MoveResult validateAndApplyMove(Board board, Move move, PlayerColor currentTurn) {
        if (board == null || move == null || currentTurn == null) {
            return MoveResult.error("Nieprawidłowe dane ruchu.");
        }

        if (move.from() == null || !move.from().isValid()
                || move.to() == null || !move.to().isValid()) {
            return MoveResult.error("Ruch wykracza poza planszę 8x8.");
        }

        if (!move.from().isDarkSquare() || !move.to().isDarkSquare()) {
            return MoveResult.error("Dozwolone są wyłącznie ciemne pola.");
        }

        Field sourceField = board.getField(move.from());
        if (sourceField.isEmpty()) {
            return MoveResult.error("Na polu startowym nie ma piona.");
        }
        if (sourceField.getPiece().getColor() != currentTurn) {
            return MoveResult.error("Wybrany pion należy do przeciwnika.");
        }

        for (MoveRuleStrategy strategy : strategies) {
            if (strategy.isValid(board, move, currentTurn)) {
                return strategy.execute(board, move);
            }
        }

        return MoveResult.error("Ruch niezgodny z zasadami gry.");
    }
}