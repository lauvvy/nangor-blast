# Nangor Blast

A real-time Bomberman game in Java with terminal and 3D desktop views. Guide Deeper through Red Mountain, defeat five enemies and the boss Hades, and reach the exit before time runs out. Play solo or with a second player on the same keyboard.

Course project for IF2010 Object-Oriented Programming 2026, map type C (Red Mountain).

## Problem Solved

The course asks each group to show object-oriented design in a working program: inheritance, interfaces, polymorphism, generics, exceptions, collections, and concurrency, together with design patterns and SOLID principles. Nangor Blast puts all of them into one game whose rules, timing, input, and display are kept in separate layers.

## Key Features

The status column follows [`TODO.md`](docs/TODO.md). GUI bonus status updated on 4 December 2026.

| Feature | Description | Status |
| --- | --- | --- |
| F00 | Game initialization, map validation, restart | In progress |
| F01 | Player movement, lives, respawn | Done |
| F02 | Normal, Pumped, and Remote Bomb | In progress |
| F03 | Explosion | In progress |
| F04 | Indestructible, Destructible, and Reinforced Block | Done |
| F05 | Patrol and Chase enemies, boss Hades | Done in code and tests. The arenas load Patrol enemies and Hades |
| F06 | Five power-ups | Done |
| F07 | Red Mountain map with Lava Tiles | Lava cycle and damage work in both views |
| F08 | Score | Done |
| F09 | Menu, game states, pause, game over | Done |
| B01 | GUI (bonus), including Customize Character (`X-06`), Audio (`X-07`), and Animated Background (`X-08`) | In progress. Customize Character and Animated Background are complete on `feat/G-04-gui-animation`. Desktop audio and result screens were checked on Windows. |
| B02 | Bomb Kick (bonus) | Done |
| B03 | Map Maker (bonus) | Available in the terminal and desktop |
| B04 | Local Multiplayer (bonus) | Implemented in the terminal and desktop |
| B05 | Five design patterns (bonus) | Not started |
| BXX | Creativity feature (bonus), Run summary on the Game Over screen | Done |

## Screenshot or Demo

A screenshot or demo is not yet available.

## Tech Stack and Rationale

- **Java 21** — the language the course requires, in its current long-term support release.
- **Gradle wrapper** — builds and packages the project without each member installing Gradle.
- **Make** — the specification requires a `Makefile` for build, run, and clean.
- **JLine 3** — reads single key presses and redraws the terminal in real time. Pending confirmation by a spike on the team's terminals.
- **libGDX 1.14.2 with LWJGL3** — renders the arenas in a 3D desktop window. The Gradle GUI source set has its own dependencies, and the installed CLI distribution uses JLine.
- **SLF4J with Logback** — structured logging to a file, so logs do not disturb the game screen.
- **JUnit 5** — unit tests for the game rules.

The design is described in [`ARCHITECTURE.md`](docs/ARCHITECTURE.md).

## Installation and Setup

1. Install JDK 21 and `make`. Gradle is not needed: the wrapper downloads Gradle 8.14.3 on the first build. Check them with:

   ```bash
   java -version
   make --version
   ```

   On Windows, `make` can come from MSYS2 or WinLibs, where it may be named `mingw32-make`. Use that name in place of `make` below.

2. Clone the repository and enter it:

   ```bash
   git clone https://github.com/lauvvy/nangor-blast.git
   cd nangor-blast
   ```

3. Build, then run:

   ```bash
   make build
   make run
   ```

Use `make test` to run the unit tests and `make clean` to remove build output.

Open the 3D desktop game with `make run-gui`. You can also run
`./gradlew runGui` on macOS/Linux or `.\gradlew.bat runGui` in Windows
PowerShell. Set **Mode** to Solo or Co-op, then choose **Start Game** to
play Red Mountain. Filled hearts show remaining lives. In Co-op,
P1 and P2 each have a heart row. Restart reloads the current map and player count.
**Customize** opens Deeper's wardrobe. In Co-op mode, choose **Player 1** or **Player 2** to edit that player's skin, suit color, outfit, and helmet. Both appearances are saved separately.
**Audio** in the lobby and **Audio Settings** in the pause menu set Music
and SFX separately from 0 to 100. Setting a level to 0 mutes that category
immediately. The desktop saves both levels.
Tap a movement key to step one tile. Hold it to keep moving at the step cadence.

**Map Maker** in the lobby opens a 14 × 10 editor for Red Mountain layouts. Pick a brush to paint tiles, validate the layout, and save or load a named map in `config/maps/`. **Play Test** runs the current edit in 3D. The terminal editor and map launcher are available through `make map-maker MAP=FILE` and `make run-map MAP=FILE`.
Menus work with both mouse and keyboard.

To play terminal co-op, run `make run-2p` and tap the movement keys.

| Action | Player 1 | Player 2 |
| --- | --- | --- |
| Move | WASD or arrows | T, F, G, H |
| Place a bomb | B or Space | Y |
| Kick a bomb | K | U |
| Choose Normal, Pumped, or Remote Bomb | N, E, R | 7, 8, 9 |
| Detonate Remote Bombs | Q | O |
| Pause or resume | P or Esc | |

Remote Bombs require the Remote Detonator. Enter confirms the current
menu choice. The desktop lobby also supports Tab and arrows to move
focus and Esc or Backspace to go back from a submenu.
Click the three-line HUD button during play to open the pause menu.
While paused, press 1 to resume, 2 to restart, or 3 for the Main Menu.

Edit `config/keybindings.properties` to change keys for both views.

Logs are written to `logs/nangor-blast.log`, never to the screen.

## Team and Task Division

| Member | NIM | Responsibility |
| --- | --- | --- |
| Laura Paula Gosal | 18225060 | Core contracts, game loop and concurrency, input, CLI view, game flow, MVP, integration, GUI |
| Marshall Farrell Attalla K | 18225062 | Bomb, Explosion, Block, Power-Up, Score, Bomb Kick, Local Multiplayer |
| Muhammad Ilham Malik Amrullah | 18225022 | Normal Enemy, boss framework, Hades, creativity feature |
| Areli Matthew Widodo | 18225102 | Map loading and validation, Lava Tile, configuration, Map Maker, booklet, activity log |

Task-level detail is in [`TODO.md`](docs/TODO.md).

## Project Documents

| Document | Purpose |
| --- | --- |
| [`PRD.md`](docs/PRD.md) | Scope, user stories, and acceptance criteria |
| [`ARCHITECTURE.md`](docs/ARCHITECTURE.md) | Stack, structure, contracts, and the implementation plan |
| [`TODO.md`](docs/TODO.md) | Task status for the whole team |
| [`WORKFLOW.md`](docs/WORKFLOW.md) | Working rules, Git workflow, and definition of done |
| [`DESIGN.md`](docs/DESIGN.md) | Terminal glyphs and GUI visual rules |
| [Class Diagram Nangor Blast](docs/diagram/Class%20Diagram%20Nangor%20Blast.drawio) | Full class diagram with attributes and operations, plus six package detail pages; proposed additions are marked as planned |
| [`IF2010 Spesifikasi Tugas Besar.md`](docs/IF2010%20Spesifikasi%20Tugas%20Besar.md) | The course specification |
| [`log-activity.md`](docs/log-activity.md) | Activity log per member, for Milestone 2 |
