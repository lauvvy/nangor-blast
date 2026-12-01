# Project Tasks — Nangor Blast

Local tracker for the four-person team. IDs, owners, and due dates come from the Implementation Plan in [`ARCHITECTURE.md`](ARCHITECTURE.md), where each task's completion criteria are written.

**Last updated** 2 December 2026

## Additional responsibilities

The existing task IDs, descriptions, statuses, branches, dependencies, and deadlines are retained. Existing assignments for Laura, Marshall, and Ilham stay in place; the following responsibilities are added.

| Member | Added responsibility areas | Existing task IDs reassigned |
| --- | --- | --- |
| Laura | Map loading and validation; configuration; activity log PDF | M-01, M-02, M-05, S-08 |
| Marshall | Lava Tile; Map Maker | M-03, M-04, X-03 |
| Ilham | Booklet; related How to Play/README text | S-07, M-06 |

S-08 (activity log PDF) is assigned to Laura. M-06 stays intact as the existing documentation task.

## How to use this file

- **Status** is one of **Pending**, **In progress**, **Blocked**, or **Done**.
- Set a task to **In progress** when you start it, on the branch in the **Branch** column. The merge order is in the Branch plan in `WORKFLOW.md`.
- Set it to **Done** only after its completion criteria in `ARCHITECTURE.md` have been checked. Write what you checked in the last column.
- For **Blocked**, write what has to happen before work can resume and who can unblock it.
- Change only your own rows. If a due date has to move, tell the team and update `ARCHITECTURE.md` in the same commit.
- Add a row to `docs/log-activity.md` whenever you update a row here.

## Dates that cannot move

| Date (WIB) | Event |
| --- | --- |
| 11 Nov 2026, 20.10 | Assistant selection closes |
| 16 Nov 2026, 20.10 | Asistensi 1 deadline. Contact the assistant at least 24 hours before the session. |
| 17 Nov 2026, 20.10 | **Milestone 1** |
| 26 Nov 2026 | Team target: all mandatory features complete in the CLI |
| 1 Dec 2026 | Team target: bonus cut-off. Unfinished bonuses are dropped. |
| 3 Dec 2026, 20.10 | Asistensi 2 deadline |
| 4 Dec 2026, 20.10 | **Milestone 2** |

## Setup and deliverables

| ID | Task | Owner | Branch | Spec | Status | Due | Next step or verification |
| --- | --- | --- | --- | --- | --- | --- | --- |
| S-01 | Scaffold Gradle, Makefile, folders | Laura | `feat/S-01-scaffold` | Milestone 1 | Done | 11 Nov | 10 Nov: on Windows with `mingw32-make`, `make build`, `make test` (1 test), `make run` (prints placeholder), and `make clean` pass with `-Xlint:all -Werror`. Logs go to `logs/nangor-blast.log`. `src`, `config`, `doc`, and the root `README.md` exist. Not yet checked on macOS or Linux. |
| S-02 | Terminal spike with JLine 3 | Laura | `feat/S-02-terminal-spike` | Pedoman 3 | In progress | 12 Nov | 10 Nov: `make spike` builds with no warnings, and a piped run reads 5 keys and exits cleanly. Waiting for all four members to run it in a real terminal and fill the results table in `ARCHITECTURE.md`. |
| S-03 | Choose assistant, invite to repo, book Asistensi 1 | Laura | No branch | Asistensi | Pending | 11 Nov | Fill the assistant sheet before 20.10 WIB. |
| S-04 | Hold Asistensi 1 | Laura | No branch | Asistensi | Pending | 16 Nov | Bring the twelve open questions in `PRD.md` section 8. |
| S-05 | Milestone 1 PDFs | Laura | `docs/S-05-milestone-1` | Milestone 1 | Pending | 17 Nov | Each owner draws the class diagram for their packages by 15 Nov. |
| S-06 | Hold Asistensi 2 | Laura | No branch | Asistensi | Pending | 3 Dec | Book the session by 30 Nov. |
| S-07 | Booklet, A5, at most 15 pages | Ilham | `docs/S-07-booklet` | Buklet | Pending | 3 Dec | Collect meeting screenshots and early sketches from now on for the development story. |
| S-08 | Activity log PDF | Laura | `docs/S-08-activity-log` | Log Activity | Pending | 4 Dec | Remind members to fill `docs/log-activity.md` weekly. |
| S-09 | Release and public repository | Laura | Tag `v1.0` on `main` | Milestone 2 | Pending | 4 Dec | Waits for S-07, S-08, S-10. |
| S-10 | Full integration test | All | `fix/<short-name>` per bug | Pedoman 10 | Pending | 2 Dec | Walk through every acceptance criterion in `PRD.md` section 4. |

