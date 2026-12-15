# Warcaby (Klient–Serwer TCP)

Konsolowa gra w warcaby dla dwóch graczy napisana w Javie 17. Komunikacja między graczami odbywa się przez gniazda TCP, a cała logika i walidacja ruchów działa po stronie serwera.

## Co jest zaimplementowane

- Plansza 8x8 z klasycznym rozstawieniem po 12 pionów (`w` – białe, `b` – czarne).
- Zwykły ruch o jedno pole po przekątnej do przodu.
- Pojedyncze bicie piona przeciwnika po przekątnej (bez damek i wielokrotnych bić).
- Pilnowanie kolejności tur oraz odrzucanie niepoprawnych ruchów po stronie serwera.
- Możliwość gry lokalnie (dwa okna terminala) albo przez sieć dzięki automatycznemu tunelowi SSH (`pinggy.io`) uruchamianemu razem z serwerem.

## Kompilacja i testy

Przed pierwszym uruchomieniem warto skompilować projekt i puścić testy jednostkowe (JUnit 5):

```bash
mvn clean test
```

## Jak uruchomić

Po zbudowaniu projektu (`mvn compile` lub `mvn test`) otwieramy trzy terminale w głównym katalogu repozytorium:

**1. Serwer** (nasłuchuje domyślnie na porcie `8888`):
```bash
java -cp target/classes checkers.server.Server
```
Przy starcie serwer wypisze w konsoli port lokalny oraz adres i port tunelu zdalnego.

**2. Gracz 1 (Białe — lokalnie):**
```bash
java -cp target/classes checkers.client.ClientMain
```

**3. Gracz 2 (Czarne):**
- lokalnie na tym samym komputerze:
  ```bash
  java -cp target/classes checkers.client.ClientMain
  ```
- zdalnie (podając host i port wypisany przez serwer, bez przedrostka `tcp://`):
  ```bash
  java -cp target/classes checkers.client.ClientMain <host> <port>
  ```

## Sterowanie w trakcie gry

- Ruch wpisujemy w formacie `SKĄD-DOKĄD`, np. `A3-B4` lub `C3-D4` (wielkość liter nie ma znaczenia).
- Wpisanie `QUIT` kończy połączenie i zamyka rozgrywkę.

## Podział na pakiety

- `checkers.model` — klasy planszy, pól, pionów, współrzędnych i reprezentacji ruchu (`Board`, `Field`, `Piece`, `Position`, `Move`, `MoveResult`, `PlayerColor`).
- `checkers.rules` — sprawdzanie zasad gry (`GameRules` oraz strategie `StandardStepStrategy` i `SingleCaptureStrategy`).
- `checkers.engine` — silnik rozgrywki trzymający stan planszy i aktualną turę (`GameEngine`, `CheckersGameEngine`).
- `checkers.server` — serwer TCP, obsługa wątków klientów i przebiegu partii (`Server`, `GameSession`, `ClientHandler`).
- `checkers.ui` — interfejs widoku (`UserInterface`) i rysowanie planszy w terminalu (`ConsoleUI`).
- `checkers.client` — klient sieciowy łączący się z serwerem (`GameClient`, `ClientMain`).

## Diagram klas UML

