package nangorblast.mapio;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import nangorblast.core.Direction;
import nangorblast.core.InvalidMapException;
import nangorblast.core.MapRule;
import nangorblast.core.Position;
import nangorblast.model.Entity;
import nangorblast.model.Player;
import nangorblast.model.bomb.PumpedBomb;
import nangorblast.model.map.Tile;

/** Validates Red Mountain layouts before the loader creates a playable world (F00.3). */
public final class MapValidator {

    public static final int WIDTH = 14;
    public static final int HEIGHT = 10;
    private static final int PUMPED_RANGE = Math.min(Player.START_BLAST_RANGE + 2, PumpedBomb.MAX_RANGE);

    public void validate(List<String> rows) {
        validateLayout(normalizeRows(rows));
    }

    void validateLayout(List<String> rows) {
        checkStructure(rows);
        int width = rows.getFirst().length();
        if (width != WIDTH || rows.size() != HEIGHT) {
            throw new InvalidMapException(MapRule.SIZE,
                    "expected " + WIDTH + " x " + HEIGHT + " tiles, got " + width + " x " + rows.size());
        }
        char[][] layout = rows.stream().map(String::toCharArray).toArray(char[][]::new);
        checkCount(layout, 'E', 5, "Normal Enemy spawns");
        checkCount(layout, 'B', 1, "Boss spawn");
        checkCount(layout, 'X', 1, "exit");

        Position start = positionsOf(layout, 'P').getFirst();
        Position boss = positionsOf(layout, 'B').getFirst();
        Position exit = positionsOf(layout, 'X').getFirst();
        checkReachable(layout, start, boss, exit);
        checkCompletable(layout, start, exit);
    }

    static void checkStructure(List<String> rows) {
        int width = rows.getFirst().length();
        if (width == 0) {
            throw new InvalidMapException(MapRule.SIZE, "Map must have a nonempty first row");
        }
        int players = 0;
        for (int row = 0; row < rows.size(); row++) {
            String line = rows.get(row);
            if (line.length() != width) {
                throw new InvalidMapException(MapRule.SIZE, "Map row " + (row + 1) + " has width " + line.length()
                        + "; expected " + width + " (rectangular map required)");
            }
            for (int col = 0; col < width; col++) {
                char symbol = line.charAt(col);
                String context = "Map row " + (row + 1) + ", column " + (col + 1);
                if (!EntityFactory.supports(symbol)) {
                    throw new InvalidMapException(MapRule.FORMAT,
                            context + ": unknown character " + EntityFactory.describe(symbol));
                }
                if (symbol == 'P' && ++players > 1) {
                    throw new InvalidMapException(MapRule.COUNTS, context + ": expected exactly one P player spawn");
                }
            }
        }
        if (players == 0) {
            throw new InvalidMapException(MapRule.COUNTS, "Map must contain exactly one P player spawn; found none");
        }
    }

    /** The text cannot overlap symbols. Check actual placements before the factory publishes them. */
    static void checkSpawns(List<String> rows, List<Tile> terrain, Map<Position, Entity> spawns) {
        Set<Position> occupied = new HashSet<>();
        for (Entity entity : spawns.values()) {
            if (!occupied.add(entity.position())) {
                throw new InvalidMapException(MapRule.SPAWN_OVERLAP, "multiple spawns at " + describe(entity.position()));
            }
        }
        int width = rows.getFirst().length();
        for (Map.Entry<Position, Entity> spawn : spawns.entrySet()) {
            Entity entity = spawn.getValue();
            Position at = entity.position();
            if (!inBounds(at, width, rows.size())
                    || isBlock(rows.get(at.row()).charAt(at.col()))
                    || !terrain.get(at.row() * width + at.col()).isWalkable()) {
                throw new InvalidMapException(MapRule.SPAWN_ON_WALKABLE,
                        entity.kind() + " requires walkable terrain at " + describe(at));
            }
            if (!entity.isActive() || !spawn.getKey().equals(at)) {
                throw new InvalidMapException(entity.kind() + " must remain active at its designated spawn at "
                        + describe(spawn.getKey()));
            }
        }
    }

    private static void checkCount(char[][] layout, char symbol, int expected, String label) {
        int count = positionsOf(layout, symbol).size();
        if (count != expected) {
            throw new InvalidMapException(MapRule.COUNTS,
                    "expected " + expected + " " + label + " (" + symbol + "), got " + count);
        }
    }

    private static void checkReachable(char[][] layout, Position start, Position boss, Position exit) {
        Set<Position> connected = flood(layout, start, symbol -> symbol != '#');
        if (!connected.contains(boss)) {
            throw new InvalidMapException(MapRule.REACHABLE, "no route to the Boss area at " + describe(boss));
        }
        if (!connected.contains(exit)) {
            throw new InvalidMapException(MapRule.REACHABLE, "no route to the exit at " + describe(exit));
        }
    }