## Core and MVP

| ID | Task | Owner | Branch | Spec | Status | Due | Next step or verification |
| --- | --- | --- | --- | --- | --- | --- | --- |
| C-01 | Core types and contracts | Laura | `feat/C-01-core-contracts` | F00.1 | Done | 12 Nov | 10 Nov: `make build` passes with `-Werror`, 35 tests green. Every contract except the plain interfaces `Renderer` and `InputSource` has a test. `TimerSystemTest` is the sample system test with no game loop. Signatures recorded in `ARCHITECTURE.md`. Needs review by Marshall, Ilham, and Areli. |
| C-02 | Game loop and threads | Laura | `feat/C-02-game-loop` | F09.3 | Done | 13 Nov | 10 Nov: `GameLoopTest` with a fake clock and uneven 1–40 ms frames shows 300 real seconds give 300 ± 1 game seconds, and a 2-second stall runs 5 ticks. `KeyBindingsTest` refuses a key bound twice. `CliInputTest` turns keys from `config/keybindings.properties` into commands. `GameSessionTest` shows the threads `input`, `game-loop`, and `render`, a key reaching the loop through the queue, and every thread stopped within 1 second. Rerun 5 times, all green. Not run in a real terminal until C-05. |
| C-03 | CLI renderer and HUD | Laura | `feat/C-03-cli-renderer` | F09.3, F07.2 | Done | 13 Nov | 10 Nov: `CliFrameTest` shows the `DESIGN.md` glyphs two characters per tile, the draw priority, and a HUD with lives, selected bomb, score, and a timer that turns red below 30 seconds. `CliRendererTest` on a JLine test terminal shows an identical frame writes nothing, a one-tile move rewrites two cells without clearing, a resize redraws everything, and a 40 × 10 terminal gets one message asking for 48 × 13. Not seen in a real terminal until C-05. |
| C-04 | Player movement and collision | Laura | `feat/C-04-player-movement` | F01.2.1, F01.2.3 | Done | 14 Nov | 10 Nov: `PlayerSystemTest` shows a held move covering 40 ± 1 tiles in 10 seconds at speed 4 and 60 ± 1 at speed 6, one tile per step, movement stopped by a wall, an enemy, an active bomb, and the map edge, a move 0.15 seconds early kept and one 0.20 seconds early dropped, and stepping into an enemy costing one life with a `PlayerDamaged` event while the two never share a tile. Enemy and bomb are test stand-ins until E-01 and B-01. |
| C-05 | MVP-0 walking skeleton | Laura | `feat/C-05-mvp0` | F09 | Done | 14 Nov | 11 Nov: `MvpZeroTest` on the real composition shows the 14 × 10 Red Mountain layout in MENU, moves ignored in the menu, Deeper walking after confirm and stopping at a block, pause freezing the timer and moves, LOSE at 0 seconds, and confirm quitting. `MainTest` plays menu → step → pause → quit through `Main.play` on a JLine test terminal and checks the terminal is given back, and refuses a dumb terminal. 79 tests green, app tests rerun 5 times. 11 Nov, by hand in Windows Terminal (`windows-vtp`): the map, HUD, and prompt draw without flicker, Deeper walks with WASD and the arrows and stops at blocks and enemies, the timer counts down, P pauses and resumes, and Backspace from the pause quits and gives the terminal back. |
| C-06 | Lives, invulnerability, respawn | Laura | `feat/C-06-lives-respawn` | F01.2.2, F01.2.4 | Done | 19 Nov | 11 Nov: `LifeSystemTest` shows one life lost per activation and per tick, a respawn at the spawn point, the nearest free tile by walking distance when the spawn is occupied, never a tile holding another entity, invulnerability lasting exactly 1.5 seconds after the respawn, one `PlayerDamaged` per life, and no respawn at 0 lives followed by LOSE. `MvpZeroTest` shows contact with a stand-in enemy sending Deeper back to the spawn point, invulnerable. `CliFrameTest` shows the dimmed player. 94 tests green. |
| C-07 | Menu, pause, restart, game over | Laura | `feat/C-07-game-flow` | F09.1, F09.5, F00.4 | Done | 20 Nov | 11 Nov: `GameFlowTest` shows the screen stack (How to Play pushed, back returns to the menu), up and down wrapping, number keys choosing, an invalid or unbound key showing an error while the menu stays open, pause offering Resume, Restart, and Main Menu, a held pause key toggling once, and the final score on the WIN and LOSE screens. `MvpZeroTest` shows a fresh world for restart with every initial value. `MainTest` plays menu, pause, Main Menu (a new session), and Exit through `Main.play` and checks the terminal is given back. `CliFrameTest` shows the boxed panel, the dimmed map, and the tallest menu fitting. 106 tests green, app tests rerun 5 times. Not yet seen in a real terminal. |
| C-08 | Win and lose check | Laura | `feat/C-08-win-lose` | F09.4 | Done | 16 Nov | 11 Nov: `WinLoseSystemTest` shows the exit staying locked until the 5 Normal Enemies and the boss are defeated, standing on a locked exit not winning, WIN only with the player on the open exit, LOSE at 0 seconds and at 0 lives (even on the open exit), and one `GameEnded` event with the lives and seconds for the score bonus. `MvpZeroTest` shows stand-in enemies costing lives until LOSE and keeping the exit locked. 84 tests green. Enemies are stand-ins until E-01. |
| C-09 | MVP-1 integration | Laura | `feat/C-09-mvp1` | F00.2 | Pending | 17 Nov | Waits for C-05, C-08, B-01, B-02, M-01, E-01. |

