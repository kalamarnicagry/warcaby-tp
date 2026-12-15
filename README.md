# Warcaby (Checkers) — Aplikacja Klient–Serwer w Javie

Dw osobowe warcaby w architekturze klient–serwer z komunikacją opartą na gniazdach TCP (`java.net.Socket`) oraz interfejsem konsolowym. Projekt realizuje rozdzielenie modelu domeny, reguł gry, silnika rozgrywki, warstwy sieciowej i warstwy prezentacji.

## Wymagania

- **Java 17** lub nowsza
- **Apache Maven 3.8+**
- Opcjonalnie klient `ssh` (do automatycznego zestawienia publicznego tunelu TCP przez `pinggy.io` przy uruchamianiu serwera)

## Struktura projektu

```text
src/
├── main/java/checkers/
│   ├── client/          # Klient TCP (GameClient) oraz punkt startowy klienta (ClientMain)
│   ├── engine/          # Interfejs GameEngine oraz silnik CheckersGameEngine
│   ├── model/           # Model planszy i rozgrywki (Board, Field, Piece, Position, Move, MoveResult, PlayerColor)
│   ├── rules/           # Wzorzec Strategia dla reguł ruchu (GameRules, MoveRuleStrategy, StandardStepStrategy, SingleCaptureStrategy)
│   ├── server/          # Wielowątkowy serwer TCP (Server, GameSession, ClientHandler)
│   └── ui/              # Interfejs UserInterface oraz widok konsolowy ConsoleUI
└── test/java/checkers/  # Testy jednostkowe JUnit 5 (23 testy dla silnika, reguł, serwera, klienta i UI)
```

## Architektura i wzorce projektowe

- **Wzorzec Strategia (`checkers.rules`):** `GameRules` weryfikuje warunki wstępne ruchu (granice planszy 8x8, ciemne pola, właściciel piona), a następnie deleguje walidację i wykonanie ruchu do implementacji interfejsu `MoveRuleStrategy` (`StandardStepStrategy` dla ruchu o 1 pole po przekątnej do przodu oraz `SingleCaptureStrategy` dla pojedynczego bicia o 2 pola po przekątnej).
- **Odwrócenie zależności (DIP):** `GameSession` komunikuje się z logiką gry wyłącznie przez interfejs `GameEngine`, natomiast `GameClient` operuje wyłącznie na interfejsie `UserInterface`.
- **Współbieżność po stronie serwera:** `Server` nasłuchuje na porcie `8888` i obsługuje każdego podłączonego gracza w osobnym wątku (`ClientHandler`) zarządzanym przez `ExecutorService`, a `GameSession` synchronizuje stan partii (`synchronized`).

## Kompilacja i testy

```bash
mvn clean test
```

## Uruchomienie gry

Po skompilowaniu projektu (`mvn compile` lub `mvn clean test`) uruchom aplikację w trzech osobnych oknach terminala:

### 1. Serwer gry
```bash
java -cp target/classes checkers.server.Server
```
Serwer uruchamia nasłuch na `localhost:8888` oraz wypisuje w konsoli adres publicznego tunelu TCP (`host` i `port`) dla gracza łączącego się zdalnie.

### 2. Gracz 1 (Białe — lokalnie)
```bash
java -cp target/classes checkers.client.ClientMain
```

### 3. Gracz 2 (Czarne — lokalnie lub przez internet)
- **Lokalnie:**
  ```bash
  java -cp target/classes checkers.client.ClientMain
  ```
- **Zdalnie (podając host i port wypisane przez serwer):**
  ```bash
  java -cp target/classes checkers.client.ClientMain <host> <port>
  ```

## Protokół komunikacji tekstowej (TCP)

- **Klient $\rightarrow$ Serwer:**
  - `<POLE_OD>-<POLE_DO>` (np. `A3-B4`) — wykonanie ruchu w notacji szachowej (`A`–`H`, `1`–`8`),
  - `QUIT` — opuszczenie rozgrywki.
- **Serwer $\rightarrow$ Klient:**
  - `WELCOME <WHITE|BLACK>` — przydzielenie koloru piona,
  - `INFO <tekst>` / `START <tekst>` — komunikaty informacyjne o stanie sesji,
  - `BOARD` + w kolejnej linii 64-znakowy ciąg reprezentujący planszę (`w`, `b`, `.`),
  - `MOVE <KOLOR> <RUCH>` — potwierdzenie zaakceptowanego ruchu,
  - `YOUR_TURN` / `WAIT` — sterowanie turą graczy,
  - `ERROR <powód>` — odrzucenie nieprawidłowej komendy lub ruchu.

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

    Board *-- "64" Field : zawiera
    Field o-- "0..1" Piece : przechowuje
    Field --> Position : współrzędne
    Piece --> PlayerColor : kolor
    Move --> Position : from / to

    StandardStepStrategy ..|> MoveRuleStrategy
    SingleCaptureStrategy ..|> MoveRuleStrategy
    GameRules o-- "*" MoveRuleStrategy : deleguje walidację
    GameRules ..> Board : modyfikuje
    GameRules ..> Move : sprawdza
    GameRules ..> MoveResult : zwraca

    CheckersGameEngine ..|> GameEngine
    CheckersGameEngine *-- Board
    CheckersGameEngine *-- GameRules
    CheckersGameEngine --> PlayerColor : currentTurn

    Server *-- "*" GameSession : zarządza sesjami
    Server ..> GameEngine : tworzy przez fabrykę
    Server ..> ClientHandler : uruchamia w puli wątków
    GameSession o-- GameEngine : korzysta z kontraktu
    GameSession o-- "0..2" ClientHandler : komunikuje graczy
    ClientHandler ..|> Runnable
    ClientHandler --> GameSession : przekazuje komendy
    ClientHandler --> PlayerColor : przypisany gracz

    ConsoleUI ..|> UserInterface
    GameClient o-- UserInterface : wyświetla i pobiera ruch
    ClientMain ..> GameClient : uruchamia
    ClientMain ..> ConsoleUI : wstrzykuje
```