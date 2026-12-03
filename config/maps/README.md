# Map file format

`red-mountain.txt` is the F07.3.3 Red Mountain layout: 14 columns by 10 rows,
with one player, five Normal Enemies, one boss, one exit, eight Lava Tiles,
and four Destructible Blocks.

Maps are UTF-8 text with one row per line. LF and CRLF line endings and a
single UTF-8 BOM at the beginning are supported. A final newline is optional.
Rows must be nonempty and have equal widths. Spaces, blank lines, headers,
and comments are not part of the format; `#` always means a wall.

| Symbol | Initial contents |
| --- | --- |
| `.` | `FloorTile` terrain, held in `GameMap` |
| `#` | `IndestructibleBlock` |
| `D` | `DestructibleBlock` |
| `R` | `ReinforcedBlock` |
| `P` | Player zero at its spawn, with the model's initial stats |
| `E` | Normal Enemy from the configured enemy constructor |
| `B` | Boss from the configured boss constructor |
| `H` | Lava Tile from the configured lava constructor, initially dormant |
| `X` | Closed `Exit` |
| `+` | Bomb Up |
| `f` | Fire Up |
| `s` | Speed Up |
| `r` | Remote Detonator |
| `h` | Heart |

Bombs and explosions are created during play. Reinforced Blocks are supported by the legend, although
the supplied Red Mountain layout contains none.

The top-left tile is `Position(0, 0)`. Columns increase to the right and rows
increase downwards. Error messages use one-based row and column numbers.

## Loading

`mapio.MapLoader` reads the file and returns a new `GameWorld` in `PLAYING`,
with score zero, the supplied timer, and exactly one player. The filename
without its extension is the world's map name (`red-mountain` for the
supplied file). `parse(name, rows)` accepts a caller-supplied display name
and the same format in memory. Both entry points have an overload accepting
a `Random` instance, which is retained by the world for deterministic tests.

Following `docs/diagram/Class Diagram Map.drawio`, the loader separates
`readRows(path)`, validation through its `MapValidator`, and
`EntityFactory.populate(world, rows)`. `readRows` only decodes UTF-8 text;
`parse` removes one initial BOM, copies the rows, and validates them before
constructing the world. Both `load` and `parse` enforce the Red Mountain
rules described below.

`EntityFactory.create(symbol, position)` returns an `Entity` for every
supported symbol, including `FloorTile` for `.`. `populate` accepts a fresh
world and normalized rows, checks the dimensions and player spawn, prepares
all results, and then installs terrain and occupants. A failed creator does
not install a partial map or duplicate the player.

`world.map()` exposes `GameMap`, which owns a `Grid<Tile>`. `Tile` extends
`Entity`, and `FloorTile` extends `Tile`. Terrain stays at its grid
coordinates. Every cell has floor beneath its occupant unless it contains
lava. `tileAt(position)` reads terrain; `isWalkable(position)` checks terrain
and bounds. `world.isBlockedFor(mover, position)` also checks blocks and
actors occupying the cell.

Floor terrain does not appear in `world.entitiesAt`, so a floor tile does
not prevent respawn. Lava is the same object in both the terrain grid and
the gameplay entity list, making it available to hazard systems.
`GameMap.lavaTiles()` returns an immutable snapshot in row order; its
return type is `List<Tile>` and file-backed arenas fill it with `LavaTile` instances.

The composition root supplies player speed, time limit, and three entity
creation functions to keep configuration and game rules out of the parser:

```java
EntityFactory entities = new EntityFactory(playerSpeed, enemyCreator, bossCreator, lavaCreator);
MapLoader loader = new MapLoader(entities, timeLimit);
GameWorld world = loader.load(Path.of("config", "maps", "red-mountain.txt"), random);
```

Each creator is a `Function<Position, ? extends Entity>` and must return a
fresh, active entity at the requested position. The enemy and boss must
have the matching `EntityKind` and implement `Hostile`; lava must extend
`Tile` and have kind `LAVA_DORMANT`. The enemy creator can select a configured movement strategy
per spawn. Missing creators fail at construction; incorrect results or
creator failures produce `InvalidMapException` with the tile context.
Reusing an entity for multiple tiles is rejected.

All rows are checked before the loader calls the creators. An unreadable
file, malformed UTF-8, unknown character, ragged map, or missing/duplicate
`P` produces `InvalidMapException`. File errors name the path and preserve
their cause. The loader returns a world only after construction succeeds.

## Red Mountain validation (F00.3)

`MapValidator.validate(rows)` checks an in-memory layout using the same
rules as the loader. It expects a 14 × 10 grid with one `P`, five `E`,
one `B`, and one `X`. One symbol per cell keeps spawn markers distinct
in the file. The factory stages the actual entities and checks that their
spawn positions are distinct and walkable before adding them to the world.

The validator checks for a route from the player to the boss area and
the exit. It then looks for reachable bomb placements that let the player
retreat beyond the flames. Permanent walls stop movement and blasts.
Normal and Pumped Bombs clear Destructible Blocks, and only Pumped Bombs
clear Reinforced Blocks. Lava is traversable between eruptions. The check
requires a way to defeat all enemies and reach the exit without relying
on random power-ups or sacrificing lives. This is a layout check.
It does not simulate moving enemies, Hades attack timing, or lava phases.

`InvalidMapException.rule()` identifies a rejected rule. File loads add
the file path to the error. Unreadable files retain their I/O cause.
The loader returns a playable world only after validation and entity
placement succeed.

`MapLoader` validates the layout before `EntityFactory` places its entities.
For the shipped Red Mountain map, the factory also checks that each
configured route starts at the corresponding `E` spawn and follows
adjacent, walkable tiles.

## CLI and desktop integration

`GameFactory` loads this map through `MapLoader` on CLI startup, Restart,
and Main Menu. The CLI reports a failed rule and the file path and exits
with status 1. The distribution includes editable map, key binding, and
game configuration files under `config/`. A file under the working directory's
`config/` takes priority over the corresponding packaged file.

Desktop **Start Game** loads [Red Mountain](red-mountain.txt). **Map Maker**
validates and previews custom layouts using the same map rules.

The map defines player one's spawn. Co-op places player two on a free tile
near that spawn after loading. Restart reuses the current map and player
count. A map validation or configuration error on Start Game appears in
the lobby.

[Game configuration](../game.properties) supplies player speed, the time
limit, and enemy speed for Red Mountain and custom layouts, including
desktop **Play Test**. Enemy IDs 1–5 follow the `E` spawns from left to
right, then top to bottom. Each `enemy.<id>.path` lists zero-based
`col,row` coordinates for a Red Mountain enemy and begins at its spawn.
The shipped `enemy.chaseIds=4,5` gives the fourth and fifth enemies Chase
behavior. The other three follow their patrol routes. Desktop **Start Game**,
`make run`, and `make run-map MAP=config/maps/red-mountain.txt` all use
those routes for the shipped map.

`enemy.speed` is measured in tiles per second and defaults to `2.0`.
`powerUp.dropChance` controls the probability of an ordinary drop when
a Destructible Block is destroyed. The range is `0` to `1` and the
default is `0.30`. The last Destructible Block still drops a Remote
Detonator if one is needed.
