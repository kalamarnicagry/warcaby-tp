package checkers.model;

public record MoveResult(boolean valid, String message, boolean pieceCaptured) {

    public static MoveResult ok(boolean captured) {
        return new MoveResult(true, "OK", captured);
    }

    public static MoveResult error(String reason) {
        return new MoveResult(false, reason, false);
    }
}