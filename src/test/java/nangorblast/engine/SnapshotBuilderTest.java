package nangorblast.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Set;
import nangorblast.TestWorlds;
import nangorblast.core.BombType;
import nangorblast.core.Direction;
import nangorblast.core.EntityKind;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.model.GameWorld;
import nangorblast.model.Player;
import nangorblast.model.boss.BossAttackState;
import nangorblast.model.boss.Hades;
import nangorblast.model.enemy.NormalEnemy;
import nangorblast.model.enemy.PatrolBehavior;
import nangorblast.model.map.LavaTile;
import nangorblast.view.WorldSnapshot;
import nangorblast.view.WorldSnapshot.BossAttackType;
import org.junit.jupiter.api.Test;

class SnapshotBuilderTest {

    @Test
    void publishesMovementIntervalsWithoutChangingLogicalTilePositions() {
        GameWorld world = TestWorlds.fromAscii("P.X");
        Position spawn = new Position(1, 0);
        world.add(new NormalEnemy(spawn, new PatrolBehavior(List.of(spawn))));
        var sprites = SnapshotBuilder.build(world).sprites();
        assertEquals((float) (1 / world.player().speed()), sprites.getFirst().stepSeconds());
        var enemy = sprites.stream().filter(sprite -> sprite.kind() == EntityKind.NORMAL_ENEMY)
                .findFirst().orElseThrow();
        assertEquals(.5f, enemy.stepSeconds());
        assertEquals(spawn, enemy.position());
        assertEquals(0f, sprites.stream().filter(sprite -> sprite.kind() == EntityKind.EXIT_LOCKED)
                .findFirst().orElseThrow().stepSeconds());
    }

    @Test
    void copiesEntitiesHudAndWarnings() {
        GameWorld world = TestWorlds.fromAscii("P.X");
        world.addScore(100);
        world.reduceTime(0.4);
        world.setWarnings(this, Set.of(new Position(1, 0)));

        WorldSnapshot snapshot = SnapshotBuilder.build(world);

        assertEquals(3, snapshot.width());
        assertEquals(2, snapshot.sprites().size());
        assertEquals(EntityKind.EXIT_LOCKED, snapshot.sprites().get(1).kind());
        assertEquals(new WorldSnapshot.Hud(Player.START_LIVES, 100, 300, BombType.NORMAL, false), snapshot.hud());
        assertEquals(Set.of(new Position(1, 0)), snapshot.warnings());
        assertEquals(GameState.PLAYING, snapshot.state());
    }

    @Test
    void snapshotDoesNotChangeWithTheWorld() {
        GameWorld world = TestWorlds.fromAscii("P.X");
        WorldSnapshot snapshot = SnapshotBuilder.build(world);

        world.player().moveTo(new Position(1, 0));

        assertEquals(new Position(0, 0), snapshot.sprites().get(0).position());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.sprites().clear());
    }

    @Test
    void keepsBossWarningsOnLavaTilesAndDoesNotMarkLavaOnlyWarningsAsBossAttacks() {
        GameWorld world = TestWorlds.fromAscii("P..X");
        Position shared = new Position(1, 0);
        Position lavaOnly = new Position(2, 0);
        Hades boss = new Hades(new Position(3, 0));
        world.setWarnings(boss, Set.of(shared));
        world.setWarnings(new LavaTile(shared), Set.of(shared));
        world.setWarnings(new LavaTile(lavaOnly), Set.of(lavaOnly));

        WorldSnapshot snapshot = SnapshotBuilder.build(world);
        assertEquals(Set.of(shared, lavaOnly), snapshot.warnings());
        assertEquals(Set.of(shared), snapshot.bossWarnings());

        world.clearWarnings(boss);
        assertEquals(Set.of(shared), snapshot.withPanel(null).bossWarnings());
        assertEquals(Set.of(), SnapshotBuilder.build(world).bossWarnings());
    }

    @Test
    void publishesEachBossAttackAndItsActualTilesThroughTheActivePhase() {
        GameWorld world = TestWorlds.fromAscii("P..X");
        Hades boss = new Hades(new Position(2, 0));
        world.add(boss);
        boss.face(Direction.LEFT);
        var tile = new Position(1, 0);
        var types = List.of(BossAttackType.HEAVY_PUNCH, BossAttackType.SPIN,
                BossAttackType.BEAM, BossAttackType.GROUND_SLAM);
        for (int index = 0; index < types.size(); index++) {
            var pattern = boss.patterns().get(index);
            boss.startWarning(pattern, Set.of(tile));
            boss.advance(.25);
            var warned = SnapshotBuilder.build(world).withPanel(null).bosses().get(boss.id());
            assertEquals(types.get(index), warned.attack());
            assertEquals(BossAttackState.WARNING, warned.state());
            assertEquals(Direction.LEFT, warned.facing());
            assertEquals(.75f, warned.remaining());

            boss.startActive(.80);
            boss.advance(.20);
            var active = SnapshotBuilder.build(world).bosses().get(boss.id());
            assertEquals(BossAttackState.ACTIVE, active.state());
            assertEquals(.80f, active.duration());
            assertEquals(.60f, active.remaining(), .0001f);
            assertEquals(Set.of(tile), active.tiles());
            boss.startCooldown();
            var cooling = SnapshotBuilder.build(world).bosses().get(boss.id());
            assertEquals(pattern.grantsVulnerability(), cooling.vulnerable());
            assertEquals(Set.of(), cooling.tiles());
            assertEquals(Set.of(tile), active.tiles());
        }
    }
}
