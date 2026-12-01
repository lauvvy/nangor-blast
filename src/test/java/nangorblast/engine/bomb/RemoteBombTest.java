package nangorblast.engine.bomb;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.stream.Collectors;
import nangorblast.TestWorlds;
import nangorblast.core.BombType;
import nangorblast.core.InvalidActionException;
import nangorblast.core.Position;
import nangorblast.engine.PlayerSystem;
import nangorblast.input.Action;
import nangorblast.input.Command;
import nangorblast.model.GameWorld;
import nangorblast.model.bomb.Bomb;
import nangorblast.model.bomb.NormalBomb;
import nangorblast.model.bomb.RemoteBomb;
import nangorblast.model.explosion.Explosion;
import org.junit.jupiter.api.Test;

/** B-05 completion criteria for F02.2.3 and F02.3.3, through the real systems. */
class RemoteBombTest {

    private static final double DT = 0.05;

    private final PlayerSystem players = new PlayerSystem();
    private final BombSystem bombs = new BombSystem();
    private final ExplosionSystem explosions = new ExplosionSystem();

    private void command(GameWorld world, Action action) {
        players.handle(world, new Command(0, action));
        bombs.handle(world, new Command(0, action));
    }

    private void tick(GameWorld world, double dt) {
        bombs.update(world, dt);
        explosions.update(world, dt);
    }

    private static Set<Position> centers(GameWorld world) {
        return world.entities(Explosion.class).stream().filter(Explosion::isCenter)
                .map(Explosion::position).collect(Collectors.toSet());
    }

    @Test
    void remoteBombIsRefusedBeforeTheRemoteDetonator() {
        GameWorld world = TestWorlds.fromAscii("P....");
        assertThrows(InvalidActionException.class, () -> world.player().selectBomb(BombType.REMOTE));

        command(world, Action.SELECT_REMOTE);
        command(world, Action.PLACE_BOMB);
        assertInstanceOf(NormalBomb.class, world.entities(Bomb.class).get(0));

        assertEquals(BombType.NORMAL, world.player().selectedBomb());

        world.player().unlockRemote();
        command(world, Action.SELECT_REMOTE);
        assertEquals(BombType.REMOTE, world.player().selectedBomb());
    }

    @Test
    void remoteBombHasNoFuse() {
        GameWorld world = TestWorlds.fromAscii("P....");
        world.player().unlockRemote();
        command(world, Action.SELECT_REMOTE);
        command(world, Action.PLACE_BOMB);
        RemoteBomb bomb = (RemoteBomb) world.entities(Bomb.class).get(0);

        for (int i = 0; i < 10_000; i++) {
            tick(world, DT); // 500 seconds
        }
        assertTrue(bomb.isActive());
        assertFalse(bomb.isDue());
        assertTrue(world.entities(Explosion.class).isEmpty());
    }

    @Test
    void detonateExplodesEveryRemoteBombOfThePlayerAndNothingElse() {
        GameWorld world = TestWorlds.fromAscii(
                "P.......",
                "########",
                "........");
        world.player().unlockRemote();
        world.player().increaseBombCapacity();
        world.player().increaseBombCapacity();
        command(world, Action.SELECT_REMOTE);
        command(world, Action.PLACE_BOMB);
        world.player().moveTo(new Position(3, 0));
        command(world, Action.PLACE_BOMB);
        world.player().moveTo(new Position(6, 0));
        command(world, Action.SELECT_NORMAL);
        command(world, Action.PLACE_BOMB);
        NormalBomb normal = (NormalBomb) world.firstAt(new Position(6, 0), Bomb.class).orElseThrow();
        world.player().moveTo(new Position(7, 0));

        command(world, Action.DETONATE);
        tick(world, DT);

        assertEquals(Set.of(new Position(0, 0), new Position(3, 0)), centers(world));
        assertTrue(normal.isActive(), "detonate must not set off a Normal Bomb");
        assertFalse(normal.isDue());
    }

    @Test
    void detonateWithNoActiveRemoteBombFailsSafely() {
        GameWorld world = TestWorlds.fromAscii("P....");
        assertDoesNotThrow(() -> command(world, Action.DETONATE));
        tick(world, DT);
        assertTrue(world.entities(Explosion.class).isEmpty());
        assertEquals(0, world.player().activeBombs());

        world.player().unlockRemote();
        command(world, Action.SELECT_REMOTE);
        command(world, Action.PLACE_BOMB);
        world.player().moveTo(new Position(4, 0));
        command(world, Action.DETONATE);
        tick(world, DT);
        tick(world, 0.5);
        assertEquals(0, world.player().activeBombs());

        // The bomb is gone; detonating again does nothing.
        world.removeInactive();
        assertDoesNotThrow(() -> command(world, Action.DETONATE));
        tick(world, DT);
        assertTrue(world.entities(Explosion.class).isEmpty());
        assertEquals(0, world.player().activeBombs());
    }
}
