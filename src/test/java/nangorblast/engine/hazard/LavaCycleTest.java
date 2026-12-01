package nangorblast.engine.hazard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import nangorblast.TestWorlds;
import nangorblast.app.GameFactory;
import nangorblast.core.EntityKind;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.engine.PlayerSystem;
import nangorblast.model.GameWorld;
import nangorblast.model.map.LavaState;
import nangorblast.model.map.LavaTile;
import org.junit.jupiter.api.Test;

/** M-03 completion criteria for F07.3.3. */
class LavaCycleTest {

    private static final double DT = 0.05;

    private final HazardSystem hazards = new HazardSystem();

    private static GameWorld world(String... rows) {
        return TestWorlds.fromAscii(Map.of('H', LavaTile::new), rows);
    }

    private void run(GameWorld world, double seconds) {
        int ticks = (int) Math.round(seconds / DT);
        for (int i = 0; i < ticks; i++) {
            hazards.update(world, DT);
        }
    }

    @Test
    void cyclesDormant3WarningOneEruptingOneThenDormantAgain() {
        GameWorld world = world("PH");
        LavaTile lava = world.entities(LavaTile.class).get(0);
        assertEquals(LavaState.DORMANT, lava.state());

        run(world, 2.95);
        assertEquals(LavaState.DORMANT, lava.state());
        run(world, 0.05);                           // t = 3.0
        assertEquals(LavaState.WARNING, lava.state());
        run(world, 0.95);
        assertEquals(LavaState.WARNING, lava.state());
        run(world, 0.05);                           // t = 4.0
        assertEquals(LavaState.ERUPTING, lava.state());
        run(world, 0.95);
        assertEquals(LavaState.ERUPTING, lava.state());
        run(world, 0.05);                           // t = 5.0
        assertEquals(LavaState.DORMANT, lava.state());
        run(world, 3.0);                            // t = 8.0: the next round
        assertEquals(LavaState.WARNING, lava.state());
    }

    @Test
    void kindFollowsTheStateForDrawing() {
        LavaTile lava = new LavaTile(new Position(0, 0));
        assertEquals(EntityKind.LAVA_DORMANT, lava.kind());
        lava.tick(3.0);
        assertEquals(EntityKind.LAVA_WARNING, lava.kind());
        lava.tick(1.0);
        assertEquals(EntityKind.LAVA_ERUPTING, lava.kind());
        assertTrue(lava.isWalkable());
    }

    @Test
    void aLongStepPassesThroughEveryStateItCovers() {
        LavaTile lava = new LavaTile(new Position(0, 0));
        lava.tick(4.5); // DORMANT 3 + WARNING 1 + 0.5 into ERUPTING
        assertEquals(LavaState.ERUPTING, lava.state());
        assertEquals(0.5, lava.elapsed(), 1e-9);
        lava.tick(5.0 * 10); // ten whole cycles later, same point of the cycle
        assertEquals(LavaState.ERUPTING, lava.state());
        assertThrows(IllegalArgumentException.class, () -> lava.tick(-0.1));
    }

    @Test
    void everyEruptionHasItsOwnActivation() {
        LavaTile lava = new LavaTile(new Position(0, 0));
        lava.tick(4.0);
        long first = lava.eruptionId();
        lava.tick(0.5);
        assertEquals(first, lava.eruptionId(), "same eruption, same activation");
        lava.tick(4.5);
        assertEquals(LavaState.ERUPTING, lava.state());
        assertNotEquals(first, lava.eruptionId());
    }

    @Test
    void allLavaTilesEruptTogether() {
        GameWorld world = world("PH.H", "H..H");
        run(world, 4.0);
        List<LavaTile> tiles = world.entities(LavaTile.class);
        assertEquals(4, tiles.size());
        assertTrue(tiles.stream().allMatch(t -> t.state() == LavaState.ERUPTING));
    }

    @Test
    void theCycleIsFrozenWhilePausedAndResumesWhereItStopped() {
        GameWorld world = world("PH");
        LavaTile lava = world.entities(LavaTile.class).get(0);
        run(world, 2.0);
        world.setState(GameState.PAUSED);
        run(world, 10.0);
        assertEquals(LavaState.DORMANT, lava.state());
        assertEquals(2.0, lava.elapsed(), 1e-9);
        world.setState(GameState.PLAYING);
        run(world, 1.0);
        assertEquals(LavaState.WARNING, lava.state());
    }

    @Test
    void lavaIsWalkableForPlayersAndEnemies() {
        GameWorld world = world("PH");
        assertFalse(world.isBlockedFor(world.player(), new Position(1, 0)));
        PlayerSystem players = new PlayerSystem();
        players.handle(world, new nangorblast.input.Command(0, nangorblast.input.Action.MOVE_RIGHT));
        assertEquals(new Position(1, 0), world.player().position());
    }

    @Test
    void theRunningGameHasRealLavaAndTheHazardSystem() {
        GameWorld world = GameFactory.newWorld();
        assertEquals(8, world.entities(LavaTile.class).size());
        assertEquals(8, world.map().lavaTiles().size());
        assertTrue(GameFactory.systems(new PlayerSystem()).stream().anyMatch(HazardSystem.class::isInstance));
        world.setState(GameState.PLAYING);
        run(world, 4.0);
        assertTrue(world.entities(LavaTile.class).stream().allMatch(t -> t.state() == LavaState.ERUPTING));
    }
}
