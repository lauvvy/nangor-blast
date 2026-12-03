package nangorblast.engine.bomb;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import nangorblast.core.BombType;
import nangorblast.core.EntityKind;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.model.Damage;
import nangorblast.model.DamageSource;
import nangorblast.model.Entity;
import nangorblast.model.GameWorld;
import nangorblast.model.Player;
import nangorblast.model.block.DestructibleBlock;
import nangorblast.model.bomb.NormalBomb;
import nangorblast.model.powerup.PowerUp;
import nangorblast.model.powerup.PowerUpType;
import org.junit.jupiter.api.Test;

class PowerUpSystemTest {

    private static final double DT = 0.05;

    /** Stand-in for a Normal Enemy: walks onto tiles but is not a player. */
    static final class Walker extends Entity {
        Walker(Position position) {
            super(position);
        }

        @Override
        public EntityKind kind() {
            return EntityKind.NORMAL_ENEMY;
        }
    }

    /** A random source whose roll is fixed, so a drop always or never happens. */
    static final class FixedRandom extends Random {
        private static final long serialVersionUID = 1L;
        private final double roll;
        private final int pick;

        FixedRandom(double roll, int pick) {
            this.roll = roll;
            this.pick = pick;
        }

        @Override
        public double nextDouble() {
            return roll;
        }

        @Override
        public int nextInt(int bound) {
            return pick;
        }
    }

    private final PowerUpSystem system = new PowerUpSystem();
    private final ExplosionSystem explosions = new ExplosionSystem();

    /** A 7 × 1 corridor, player at column 0. */
    private static GameWorld world(Random random) {
        return new GameWorld("test", 7, 1, new Player(new Position(0, 0), 0, 4.0), 300, random);
    }

    private void explodeAt(GameWorld world, Position position) {
        NormalBomb bomb = new NormalBomb(position, world.player());
        world.add(bomb);
        world.player().bombPlaced();
        bomb.trigger();
        explosions.update(world, DT);
    }

    @Test
    void aboutThirtyPercentOfBlocksDropOneOfEveryTypeWithSeededRandom() {
        GameWorld world = world(new Random(42));
        world.add(new DestructibleBlock(new Position(6, 0))); // keeps the Remote guarantee out of the way
        Position tile = new Position(3, 0);
        int drops = 0;
        Map<PowerUpType, Integer> byType = new EnumMap<>(PowerUpType.class);
        for (int i = 0; i < 10_000; i++) {
            Optional<PowerUp> drop = PowerUpSystem.dropFrom(world, tile);
            if (drop.isPresent()) {
                drops++;
                byType.merge(drop.get().type(), 1, Integer::sum);
                drop.get().deactivate();
                world.removeInactive();
            }
        }
        assertTrue(drops > 2_850 && drops < 3_150, "drops: " + drops);
        assertEquals(PowerUpType.values().length, byType.size());
        byType.values().forEach(n -> assertTrue(n > 450 && n < 750, "per type: " + byType));

        // The same seed gives the same drops.
        GameWorld again = world(new Random(42));
        again.add(new DestructibleBlock(new Position(6, 0)));
        GameWorld first = world(new Random(42));
        first.add(new DestructibleBlock(new Position(6, 0)));
        for (int i = 0; i < 50; i++) {
            assertEquals(PowerUpSystem.dropFrom(first, tile).map(PowerUp::type),
                    PowerUpSystem.dropFrom(again, tile).map(PowerUp::type));
        }
    }

    @Test
    void destroyedDestructibleBlockReleasesPowerUpOnWalkableTile() {
        GameWorld world = world(new FixedRandom(0.0, PowerUpType.FIRE_UP.ordinal()));
        Position block = new Position(2, 0);
        world.add(new DestructibleBlock(block));
        world.add(new DestructibleBlock(new Position(6, 0)));
        explodeAt(world, new Position(1, 0));

        PowerUp powerUp = world.firstAt(block, PowerUp.class).orElseThrow();
        assertEquals(PowerUpType.FIRE_UP, powerUp.type());
        assertEquals(EntityKind.POWER_UP_FIRE_UP, powerUp.kind());
        world.removeInactive();
        assertFalse(world.isBlockedFor(world.player(), block));
    }

    @Test
    void failedRollDropsNothing() {
        GameWorld world = world(new FixedRandom(PowerUpSystem.DROP_CHANCE, 0));
        world.add(new DestructibleBlock(new Position(2, 0)));
        world.add(new DestructibleBlock(new Position(6, 0)));
        explodeAt(world, new Position(1, 0));
        assertTrue(world.entities(PowerUp.class).isEmpty());
    }

    @Test
    void zeroDropChancePreventsAnOrdinaryDropEvenOnTheLowestRoll() {
        GameWorld world = world(new FixedRandom(0.0, PowerUpType.FIRE_UP.ordinal()));
        world.setPowerUpDropChance(0.0);

        Position block = new Position(2, 0);
        world.add(new DestructibleBlock(block));
        world.add(new DestructibleBlock(new Position(6, 0)));

        explodeAt(world, new Position(1, 0));

        assertTrue(world.firstAt(block, DestructibleBlock.class).isEmpty());
        assertTrue(world.entities(PowerUp.class).isEmpty());
    }

    @Test
    void fullDropChanceReleasesAPowerUpEvenOnAHighRoll() {
        GameWorld world = world(new FixedRandom(0.99, PowerUpType.FIRE_UP.ordinal()));
        world.setPowerUpDropChance(1.0);

        Position block = new Position(2, 0);
        world.add(new DestructibleBlock(block));
        world.add(new DestructibleBlock(new Position(6, 0)));

        explodeAt(world, new Position(1, 0));

        assertEquals(PowerUpType.FIRE_UP,
                world.firstAt(block, PowerUp.class).orElseThrow().type());
    }