## Bomb, Explosion, Block, Power-Up, Score

| ID | Task | Owner | Branch | Spec | Status | Due | Next step or verification |
| --- | --- | --- | --- | --- | --- | --- | --- |
| B-01 | Bomb base and Normal Bomb | Marshall | `feat/B-01-normal-bomb` | F02.1, F02.2.1, F02.3, F01.2.5 | Done | 15 Nov | 12 Nov: `make build` passes with `-Werror`, 114 tests green. `BombSystemTest` shows a 3-second fuse, placement refused at full capacity, on a tile with a bomb, and outside PLAYING, capacity returned, blast range fixed at placement, and the player leaving the bomb tile but not re-entering it. Capacity returns when the bomb goes off; B-02 moves it to the end of the explosion. Reviewed by Ilham in PR #11. |
| B-02 | Explosion spread and damage | Marshall | `feat/B-02-explosion` | F03 | Done | 16 Nov | 15 Nov: `make build` passes with `-Werror`, 133 tests green. `ExplosionSystemTest` shows the center and four arms, arms stopping at the map edge and at each block type (Destructible destroyed, Reinforced only by a Pumped Bomb, neither tile in the area), a 0.5-second duration, power-ups unaffected, `takeDamage` called once per target, the owner not immune, an invulnerable player unhurt, capacity returned when the explosion ends, and another bomb in the area triggered. Power-up drops from blocks come in B-07, bounded chains in B-06. Reviewed by Marshall with Ilham, pairing in person. Merged in PR #15. |
| B-03 | Three block types | Marshall | `feat/B-03-blocks` | F04 | Done | 15 Nov | 12 Nov: `make build` passes with `-Werror`, 122 tests green. `BlockTest` shows every type blocking every mover, Indestructible never destroyed, Destructible destroyed by every bomb, Reinforced only by a Pumped Bomb, a destroyed block's tile walkable again, and no bomb on an Indestructible tile. `TestWorlds` now builds `#` as an `IndestructibleBlock`. The power-up a Destructible Block may release comes in B-07. Reviewed by Marshall with Ilham, pairing in person. |
| B-04 | Pumped Bomb and type selection | Marshall | `feat/B-04-pumped-bomb` | F02.2.2, F02.3.2 | Done | 20 Nov | 1 Dec: marked Done without Ilham's review because of the deadline; every completion criterion is covered by `PumpedBombTest`, and the full suite (240 tests) passes on Windows with JDK 21. 20 Nov: behavior came in with the spec 1.2 bomb revision (`601bebe`). `PumpedBombTest` (7 tests) drives the real `PlayerSystem`, `BombSystem`, and `ExplosionSystem`: no explosion at 4.45 s and one at 4.5 s, arms reaching `blastRange + 2`, range capped at 7, a Reinforced Block destroyed, 2 damage to a target, selection changing only later bombs, and selection ignored while paused. On Ubuntu with JDK 21, `gradlew build -x test` passes with `-Werror` and 179 tests in core, model, engine, mapio, and input pass. `CliInputTest` hangs and `CliRendererTest` fails 3 tests on Linux; both are unchanged by this branch; Laura needs to check them on Linux. Awaiting review by Ilham. |
| B-05 | Remote Bomb and detonate | Marshall | `feat/B-05-remote-bomb` | F02.2.3, F02.3.3 | Done | 21 Nov | 1 Dec: behavior came in with the spec 1.2 bomb revision (`601bebe`). `RemoteBombTest` (4 tests) drives the real `PlayerSystem`, `BombSystem`, and `ExplosionSystem`: Remote refused before the Remote Detonator (a Normal Bomb is placed instead), no explosion after 500 seconds, detonate exploding every Remote Bomb of the player while a Normal Bomb waits for its fuse, and detonate with no Remote Bomb doing nothing, also after the last one has exploded. 249 tests green on Windows with JDK 21. Not reviewed. |
| B-06 | Bounded chain reactions | Marshall | `feat/B-06-chain-reaction` | F02.3.7, F03.2.6 | Done | 23 Nov | 1 Dec: the bounded chain came with B-02 and the spec 1.2 revision. `ChainReactionTest` (2 tests) puts a Normal, Pumped, or Remote Bomb on every walkable tile, sets off one, and shows one `ExplosionSystem.update` leaving no bomb and exactly one explosion center per bomb, on a 7 × 5 map with Indestructible and Destructible Blocks and on a 21 × 21 map (about 0.3 s). 251 tests green on Windows with JDK 21. Not reviewed. |
| B-07 | Power-ups | Marshall | `feat/B-07-powerups` | F06 | Done | 25 Nov | 1 Dec: `gradlew build` passes with `-Werror` on Windows with JDK 21, 240 tests green. `PowerUpSystemTest` (11 tests) shows about 30% of 10,000 seeded drops with all five types, the same seed giving the same drops, a destroyed Destructible Block releasing a power-up on its now walkable tile through the real `ExplosionSystem`, each effect's step and cap, pickup by the player only and not while paused, the power-up leaving the map, effects kept after losing a life, and explosions leaving power-ups alone. Remote Detonator guarantee: the last Destructible Block always drops one if none was ever obtainable. Power-ups placed in the map file (`+ f s r h`) still need `EntityFactory` support (M-01, now Laura). Not yet seen in a real terminal. Not reviewed. |
| B-08 | Score | Marshall | `feat/B-08-score` | F08 | Done | 26 Nov | 1 Dec: `gradlew build` passes with `-Werror` on Windows with JDK 21, 245 tests green. `ScoreSystemTest` (5 tests) shows 100 for a Normal Enemy defeated through the real `EnemySystem`, 500 for Hades, WIN through the real `WinLoseSystem` adding 100 per life and 10 per second left (rounded up as the HUD shows), LOSE adding nothing, and a new world starting at 0. `GameFactory.newLoop` attaches it to every new world. Not yet seen in a real terminal. Not reviewed. |