```mermaid
classDiagram
    direction TB

    namespace checkers.model {
        class PlayerColor {
            <<enumeration>>
            WHITE
            BLACK
            +opposite() PlayerColor
        }

        class Position {
            <<record>>
            +row() int
            +col() int
            +isValid() boolean
            +isDarkSquare() boolean
            +fromNotation(String)$ Position
            +toNotation() String
        }

        class Piece {
            -PlayerColor color
            +Piece(PlayerColor)
            +getColor() PlayerColor
        }

        class Field {
            -Position position
            -Piece piece
            +Field(Position)
            +getPosition() Position
            +getPiece() Piece
            +setPiece(Piece) void
            +isEmpty() boolean
        }

        class Board {
            +SIZE int$
            -Field[][] fields
            +Board()
            +setupInitialPieces() void
            +getField(Position) Field
            +movePiece(Position, Position) void
            +removePiece(Position) void
            +toSerializedString() String
        }

        class Move {
            <<record>>
            +from() Position
            +to() Position
            +parse(String)$ Move
        }

        class MoveResult {
            <<record>>
            +valid() boolean
            +message() String
            +pieceCaptured() boolean
            +ok(boolean)$ MoveResult
            +error(String)$ MoveResult
        }
    }

    namespace checkers.rules {
        class MoveRuleStrategy {
            <<interface>>
            +isValid(Board, Move, PlayerColor) boolean
            +execute(Board, Move) MoveResult
        }

        class StandardStepStrategy {
            +isValid(Board, Move, PlayerColor) boolean
            +execute(Board, Move) MoveResult
        }

        class SingleCaptureStrategy {
            +isValid(Board, Move, PlayerColor) boolean
            +execute(Board, Move) MoveResult
            -getMiddlePosition(Move) Position
        }

        class GameRules {
            -List~MoveRuleStrategy~ strategies
            +GameRules()
            +GameRules(List~MoveRuleStrategy~)
            +validateAndApplyMove(Board, Move, PlayerColor) MoveResult
        }
    }

    namespace checkers.engine {
        class GameEngine {
            <<interface>>
            +initializeBoard() void
            +applyMove(PlayerColor, Move) MoveResult
            +getCurrentTurn() PlayerColor
            +serializeBoard() String
        }

        class CheckersGameEngine {
            -Board board
            -GameRules gameRules
            -PlayerColor currentTurn
            +CheckersGameEngine()
            +CheckersGameEngine(Board, GameRules)
            +initializeBoard() void
            +applyMove(PlayerColor, Move) MoveResult
            +getCurrentTurn() PlayerColor
            +serializeBoard() String
            +getBoard() Board
        }
    }

    namespace checkers.server {
        class Server {
            -int port
            -boolean singleSessionMode
            -Supplier~GameEngine~ engineFactory
            -List~GameSession~ sessions
            -ExecutorService clientPool
            -ServerSocket serverSocket
            -boolean running
            +Server(int)
            +Server(int, boolean)
            +Server(int, boolean, Supplier~GameEngine~)
            +start() void
            -assignClient(Socket) void
            -findOrCreateSession() GameSession
            +stop() void
            +getLocalPort() int
            +getSessions() List~GameSession~
            +main(String[])$ void
            -startPublicTunnel(int)$ void
        }

        class GameSession {
            -String sessionId
            -GameEngine engine
            -Map~PlayerColor, ClientHandler~ clients
            -Set~PlayerColor~ assignedColors
            -boolean started
            -boolean finished
            +GameSession()
            +GameSession(GameEngine)
            +getSessionId() String
            +isFull() boolean
            +assignNextColor() PlayerColor
            +registerClient(ClientHandler) void
            +handleClientMessage(PlayerColor, String) MoveResult
            +handleDisconnect(PlayerColor) void
            -broadcastBoard() void
            -notifyTurn() void
            -broadcast(String) void
            -sendTo(PlayerColor, String) void
            +getCurrentTurn() PlayerColor
            +isStarted() boolean
        }

        class ClientHandler {
            -Socket socket
            -GameSession session
            -PlayerColor playerColor
            -PrintWriter out
            -boolean registered
            +ClientHandler(Socket, GameSession, PlayerColor)
            +getPlayerColor() PlayerColor
            +sendMessage(String) void
            +initAndRegister() void
            +run() void
            +close() void
        }
    }

    namespace checkers.ui {
        class UserInterface {
            <<interface>>
            +renderBoard(String) void
            +showMessage(String) void
            +promptMove() String
        }

        class ConsoleUI {
            -int BOARD_SIZE$
            -Scanner scanner
            -PrintStream out
            +ConsoleUI()
            +ConsoleUI(InputStream, PrintStream)
            +renderBoard(String) void
            +showMessage(String) void
            +promptMove() String
        }
    }

    namespace checkers.client {
        class GameClient {
            -String host
            -int port
            -UserInterface ui
            +GameClient(String, int, UserInterface)
            +start() void
            ~runSessionLoop(BufferedReader, PrintWriter) void
            -handlePlayerInput(PrintWriter) boolean
        }

        class ClientMain {
            -String DEFAULT_HOST$
            -int DEFAULT_PORT$+main(String[])$ void
        }
    }

    Board *-- "64" Field
    Field o-- "0..1" Piece
    Field --> Position
    Piece --> PlayerColor
    Move --> Position

    StandardStepStrategy ..|> MoveRuleStrategy
    SingleCaptureStrategy ..|> MoveRuleStrategy
    GameRules o-- "*" MoveRuleStrategy
    GameRules ..> Board
    GameRules ..> Move
    GameRules ..> MoveResult

    CheckersGameEngine ..|> GameEngine
    CheckersGameEngine *-- Board
    CheckersGameEngine *-- GameRules
    CheckersGameEngine --> PlayerColor

    Server *-- "*" GameSession
    Server ..> GameEngine
    Server ..> ClientHandler
    GameSession o-- GameEngine
    GameSession o-- "0..2" ClientHandler
    ClientHandler ..|> Runnable
    ClientHandler --> GameSession
    ClientHandler --> PlayerColor

    ConsoleUI ..|> UserInterface
    GameClient o-- UserInterface
    ClientMain ..> GameClient
    ClientMain ..> ConsoleUI
```