package nangorblast.engine.bomb;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import nangorblast.TestWorlds;
import nangorblast.core.Position;
import nangorblast.model.GameWorld;
import nangorblast.model.Player;
import nangorblast.model.block.DestructibleBlock;
import nangorblast.model.bomb.Bomb;
import nangorblast.model.bomb.NormalBomb;
import nangorblast.model.bomb.PumpedBomb;
import nangorblast.model.bomb.RemoteBomb;
import nangorblast.model.explosion.Explosion;
import org.junit.jupiter.api.Test;

/** B-06 completion criteria for F02.3.7 and F03.2.6. */
class ChainReactionTest {

    private static final double DT = 0.05;

    /** Puts a bomb on every tile without a block, cycling Normal, Pumped, and Remote. */
    private static List<Bomb> fillWithBombs(GameWorld world) {
        Player owner = world.player();
        List<Function<Position, Bomb>> kinds = List.of(
                p -> new NormalBomb(p, owner), p -> new PumpedBomb(p, owner), p -> new RemoteBomb(p, owner));
        List<Bomb> bombs = new ArrayList<>();
        for (int row = 0; row < world.height(); row++) {
            for (int col = 0; col < world.width(); col++) {
                Position tile = new Position(col, row);
                if (!world.isBlockedFor(owner, tile) || tile.equals(owner.position())) {
                    Bomb bomb = kinds.get(bombs.size() % kinds.size()).apply(tile);
                    world.add(bomb);
                    bombs.add(bomb);
                }
            }
        }
        return bombs;
    }

    private static void assertEachBombExplodedOnce(GameWorld world, List<Bomb> bombs) {
        assertTrue(world.entities(Bomb.class).isEmpty(), "every bomb must be gone after one update");
        Map<Position, Long> centers = world.entities(Explosion.class).stream()
                .filter(Explosion::isCenter)
                .collect(Collectors.groupingBy(Explosion::position, Collectors.counting()));
        assertEquals(bombs.size(), centers.size());
        for (Bomb bomb : bombs) {
            assertEquals(1L, centers.get(bomb.position()), "bomb at " + bomb.position());
        }
    }

    @Test
    void everyWalkableTileHoldingABombFinishesInOnePassAndEachExplodesOnce() {
        GameWorld world = TestWorlds.fromAscii(Map.of('D', DestructibleBlock::new),
                "P.....D",
                ".#.#.#.",
                "...D...",
                ".#.#.#.",
                "D......");
        List<Bomb> bombs = fillWithBombs(world);
        bombs.get(bombs.size() - 1).trigger(); // set off the last one; the rest follow by chain

        new ExplosionSystem().update(world, DT);

        assertEachBombExplodedOnce(world, bombs);
    }

    @Test
    void aLargeFullMapStaysBounded() {
        String[] rows = new String[21];
        for (int row = 0; row < rows.length; row++) {
            StringBuilder line = new StringBuilder();
            for (int col = 0; col < 21; col++) {
                line.append(row == 0 && col == 0 ? 'P' : (row % 2 == 1 && col % 2 == 1 ? '#' : '.'));
            }
            rows[row] = line.toString();
        }
        GameWorld world = TestWorlds.fromAscii(rows);
        List<Bomb> bombs = fillWithBombs(world);
        bombs.get(0).trigger();

        assertTimeout(Duration.ofSeconds(5), () -> new ExplosionSystem().update(world, DT));

        assertEachBombExplodedOnce(world, bombs);
    }
}