## Enemy and Boss

| ID | Task | Owner | Branch | Spec | Status | Due | Next step or verification |
| --- | --- | --- | --- | --- | --- | --- | --- |
| E-01 | Enemy base and Patrol Enemy | Ilham | `feat/E-01-patrol-enemy` | F05.1, F05.2 | Done | 15 Nov | 15 Nov: PR #13 ter-merge. EnemySystemTest hijau: musuh mengikuti jalur dan berbalik di ujung, berbalik saat tile berikutnya tembok, tidak berbagi tile dengan musuh lain. Asumsi kerja: patroli bolak-balik dan berbalik saat terblokir. Belum dicoba di terminal sungguhan. |
| E-02 | Chase Enemy | Ilham | `feat/E-02-chase-enemy` | F05.2 | Done | 19 Nov | 22 Nov: PR #22 ter-merge. ChaseBehaviorTest hijau (5 tes): pindah ke CHASE di jarak 3 atau kurang, memutari blok, jalur dihitung ulang hanya saat player pindah tile, kembali ke patroli di luar jarak 3, dan kembali ke patroli setelah 1 detik tanpa jalur. `make test` lolos. Belum dicoba di terminal sungguhan. |
| E-03 | Contact damage and enemy defeat | Ilham | `feat/E-03-enemy-contact` | F01.2.2, F03.2.5 | Done | 20 Nov | 22 Nov: PR #23 ter-merge. `EnemySystemTest` hijau (6 tes): musuh yang melangkah ke player mengurangi satu nyawa tanpa berbagi tile, musuh yang terkena damage dinonaktifkan oleh `EnemySystem` di tick berikutnya, dan `EnemyDefeated` terkirim sekali dengan nilai 100. Kekalahan karena ledakan dites lewat `takeDamage` dengan sumber `EXPLOSION`, belum dengan `ExplosionSystem` sungguhan. Belum dicoba di terminal sungguhan. |
| E-04 | Boss framework | Ilham | `feat/E-04-boss-framework` | F05.3.1 | Done | 22 Nov | 25 Nov: PR #24 (`Boss`, `AttackPattern`, `BossPhase`, `BossAttackState`) dan #25 (`BossSystem`, `BossSystemTest`, perbaikan `Boss.takeDamage`) ter-merge. `make build` lolos dan `BossSystemTest` hijau (5 tes): siklus peringatan 1 detik, aktif sesuai durasi serangan, dan cooldown 5 detik. Boss rentan 4 detik pertama setelah serangan khusus saja dan tidak terluka saat tidak rentan. Damage 1 atau 2 mengikuti `Damage.amount()` dari bom. Fase 2 mulai saat health tinggal setengah. Serangan tidak diulang selama ada serangan lain yang bisa dipakai. `BossSystem` terdaftar di `GameFactory`. Asumsi kerja: boss memulai dengan cooldown 5 detik sebelum serangan pertama. Belum dites: serangan boss melukai player dan `EnemyDefeated` untuk boss. Belum dicoba di terminal sungguhan. |
| E-05 | Hades phase 1 attacks | Ilham | `feat/E-05-hades-phase1` | F05.3.4 | Done | 24 Nov | 28 Nov: #PR 26 ter-merge. `Hades`, `HeavyPunch`, `SpinAttack`, `GroundSlam`, `BeamAttack`, `AttackTiles`, dan arah hadap di `Boss`. `HadesAttackTest` hijau (6 tes): tile dan durasi tiap serangan fase 1 dibandingkan dengan tabel PRD untuk keempat arah hadap, Hades rentan hanya setelah Heavy Punch dan Spin Attack, dan Hades menghadap pemain. Asumsi kerja: semua serangan selalu bisa dipakai, arah Beam mengikuti arah hadap, Spin dan Slam tidak berhenti di blok. Belum dicoba di terminal sungguhan. |
| E-06 | Hades phase 2 variants | Ilham | `feat/E-06-hades-phase2` | F05.3.4 | Done | 26 Nov | `HadesAttackTest` hijau (total 10 tes, 4 untuk fase 2): Heavy Punch dengan palang T, Spin radius 2 (24 tile), Beam tiga baris atau kolom, dan Ground Slam 3 × 4. Asumsi kerja: palang T hanya muncul bila tiga tile ke depan bebas, radius 2 berarti persegi 5 × 5 tanpa tengah, dan "dua baris atau kolom bersebelahan" berarti satu di tiap sisi garis pemain. Belum dicoba di terminal sungguhan. |
| E-07 | Attacks stopped by blocks, warning tiles | Ilham | `feat/E-07-boss-blocking` | F05.3.1 | Done | 26 Nov | PR #28 ter-merge. `BossSystemTest` hijau (total 8 tes, 3 baru): Heavy Punch berhenti di blok (`straightAttackStopsAtBlock`), serangan area menjangkau tile blok tetapi blok tetap aktif (`bossAttackDoesNotDamageBlocks`), dan tile peringatan ada di `GameWorld` selama tepat 1 detik lalu dihapus saat serangan aktif (`warningTilesAreInTheWorldForExactlyOneSecond`). Belum dicek: tampilan tile peringatan di layar, karena Hades belum ada di peta nyata. Belum dicoba di terminal sungguhan. |

