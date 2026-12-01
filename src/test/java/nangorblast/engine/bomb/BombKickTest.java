package nangorblast.engine.bomb;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import nangorblast.TestWorlds;
import nangorblast.core.Direction;
import nangorblast.core.EntityKind;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.engine.PlayerSystem;
import nangorblast.input.Action;
import nangorblast.input.Command;
import nangorblast.model.Entity;
import nangorblast.model.GameWorld;
import nangorblast.model.Hostile;
import nangorblast.model.block.DestructibleBlock;
import nangorblast.model.bomb.Bomb;
import nangorblast.model.bomb.NormalBomb;
import nangorblast.model.explosion.Explosion;
import nangorblast.model.powerup.PowerUp;
import nangorblast.model.powerup.PowerUpType;
import org.junit.jupiter.api.Test;

/** X-02 completion criteria for bonus B02. */
class BombKickTest {

    private static final double DT = 0.05;

    /** Stand-in for a Normal Enemy that does not block bombs by itself. */
    static final class Foe extends Entity implements Hostile {
        Foe(Position position) {
            super(position);
        }

        @Override
        public EntityKind kind() {
            return EntityKind.NORMAL_ENEMY;
        }
    }

    private final PlayerSystem players = new PlayerSystem();
    private final BombSystem bombs = new BombSystem();
    private final ExplosionSystem explosions = new ExplosionSystem();

    private static GameWorld world(String... rows) {
        return TestWorlds.fromAscii(Map.of('D', DestructibleBlock::new, 'E', Foe::new), rows);
    }

    private void command(GameWorld world, Action action) {
        players.handle(world, new Command(0, action));
        bombs.handle(world, new Command(0, action));
    }

    private void tick(GameWorld world) {
        players.update(world, DT);
        bombs.update(world, DT);
        explosions.update(world, DT);
        world.removeInactive();
    }

    /** A Normal Bomb of the player at {@code col}, row 0, with the player facing right next to it. */
    private static Bomb bombRightOfPlayer(GameWorld world, int col) {
        Bomb bomb = new NormalBomb(new Position(col, 0), world.player());
        world.add(bomb);
        world.player().bombPlaced();
        world.player().face(Direction.RIGHT);
        return bomb;
    }

    @Test
    void kickedBombSlidesUntilABlockWithItsFuseStillRunning() {
        GameWorld world = world("P......D");
        Bomb bomb = bombRightOfPlayer(world, 1);

        command(world, Action.KICK);
        tick(world); // 0.05 s at 8 tiles per second: not a whole tile yet
        assertTrue(bomb.isSliding());
        for (int i = 0; i < 20; i++) {
            tick(world);
        }
        assertEquals(new Position(6, 0), bomb.position(), "stops on the tile before the block");
        assertFalse(bomb.isSliding());
        assertEquals(3.0 - 21 * DT, bomb.fuseTime(), 1e-9);
        assertTrue(world.firstAt(new Position(7, 0), DestructibleBlock.class).isPresent());
    }

    @Test
    void kickedBombExplodesWhereItStoppedWhenTheFuseEnds() {
        GameWorld world = world("P......D");
        Bomb bomb = bombRightOfPlayer(world, 1);
        command(world, Action.KICK);
        for (int i = 0; i < 59; i++) {
            tick(world);
        }
        assertTrue(bomb.isActive());
        tick(world); // t = 3.0 s
        assertFalse(bomb.isActive());
        Explosion center = world.entities(Explosion.class).stream().filter(Explosion::isCenter)
                .findFirst().orElseThrow();
        assertEquals(new Position(6, 0), center.position());
        assertTrue(world.entities(DestructibleBlock.class).isEmpty(), "the block beside it is destroyed");
    }

    @Test
    void stopsAtTheMapEdge() {
        GameWorld world = world("P....");
        Bomb bomb = bombRightOfPlayer(world, 1);
        command(world, Action.KICK);
        for (int i = 0; i < 20; i++) {
            tick(world);
        }
        assertEquals(new Position(4, 0), bomb.position());
        assertFalse(bomb.isSliding());
    }

    @Test
    void stopsBeforeAnotherBombAnEnemyAndAPlayer() {
        GameWorld withBomb = world("P.....");
        Bomb kicked = bombRightOfPlayer(withBomb, 1);
        Bomb resting = new NormalBomb(new Position(4, 0), withBomb.player());
        withBomb.add(resting);
        command(withBomb, Action.KICK);
        for (int i = 0; i < 20; i++) {
            tick(withBomb);
        }
        assertEquals(new Position(3, 0), kicked.position());
        assertEquals(new Position(4, 0), resting.position(), "the other bomb does not move");

        GameWorld withEnemy = world("P...E.");
        Bomb towardEnemy = bombRightOfPlayer(withEnemy, 1);
        command(withEnemy, Action.KICK);
        for (int i = 0; i < 20; i++) {
            tick(withEnemy);
        }
        assertEquals(new Position(3, 0), towardEnemy.position());

        GameWorld towardPlayer = world(".....P");
        Bomb back = new NormalBomb(new Position(1, 0), towardPlayer.player());
        towardPlayer.add(back);
        back.kick(Direction.RIGHT);
        for (int i = 0; i < 20; i++) {
            tick(towardPlayer);
        }
        assertEquals(new Position(4, 0), back.position());
    }

    @Test
    void slidesOverAPowerUpWithoutTakingIt() {
        GameWorld world = world("P.....");
        Bomb bomb = bombRightOfPlayer(world, 1);
        PowerUp powerUp = new PowerUp(new Position(3, 0), PowerUpType.HEART);
        world.add(powerUp);
        command(world, Action.KICK);
        for (int i = 0; i < 20; i++) {
            tick(world);
        }
        assertEquals(new Position(5, 0), bomb.position());
        assertTrue(powerUp.isActive());
    }

    @Test
    void placeStepAwayTurnAndKickWithTheRealHandlers() {
        GameWorld world = world("P.....");
        command(world, Action.MOVE_RIGHT);           // (1,0)
        tick(world);
        command(world, Action.PLACE_BOMB);
        for (int i = 0; i < 5; i++) {
            tick(world);
        }
        command(world, Action.MOVE_LEFT);            // back to (0,0), facing left
        for (int i = 0; i < 5; i++) {
            tick(world);
        }
        command(world, Action.MOVE_RIGHT);           // blocked by the bomb: turns right, stays
        assertEquals(new Position(0, 0), world.player().position());
        assertEquals(Direction.RIGHT, world.player().direction());

        command(world, Action.KICK);
        for (int i = 0; i < 20; i++) {
            tick(world);
        }
        assertEquals(new Position(5, 0), world.entities(Bomb.class).get(0).position());
    }

    @Test
    void kickDoesNothingWithNoBombInFrontOrOutsidePlay() {
        GameWorld world = world("P.....");
        world.player().face(Direction.RIGHT);
        command(world, Action.KICK); // nothing in front
        tick(world);

        Bomb bomb = bombRightOfPlayer(world, 1);
        world.player().face(Direction.DOWN);
        command(world, Action.KICK); // facing away
        assertFalse(bomb.isSliding());

        world.player().face(Direction.RIGHT);
        world.setState(GameState.PAUSED);
        command(world, Action.KICK);
        assertFalse(bomb.isSliding());
        bombs.update(world, 0); // paused loop does not run systems, but nothing moved anyway
        assertEquals(new Position(1, 0), bomb.position());
    }
}
