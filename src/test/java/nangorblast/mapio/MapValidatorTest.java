package nangorblast.mapio;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import nangorblast.core.InvalidMapException;
import nangorblast.core.MapRule;
import nangorblast.core.Position;
import nangorblast.model.Entity;
import nangorblast.model.GameWorld;
import nangorblast.model.Player;
import nangorblast.model.boss.Hades;
import nangorblast.model.enemy.NormalEnemy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class MapValidatorTest {

    private final MapValidator validator = new MapValidator();

    @TempDir
    Path temporary;

    @Test
    void acceptsTheShippedRedMountainLayout() throws IOException {
        List<String> rows = Files.readAllLines(Path.of("config", "maps", "red-mountain.txt"));
        assertDoesNotThrow(() -> validator.validate(rows));
    }

    @Test
    void requiresFourteenColumnsAndTenRows() {
        List<String> rows = MapFixtures.openLayout("P.X.B");
        assertRule(MapRule.SIZE, rows.subList(0, 9), "14 x 9");
        assertRule(MapRule.SIZE, rows.stream().map(row -> row.substring(0, 13)).toList(), "13 x 10");
    }

    @ParameterizedTest
    @MethodSource("invalidCounts")
    void requiresEachSpawnAndExitCount(int col, int row, char symbol, String detail) {
        List<String> layout = MapFixtures.openLayout("P.X.B");
        set(layout, col, row, symbol);
        assertRule(MapRule.COUNTS, layout, detail);
    }

    static Stream<Arguments> invalidCounts() {
        return Stream.of(
                arguments(0, 0, '.', "exactly one P"),
                arguments(1, 0, 'P', "exactly one P"),
                arguments(2, 2, '.', "expected 5 Normal Enemy spawns (E), got 4"),
                arguments(1, 2, 'E', "expected 5 Normal Enemy spawns (E), got 6"),
                arguments(4, 0, '.', "expected 1 Boss spawn (B), got 0"),
                arguments(5, 0, 'B', "expected 1 Boss spawn (B), got 2"),
                arguments(2, 0, '.', "expected 1 exit (X), got 0"),
                arguments(3, 0, 'X', "expected 1 exit (X), got 2"));
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 4})
    void rejectsAnExitOrBossAreaSealedByWalls(int col) {
        List<String> layout = MapFixtures.openLayout("P.X.B");
        set(layout, col - 1, 0, '#');
        set(layout, col + 1, 0, '#');
        set(layout, col, 1, '#');
        assertRule(MapRule.REACHABLE, layout, col == 2 ? "exit" : "Boss area");
    }

    @Test
    void findsARouteThatRequiresClearingReinforcedAndDestructibleBlocksAndCrossingLava() {
        List<String> layout = MapFixtures.openLayout("P.....E...B.X");
        // The remaining four enemy spawns must all be on the far side of the barriers.
        layout.set(2, ".........EEEE.");
        for (int row = 0; row < 10; row++) {
            set(layout, 3, row, row == 3 ? 'R' : '#');
            set(layout, 5, row, row == 3 ? 'D' : '#');
            set(layout, 8, row, row == 3 ? 'H' : '#');
        }
        assertDoesNotThrow(() -> validator.validate(layout));
    }

    @Test
    void rejectsADeadEndWithoutABombRetreatEvenThoughTheExitHasATopologicalRoute() {
        List<String> layout = MapFixtures.openLayout("PDX.B");
        set(layout, 0, 1, '#');
        assertRule(MapRule.COMPLETABLE, layout, "safe bomb retreat");
    }

    @Test
    void rejectsAnIsolatedEnemyEvenWhenTheBossAndExitAreReachable() {
        List<String> layout = MapFixtures.openLayout("P.X.B");
        set(layout, 1, 2, '#');
        set(layout, 3, 2, '#');
        set(layout, 2, 1, '#');
        set(layout, 2, 3, '#');
        assertRule(MapRule.COMPLETABLE, layout, "row 3, column 3");
    }

    @ParameterizedTest
    @MethodSource("invalidPlacements")
    void validatesTheFinalSpawnTilesBeforePublishingAnyFactoryResults(Position shifted, MapRule rule) {
        Position playerSpawn = new Position(0, 0);
        GameWorld world = new GameWorld("Bad placements", 4, 1, new Player(playerSpawn, 0, 4), 300, new Random(9));
        AtomicReference<NormalEnemy> first = new AtomicReference<>();
        EntityFactory factory = new EntityFactory(4, position -> {
            NormalEnemy enemy = MapFixtures.enemy(position);
            NormalEnemy previous = first.getAndSet(enemy);
            if (previous != null) {
                previous.moveTo(shifted);
            }
            return enemy;
        }, Hades::new, MapFixtures.TestLava::new);

        InvalidMapException error = assertThrows(InvalidMapException.class,
                () -> factory.populate(world, List.of("PEE#")));
        assertEquals(rule, error.rule());
        assertTrue(error.getMessage().contains("Bad placements"));
        assertEquals(List.of(world.player()), world.entities());
    }

    static Stream<Arguments> invalidPlacements() {
        return Stream.of(
                arguments(new Position(2, 0), MapRule.SPAWN_OVERLAP),
                arguments(new Position(3, 0), MapRule.SPAWN_ON_WALKABLE));
    }

    @Test
    void loadingAnInvalidFileReportsItsPathAndRuleBeforeCreatingAnyEntities() throws IOException {
        Path file = temporary.resolve("bad-count.txt");
        List<String> layout = new ArrayList<>(MapFixtures.openLayout("P.X.B"));
        set(layout, 2, 2, '.');
        Files.write(file, layout);
        EntityFactory factory = new EntityFactory(4, MapValidatorTest::unexpected,
                MapValidatorTest::unexpected, MapValidatorTest::unexpected);

        InvalidMapException error = assertThrows(InvalidMapException.class, () -> new MapLoader(factory, 300).load(file));
        assertEquals(MapRule.COUNTS, error.rule());
        assertTrue(error.getMessage().contains(file.toString()));
        assertTrue(error.getMessage().contains("expected 5 Normal Enemy spawns"));
    }

    private static Entity unexpected(Position position) {
        throw new AssertionError("Invalid map must fail before creating an entity at " + position);
    }

    private void assertRule(MapRule expected, List<String> layout, String detail) {
        InvalidMapException error = assertThrows(InvalidMapException.class, () -> validator.validate(layout));
        assertEquals(expected, error.rule());
        assertTrue(error.getMessage().contains(expected.name()));
        assertTrue(error.getMessage().contains(detail), error.getMessage());
    }

    private static void set(List<String> rows, int col, int row, char symbol) {
        char[] tiles = rows.get(row).toCharArray();
        tiles[col] = symbol;
        rows.set(row, new String(tiles));
    }
}
