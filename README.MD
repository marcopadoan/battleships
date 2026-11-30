# Battleship — Phase 1

A small Java console implementation of the classic Battleship game, built as a school project for the ITTS Computer Science program. Two players take turns firing at each other's 15×15 board. Boards are loaded from CSV files, and missing boards are generated automatically.

## Features

- Two-player, turn-based console gameplay.
- Random ship placement when a player's board file is missing.
- Hit, miss, repeated-shot, sunk-ship, and victory handling.
- CSV input boards and separate CSV files for the current game state.
- The opponent's unhit ships are hidden while you take your turn.

Each board contains 16 ships:

| Ships | Length |
| --- | ---: |
| 1 | 5 cells |
| 2 | 4 cells |
| 3 | 3 cells |
| 5 | 2 cells |
| 5 | 1 cell |

The automatic placement generator keeps ships from touching, including diagonally.

## Requirements

- JDK 17 or later.

## Build and run

Run these commands from the project root so the relative `data/` paths resolve correctly:

```bash
javac -d out src/*.java
java -cp out Main
```

The program creates the `data/` directory and generates `giocatore1.csv` or `giocatore2.csv` if either board file is missing. Each generated board is then saved and reused on later launches. In IntelliJ IDEA, set the run configuration's working directory to the project root.

## Gameplay and saved files

Players enter a zero-based row and column (`0`–`14`) for each shot. Invalid numbers and out-of-range coordinates are requested again. Shooting a cell that was already hit or missed does not consume the turn.

The source boards are `data/giocatore1.csv` and `data/giocatore2.csv`. During a game, the program writes the boards with hit and miss markers to `data/giocatore1_stato.csv` and `data/giocatore2_stato.csv`. These state files are recreated from the source boards each time the program starts, so a game cannot currently be resumed after exiting. The source boards are not overwritten when they already exist.

## CSV format

Each line represents one board row, with one comma-separated symbol per cell. A 15×15 board must have exactly 15 lines and 15 cells per line.

```text
A,A,A,A,N,N,N,A,A,A,A,A,A,A,A
A,A,A,A,A,A,A,A,A,A,A,A,A,A,A
...
```

| Symbol | Meaning |
| --- | --- |
| `A` | Water |
| `N` | Unhit ship |
| `C` | Hit ship cell |
| `M` | Missed shot |

The CSV reader checks the board dimensions, fleet composition, ship shape, and ship adjacency. Source boards may contain only `A` and `N` cells.

## Project structure

```text
├── src/
│   ├── BattleField.java          # Board model and display
│   ├── Cell.java                 # One board cell
│   ├── CellState.java            # Cell states and CSV symbols
│   ├── GridCsvReader.java        # Reads a board from CSV
│   ├── GridCsvWriter.java        # Writes a board to CSV
│   ├── Main.java                 # Entry point and game loop
│   ├── Player.java               # Player name and board
│   ├── ShipPlacementService.java # Random fleet placement
│   └── ShootService.java         # Shot and victory logic
└── data/
    ├── giocatore1.csv            # Player 1 source board
    └── giocatore2.csv            # Player 2 source board
```

## Current limitations

- Players cannot choose their own ship positions; missing boards are generated randomly.
- Game progress is reset when the program starts.
- The console redraws both boards every turn.

## Design notes

The code separates board input/output, game rules, and the game loop into different classes. `CellState` is an enum so cell states are explicit, and `GridCsvReader` uses Java's `Files.lines()` API as a learning exercise. Random placement uses repeated random attempts and stops with an error if it cannot place the fleet after a bounded number of restarts.
