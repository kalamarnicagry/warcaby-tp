package checkers.ui;

import checkers.model.Board;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleUITest {

    @Test
    void shouldRenderBoardWithRow8AtTopAndRow1AtBottom() {
        Board board = new Board();
        board.setupInitialPieces();

        ByteArrayOutputStream outputBuffer = new ByteArrayOutputStream();
        ConsoleUI ui = new ConsoleUI(
                new ByteArrayInputStream(new byte[0]),
                new PrintStream(outputBuffer, true, StandardCharsets.UTF_8)
        );

        ui.renderBoard(board.toSerializedString());
        String rendered = outputBuffer.toString(StandardCharsets.UTF_8);

        assertTrue(rendered.contains("A B C D E F G H"));
        assertTrue(rendered.contains("8 | . b . b . b . b | 8"));
        assertTrue(rendered.contains("1 | w . w . w . w . | 1"));
        assertTrue(rendered.indexOf("8 |") < rendered.indexOf("1 |"));
    }

    @Test
    void shouldReadAndTrimMoveFromInputStream() {
        ByteArrayInputStream input = new ByteArrayInputStream("  A3-B4  \n".getBytes(StandardCharsets.UTF_8));
        ByteArrayOutputStream outputBuffer = new ByteArrayOutputStream();
        ConsoleUI ui = new ConsoleUI(input, new PrintStream(outputBuffer, true, StandardCharsets.UTF_8));

        assertEquals("A3-B4", ui.promptMove());
    }
}