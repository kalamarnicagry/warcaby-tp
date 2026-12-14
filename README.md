# warcaby - iteracja 1

## konwencja planszy (indeksy 0..7)
- kolumny `A-H` -> `col = 0..7`
- wiersze `1-8` -> `row = 0..7`
- ciemne pola (grywalne): `(row + col) % 2 == 0`
- białe (`WHITE`) startują na dole (`row = 0, 1, 2`) i idą w górę (`+row`).
- czarne (`BLACK`) startują na górze (`row = 5, 6, 7`) i idą w dół (`-row`).
- `serializeBoard()` zwraca 64 znaki (`idx = row * 8 + col`): `w` (biały), `b` (czarny), `.` (puste).

## protokół sieciowy (TCP, linie zakończone `\n`)
- `WELCOME <WHITE|BLACK>` — przydzielenie koloru graczowi
- `INFO <tekst>` — komunikat informacyjny dla użytkownika
- `BOARD <64_znaki>` — aktualny stan planszy
- `TURN <WHITE|BLACK>` — informacja, czyja tura trwa
- `MOVE <A3-B4>` — żądanie ruchu wysyłane przez klienta
- `MOVE_OK <A3-B4>` — potwierdzenie wykonania ruchu
- `ERROR <powód>` — odrzucenie ruchu przez serwer
- `QUIT` — rozłączenie klienta