package nangorblast.engine.bomb;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import nangorblast.TestWorlds;
import nangorblast.core.EnemyDefeated;
import nangorblast.core.GameEnded;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.engine.WinLoseSystem;
import nangorblast.engine.enemy.EnemySystem;
import nangorblast.model.Damage;
import nangorblast.model.DamageSource;
import nangorblast.model.GameWorld;
import nangorblast.model.boss.Boss;
import nangorblast.model.enemy.NormalEnemy;
import nangorblast.model.enemy.PatrolBehavior;
import org.junit.jupiter.api.Test;

class ScoreSystemTest {

    private static final double DT = 0.05;

    private static GameWorld world(String... rows) {
        GameWorld world = TestWorlds.fromAscii(Map.of(), rows);
        ScoreSystem.attachTo(world);
        return world;
    }

    @Test
    void normalEnemyDefeatedByTheRealEnemySystemGives100() {
        GameWorld world = world("P...");
        Position at = new Position(3, 0);
        NormalEnemy enemy = new NormalEnemy(at, new PatrolBehavior(List.of(at)));
        world.add(enemy);
        assertTrue(enemy.takeDamage(new Damage(1, Damage.newActivationId(), DamageSource.EXPLOSION)));
        new EnemySystem().update(world, DT);
        new EnemySystem().update(world, DT);
        assertEquals(100, world.score());
    }

    @Test
    void hadesGives500AndPointsAddUp() {
        GameWorld world = world("P.");
        world.bus().publish(new EnemyDefeated(new Position(1, 0), NormalEnemy.SCORE_VALUE, false));
        world.bus().publish(new EnemyDefeated(new Position(1, 0), Boss.SCORE_VALUE, true));
        assertEquals(100, NormalEnemy.SCORE_VALUE);
        assertEquals(500, Boss.SCORE_VALUE);
        assertEquals(600, world.score());
    }

    @Test
    void winAdds100PerLifeAnd10PerSecondLeft() {
        GameWorld world = world("PX");
        world.addScore(600);
        world.reduceTime(300 - 87.4); // HUD shows 88 s
        world.player().moveTo(new Position(1, 0));
        new WinLoseSystem().update(world, DT);

        assertEquals(GameState.WIN, world.state());
        assertEquals(600 + 3 * 100 + 88 * 10, world.score());
    }

    @Test
    void loseAddsNoBonus() {
        GameWorld world = world("P.");
        world.addScore(300);
        world.reduceTime(300);
        new WinLoseSystem().update(world, DT);

        assertEquals(GameState.LOSE, world.state());
        assertEquals(300, world.score());
        world.bus().publish(new GameEnded(GameState.LOSE, 2, 50));
        assertEquals(300, world.score());
    }

    @Test
    void aNewWorldStartsAtZero() {
        GameWorld first = world("P.");
        first.bus().publish(new EnemyDefeated(new Position(1, 0), 100, false));
        GameWorld restarted = world("P.");
        assertEquals(100, first.score());
        assertEquals(0, restarted.score());
    }
}