    @Test
    void lastBlockGuaranteesRemoteDetonatorWhenNoneWasObtainable() {
        GameWorld world = world(new FixedRandom(0.99, 0));
        world.setPowerUpDropChance(0.0);
        Position block = new Position(2, 0);
        world.add(new DestructibleBlock(block));
        explodeAt(world, new Position(1, 0));
        assertEquals(PowerUpType.REMOTE_DETONATOR,
                world.firstAt(block, PowerUp.class).orElseThrow().type());
    }

    @Test
    void lastBlockDropsNothingExtraOnceRemoteIsObtainable() {
        GameWorld unlocked = world(new FixedRandom(0.99, 0));
        unlocked.player().unlockRemote();
        unlocked.add(new DestructibleBlock(new Position(2, 0)));
        explodeAt(unlocked, new Position(1, 0));
        assertTrue(unlocked.entities(PowerUp.class).isEmpty());

        GameWorld onMap = world(new FixedRandom(0.99, 0));
        onMap.add(new PowerUp(new Position(5, 0), PowerUpType.REMOTE_DETONATOR));
        onMap.add(new DestructibleBlock(new Position(2, 0)));
        explodeAt(onMap, new Position(1, 0));
        assertEquals(1, onMap.entities(PowerUp.class).size());
    }

    @Test
    void eachEffectStopsAtItsCap() {
        Player player = new Player(new Position(0, 0), 0, 4.0);
        for (int i = 0; i < 10; i++) {
            for (PowerUpType type : PowerUpType.values()) {
                new PowerUp(new Position(0, 0), type).applyTo(player);
            }
        }
        assertEquals(Player.MAX_BOMB_CAPACITY, player.bombCapacity());
        assertEquals(3, Player.MAX_BOMB_CAPACITY);
        assertEquals(5, player.blastRange());
        assertEquals(8.0, player.speed(), 1e-9); // base 4 + 100%
        assertEquals(5, player.lives());
        assertTrue(player.isRemoteUnlocked());
        player.selectBomb(BombType.REMOTE);
        assertEquals(BombType.REMOTE, player.selectedBomb());
    }

    @Test
    void eachEffectAddsOneStep() {
        Player player = new Player(new Position(0, 0), 0, 4.0);
        new PowerUp(new Position(0, 0), PowerUpType.BOMB_UP).applyTo(player);
        new PowerUp(new Position(0, 0), PowerUpType.FIRE_UP).applyTo(player);
        new PowerUp(new Position(0, 0), PowerUpType.SPEED_UP).applyTo(player);
        new PowerUp(new Position(0, 0), PowerUpType.HEART).applyTo(player);
        assertEquals(Player.START_BOMB_CAPACITY + 1, player.bombCapacity());
        assertEquals(Player.START_BLAST_RANGE + 1, player.blastRange());
        assertEquals(6.0, player.speed(), 1e-9); // +50% of base
        assertEquals(Player.START_LIVES + 1, player.lives());
    }

    @Test
    void onlyThePlayerCollectsAndThePowerUpLeavesTheMap() {
        GameWorld world = world(new Random(1));
        Position tile = new Position(3, 0);
        PowerUp powerUp = new PowerUp(tile, PowerUpType.BOMB_UP);
        world.add(powerUp);
        world.add(new Walker(tile));

        system.update(world, DT);
        assertTrue(powerUp.isActive(), "an enemy on the tile must not collect it");
        assertFalse(powerUp.blocksMovementOf(world.player()));

        world.player().moveTo(tile);
        system.update(world, DT);
        assertFalse(powerUp.isActive());
        assertEquals(Player.START_BOMB_CAPACITY + 1, world.player().bombCapacity());
        world.removeInactive();
        assertTrue(world.entities(PowerUp.class).isEmpty());
    }

    @Test
    void notCollectedWhilePaused() {
        GameWorld world = world(new Random(1));
        PowerUp powerUp = new PowerUp(world.player().position(), PowerUpType.HEART);
        world.add(powerUp);
        world.setState(GameState.PAUSED);
        system.update(world, DT);
        assertTrue(powerUp.isActive());
        world.setState(GameState.PLAYING);
        system.update(world, DT);
        assertFalse(powerUp.isActive());
    }

    @Test
    void effectsAreKeptAfterLosingALife() {
        GameWorld world = world(new Random(1));
        Player player = world.player();
        for (PowerUpType type : List.of(PowerUpType.BOMB_UP, PowerUpType.FIRE_UP,
                PowerUpType.SPEED_UP, PowerUpType.REMOTE_DETONATOR)) {
            world.add(new PowerUp(player.position(), type));
        }
        system.update(world, DT);

        assertTrue(player.takeDamage(new Damage(1, Damage.newActivationId(), DamageSource.EXPLOSION)));
        player.respawnAt(player.spawn());
        assertEquals(Player.START_LIVES - 1, player.lives());
        assertEquals(Player.START_BOMB_CAPACITY + 1, player.bombCapacity());
        assertEquals(Player.START_BLAST_RANGE + 1, player.blastRange());
        assertEquals(6.0, player.speed(), 1e-9);
        assertTrue(player.isRemoteUnlocked());
    }

    @Test
    void explosionLeavesPowerUpAlone() {
        GameWorld world = world(new Random(1));
        PowerUp powerUp = new PowerUp(new Position(2, 0), PowerUpType.HEART);
        world.add(powerUp);
        explodeAt(world, new Position(1, 0));
        assertTrue(powerUp.isActive());
    }
}