    /**
     * Finds successive opportunities to clear blocks and defeat enemies with starting bombs.
     * An attack needs a reachable placement and a retreat outside its flames. Lava can be
     * crossed between eruptions. This checks layout feasibility, independent of live AI.
     */
    private static void checkCompletable(char[][] layout, Position start, Position exit) {
        while (true) {
            Set<Position> reachable = flood(layout, start, MapValidator::canStand);
            List<Position> enemies = positionsOf(layout, 'E');
            enemies.addAll(positionsOf(layout, 'B'));
            if (enemies.isEmpty() && reachable.contains(exit)) {
                return;
            }
            Set<Position> cleared = new HashSet<>();
            for (Position origin : reachable) {
                collectClearable(layout, reachable, origin, Player.START_BLAST_RANGE, false, cleared);
                collectClearable(layout, reachable, origin, PUMPED_RANGE, true, cleared);
            }
            if (cleared.isEmpty()) {
                String objective = enemies.isEmpty() ? "reach the exit at " + describe(exit)
                        : "defeat the remaining enemies at " + enemies.stream().map(MapValidator::describe).toList();
                throw new InvalidMapException(MapRule.COMPLETABLE,
                        "no route with a safe bomb retreat to " + objective);
            }
            // Clearing is monotonic. Each pass permanently removes at least one obstacle or hostile.
            for (Position position : cleared) {
                layout[position.row()][position.col()] = '.';
            }
        }
    }

    private static void collectClearable(char[][] layout, Set<Position> reachable, Position origin,
            int range, boolean pumped, Set<Position> cleared) {
        Set<Position> flames = new HashSet<>();
        List<Position> hits = new ArrayList<>();
        flames.add(origin);
        for (Direction direction : Direction.values()) {
            Position next = origin;
            for (int step = 0; step < range; step++) {
                next = next.translate(direction);
                if (!inBounds(next, WIDTH, HEIGHT)) {
                    break;
                }
                char symbol = at(layout, next);
                if (isBlock(symbol)) {
                    if (symbol == 'D' || (pumped && symbol == 'R')) {
                        hits.add(next);
                    }
                    break;
                }
                flames.add(next);
                if (symbol == 'E' || symbol == 'B') {
                    hits.add(next);
                }
            }
        }
        if (!hits.isEmpty() && !flames.containsAll(reachable)) {
            cleared.addAll(hits);
        }
    }

    private static boolean canStand(char symbol) {
        return symbol == '.' || symbol == 'P' || symbol == 'X' || symbol == 'H' || isPowerUp(symbol);
    }

    /** F07.2: {@code + f s r h} are power-ups placed on walkable floor. */
    static boolean isPowerUp(char symbol) {
        return symbol == '+' || symbol == 'f' || symbol == 's' || symbol == 'r' || symbol == 'h';
    }

    private static boolean isBlock(char symbol) {
        return symbol == '#' || symbol == 'D' || symbol == 'R';
    }

    private static Set<Position> flood(char[][] layout, Position start, Predicate<Character> passable) {
        Set<Position> reached = new HashSet<>();
        ArrayDeque<Position> pending = new ArrayDeque<>();
        reached.add(start);
        pending.add(start);
        while (!pending.isEmpty()) {
            Position current = pending.removeFirst();
            for (Direction direction : Direction.values()) {
                Position next = current.translate(direction);
                if (inBounds(next, WIDTH, HEIGHT) && passable.test(at(layout, next)) && reached.add(next)) {
                    pending.addLast(next);
                }
            }
        }
        return reached;
    }

    private static List<Position> positionsOf(char[][] layout, char symbol) {
        List<Position> positions = new ArrayList<>();
        for (int row = 0; row < HEIGHT; row++) {
            for (int col = 0; col < WIDTH; col++) {
                if (layout[row][col] == symbol) {
                    positions.add(new Position(col, row));
                }
            }
        }
        return positions;
    }

    private static char at(char[][] layout, Position at) {
        return layout[at.row()][at.col()];
    }

    private static boolean inBounds(Position at, int width, int height) {
        return at.col() >= 0 && at.col() < width && at.row() >= 0 && at.row() < height;
    }

    private static String describe(Position position) {
        return "row " + (position.row() + 1) + ", column " + (position.col() + 1);
    }

    static List<String> normalizeRows(List<String> rows) {
        List<String> copy = new ArrayList<>(copyRows(rows));
        String first = copy.getFirst();
        if (first.startsWith("\uFEFF")) {
            copy.set(0, first.substring(1));
        }
        return List.copyOf(copy);
    }

    static List<String> copyRows(List<String> rows) {
        if (rows == null || rows.isEmpty()) {
            throw new InvalidMapException(MapRule.SIZE, "Map must contain at least one row");
        }
        List<String> copy = new ArrayList<>(rows.size());
        for (int row = 0; row < rows.size(); row++) {
            String line = rows.get(row);
            if (line == null) {
                throw new InvalidMapException(MapRule.FORMAT, "Map row " + (row + 1) + " is null");
            }
            copy.add(line);
        }
        return List.copyOf(copy);
    }
}