## Map and environment

| ID | Task | Owner | Branch | Spec | Status | Due | Next step or verification |
| --- | --- | --- | --- | --- | --- | --- | --- |
| M-01 | Map format, loader, entity factory | Laura | `feat/M-01-map-loader` | F00.2, F07.1, F07.2 | Done | 15 Nov | Implementation completed on 30 Nov. The initial loader and entity factory are on `main` (`b758cd4`). On 1 Dec, the Map class diagram alignment was pushed to `feat/M-01-map-loader` (`4113ae2`). Clean build on JDK 21 passed 240 tests, including 65 mapio and terrain tests. 2 Dec: reviewed by Marshall together with M-02, which already contains every M-01 commit; merging M-02 alone is enough. Awaiting merge. |
| M-02 | Map validator | Laura | `feat/M-02-map-validator` | F00.3 | Done | 19 Nov | 1 Dec: Implementation complete. The 14 × 10 layout, entity counts, spawn placement, and route validation were pushed to `feat/M-02-map-validator` (`474bee1`). Invalid maps report the failed rule. Clean build on JDK 21 passed 258 tests, including 18 validator tests. 2 Dec: reviewed by Marshall, no blocking issue. A trial merge onto `main` (`3b767de`) builds and passes 303 tests; only `docs/TODO.md` conflicts (keep the Done rows). Follow-up: `EntityFactory` and the validator still reject the power-up symbols `+ f s r h` from F07.2. Awaiting merge. |
| M-03 | Tiles and Lava Tile cycle | Marshall | `feat/M-03-lava-cycle` | F07.3.3 | Pending | 21 Nov | Starts after C-01. ERUPTING duration awaits PRD open question 2. |
| M-04 | Lava damage and warning tiles | Marshall | `feat/M-04-lava-damage` | F07.3.3, F01.2.2 | Pending | 23 Nov | Starts after M-03. |
| M-05 | Configuration files | Laura | `feat/M-05-config` | F05.2, F06.3 | Pending | 24 Nov | Starts after M-01. |
| M-06 | How to Play text, README feature table | Ilham | `feat/M-06-how-to-play` | F09.1.1 | In progress | 26 Nov | Layar How to Play kini memuat tujuan dan semua 15 kontrol dari key bindings (menambah kontrol menu: gerak, pilih, kembali, dan nomor). `GameFlowTest` menambah 2 tes: setiap kontrol dan tujuan tampil, dan tombol dibaca dari fungsi binding, bukan huruf tetap. Tabel fitur dan tabel tim di `README.md` diperbarui sesuai `TODO.md`. |

