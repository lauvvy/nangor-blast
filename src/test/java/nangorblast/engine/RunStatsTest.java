package nangorblast.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import nangorblast.TestWorlds;
import nangorblast.core.EnemyDefeated;
import nangorblast.core.PlayerDamaged;
import nangorblast.core.Position;
import nangorblast.model.GameWorld;
import nangorblast.model.enemy.NormalEnemy;
import nangorblast.model.enemy.PatrolBehavior;
import org.junit.jupiter.api.Test;

class RunStatsTest {
    private static GameWorld worldWithTwoEnemies() {
        GameWorld world = TestWorlds.fromAscii("P....");
        for (int col = 3; col <= 4; col++) {
            Position at = new Position(col, 0);
            world.add(new NormalEnemy(at, new PatrolBehavior(List.of(at))));
        }
        return world;
    }

    @Test
    void countsDefeatedEnemiesAgainstTheTotalAtTheStart() {
        GameWorld world = worldWithTwoEnemies();
        RunStats stats = RunStats.listenTo(world);
        assertEquals("Defeated 0 of 2", stats.lines(world).get(0));

        world.bus().publish(new EnemyDefeated(new Position(3, 0), 100, false));
        assertEquals("Defeated 1 of 2", stats.lines(world).get(0));
    }

    @Test
    void countsLivesLostAndShowsTheTimeLeft() {
        GameWorld world = worldWithTwoEnemies();
        RunStats stats = RunStats.listenTo(world);

        world.bus().publish(new PlayerDamaged(0, 2));
        world.reduceTime(180);

        assertEquals("Lives lost 1   Time left 120 s", stats.lines(world).get(1));

        world.bus().publish(new PlayerDamaged(0, 1));
        assertEquals("Lives lost 2   Time left 120 s", stats.lines(world).get(1));
    }
}
