# Nangor Blast

A real-time Bomberman game for the command line in Java, where one player guides Deeper through Red Mountain, defeats five enemies and the boss Hades, and reaches the exit before time runs out.

Course project for IF2010 Object-Oriented Programming 2026, map type C (Red Mountain).

## Problem Solved

The course asks each group to show object-oriented design in a working program: inheritance, interfaces, polymorphism, generics, exceptions, collections, and concurrency, together with design patterns and SOLID principles. Nangor Blast puts all of them into one game whose rules, timing, input, and display are kept in separate layers.

## Key Features

The status column follows [`TODO.md`](docs/TODO.md). Updated on 4 December 2026.

| Feature | Description | Status |
| --- | --- | --- |
| F00 | Game initialization, map validation, restart | Done |
| F01 | Player movement, lives, respawn | Done |
| F02 | Normal, Pumped, and Remote Bomb | Done |
| F03 | Explosion | Done |
| F04 | Indestructible, Destructible, and Reinforced Block | Done |
| F05 | Patrol and Chase enemies, boss Hades | Done |
| F06 | Five power-ups | Done |
| F07 | Red Mountain map with Lava Tiles | Done |
| F08 | Score | Done |
| F09 | Menu, game states, pause, game over | Done |
| B01 | GUI (bonus), including Customize Character (`X-06`), Audio (`X-07`), and Animated Background (`X-08`) | In progress. Customize Character and Animated Background are complete on `feat/G-04-gui-animation`. Desktop audio and result screens were checked on Windows. |
| B02 | Bomb Kick (bonus) | Done |
| B03 | Map Maker (bonus) | Done in the CLI (`make map-maker`, `make run-map`) |
| B04 | Local Multiplayer (bonus) | Done in the CLI (`make run-2p`, tap keys) |
| B05 | Five design patterns (bonus) | In progress. [Five patterns documented with Java references](docs/ARCHITECTURE.md#five-design-patterns). Awaiting review. |
| BXX | Creativity feature (bonus), Run summary on the Game Over screen | Done |

## Screenshot or Demo

A screenshot or demo is not yet available.

## Tech Stack and Rationale

- **Java 21** — the language the course requires, in its current long-term support release.
- **Gradle wrapper** — builds and packages the project without each member installing Gradle.
- **Make** — the specification requires a `Makefile` for build, run, and clean.
- **JLine 3** — reads single key presses and redraws the terminal in real time. Pending confirmation by a spike on the team's terminals.
- **libGDX** — the GUI bonus, chosen for sprites, animation, and window scaling. Only the GUI view uses it, so the command-line game runs without it.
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

`make test` runs the unit tests, 
`make clean` removes build output, 
`make run-2p` starts two-player local co-op, 
`make map-maker MAP=config/maps/<name>.txt` opens the CLI Map Maker, 
`make run-map MAP=config/maps/<name>.txt` plays a saved map, 
`make spike` runs the JLine terminal spike. 
`make run-gui` starts the GUI once bonus B01 is merged from `feat/G-04-gui-animation`.

Logs are written to `logs/nangor-blast.log`, never to the screen.

## Team and Task Division

| Member | NIM | Responsibility |
| --- | --- | --- |
| Laura Paula Gosal | 18225060 | Core contracts, game loop and concurrency, input, CLI view, game flow, map loader and validator, MVP, integration, GUI, activity log |
| Marshall Farrell Attalla K | 18225062 | Bomb, Explosion, Block, Power-Up, Score, Lava Tile, Bomb Kick, Map Maker, Local Multiplayer |
| Muhammad Ilham Malik Amrullah | 18225022 | Normal Enemy, boss framework, Hades, configuration, How to Play and README, creativity feature, booklet |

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