## GUI (bonus B01)

| ID | Task | Owner | Branch | Spec | Status | Due | Next step or verification |
| --- | --- | --- | --- | --- | --- | --- | --- |
| G-01 | libGDX window and renderer | Laura | `feat/G-01-gui-window` | B01 | Pending | 22 Nov | Starts after C-05. First pin the libGDX version and confirm an empty window opens on all four machines. |
| G-02 | GUI key input | Laura | `feat/G-02-gui-input` | B01 | Pending | 24 Nov | Starts after G-01. |
| G-03 | GUI menu, HUD, pause, game over | Laura | `feat/G-03-gui-screens` | B01 | Pending | 27 Nov | Starts after G-01 and C-07. |
| G-04 | Animation | Laura | `feat/G-04-gui-animation` | B01 | Pending | 1 Dec | Starts after G-01. |

## Other bonuses

| ID | Task | Owner | Branch | Spec | Status | Due | Next step or verification |
| --- | --- | --- | --- | --- | --- | --- | --- |
| X-01 | Five design patterns documented | Laura | `docs/X-01-design-patterns` | B05 | Pending | 1 Dec | Keep the pattern table in `ARCHITECTURE.md` current as classes are written. |
| X-02 | Bomb Kick | Marshall | `feat/X-02-bomb-kick` | B02 | Done | 29 Nov | 1 Dec: new action `KICK` (key `K`) kicks the resting bomb on the tile the player faces; it slides 8 tiles per second. `BombKickTest` (7 tests) shows a kicked bomb sliding until a block, the map edge, another bomb, an enemy, or a player, with its fuse still running and exploding where it stopped; sliding over a power-up without taking it; place, step away, turn, and kick through the real `PlayerSystem` and `BombSystem`; and no kick with nothing in front, facing away, or paused. How to Play lists the key. 258 tests green on Windows with JDK 21. Not seen in a real terminal. Not reviewed. |
| X-03 | Map Maker | Marshall | `feat/X-03-map-maker` | B03 | Pending | 1 Dec | Starts after M-02. |
| X-04 | Local Multiplayer | Marshall | `feat/X-04-local-multiplayer` | B04 | Done | 1 Dec | 1 Dec: `make run-2p` (or `Main --players 2`) adds player two on the free tile beside player one; p2 keys `T F G H` move, `Y` bomb, `U` kick, `O` detonate, `7 8 9` bomb type. `LocalMultiplayerTest` (14 tests) covers all eight B04 rules: own keys, position, lives, and step timing; enemies hurting and chasing the closest living player; own bombs and capacity; power-up effect for the collector only; shared score and timer with the WIN bonus counting both players' lives; explosions hurting both, owner included; LOSE only when both are out of lives (the one out leaves the map) or at time 0; WIN when either living player reaches the open exit. One-player behavior unchanged. HUD shows `Lives 3/2`; player two is an amber `P`. How to Play states the terminal limit (tap keys). 272 tests green on Windows with JDK 21. Not checked: both players holding keys at once in the GUI, because the GUI (G-01) does not exist yet; PRD question 12 accepts tapping in the CLI. Not seen in a real terminal. Not reviewed. |
| X-05 | Creativity feature | Ilham | `feat/X-05-creativity` | BXX | Pending | 1 Dec | The team picks the feature by 20 Nov. |
