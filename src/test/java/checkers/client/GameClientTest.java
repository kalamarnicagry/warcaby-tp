package checkers.client;

import checkers.ui.UserInterface;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameClientTest {

    @Test
    void shouldRenderBoardAndRePromptOnErrorDuringPlayerTurn() throws IOException {
        String boardState = "w.w.w.w..w.w.w.ww.w.w.w.................b.b.b.b..b.b.b.bb.b.b.b.";
        String serverStream = String.join("\n",
                "WELCOME WHITE",
                "BOARD",
                boardState,
                "YOUR_TURN",
                "ERROR niedozwolony ruch",
                "WAIT"
        ) + "\n";

        List<String> renderedBoards = new ArrayList<>();
        List<String> messages = new ArrayList<>();
        Queue<String> simulatedUserInputs = new ArrayDeque<>(List.of("A3-A4", "A3-B4"));

        UserInterface fakeUi = new UserInterface() {
            @Override
            public void renderBoard(String serializedBoard) {
                renderedBoards.add(serializedBoard);
            }

            @Override
            public void showMessage(String message) {
                messages.add(message);
            }

            @Override
            public String promptMove() {
                return simulatedUserInputs.poll();
            }
        };

        StringWriter clientSentData = new StringWriter();
        GameClient client = new GameClient("localhost", 8888, fakeUi);
        client.runSessionLoop(new BufferedReader(new StringReader(serverStream)), new PrintWriter(clientSentData, true));

        assertEquals(1, renderedBoards.size());
        assertEquals(boardState, renderedBoards.get(0));
        assertTrue(messages.stream().anyMatch(m -> m.contains("WHITE")));
        assertTrue(messages.stream().anyMatch(m -> m.contains("[BŁĄD] niedozwolony ruch")));
        assertEquals(List.of("A3-A4", "A3-B4"), clientSentData.toString().lines().toList());
    }
}