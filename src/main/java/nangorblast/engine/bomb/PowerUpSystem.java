package nangorblast.engine.bomb;

import java.util.Optional;
import nangorblast.core.GameState;
import nangorblast.core.HudMessage;
import nangorblast.core.Position;
import nangorblast.engine.GameSystem;
import nangorblast.model.GameWorld;
import nangorblast.model.Player;
import nangorblast.model.block.DestructibleBlock;
import nangorblast.model.powerup.PowerUp;
import nangorblast.model.powerup.PowerUpType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * F06: drops power-ups from destroyed Destructible Blocks and lets the player collect them.
 * Runs after {@link ExplosionSystem} and before {@code LifeSystem}. Keeps no state of its own.
 */
public final class PowerUpSystem implements GameSystem {

    /** F06.3.7: chance that a destroyed Destructible Block releases a power-up. */
    public static final double DROP_CHANCE = GameWorld.DEFAULT_POWER_UP_DROP_CHANCE;

    private static final Logger LOG = LoggerFactory.getLogger(PowerUpSystem.class);

    @Override
    public void update(GameWorld world, double dt) {
        if (world.state() != GameState.PLAYING) {
            return;
        }
        // Only players collect (F06.3.3), and the effect goes to the one who took it (B04 rule 4).
        for (Player player : world.players()) {
            collect(world, player);
        }
    }

    private static void collect(GameWorld world, Player player) {
        if (!player.isAlive() || !player.isActive() || player.isRespawnPending()) {
            return;
        }
        for (PowerUp powerUp : world.entities(PowerUp.class)) {
            if (powerUp.position().equals(player.position())) {
                powerUp.applyTo(player);
                world.bus().publish(new HudMessage(powerUp.type().label()));
                LOG.debug("Player {} collected {} at {}", player.playerIndex(), powerUp.type(), powerUp.position());
            }
        }
    }

    /**
     * Called by {@link ExplosionSystem} after it destroys a Destructible Block on {@code tile}.
     * Rolls the configured drop chance and picks one type uniformly (F06.3.7, .8). If this was the last
     * Destructible Block and no Remote Detonator was ever obtainable, it drops one for sure,
     * so the Remote Detonator can always be obtained (F06.3, PRD).
     */
    static Optional<PowerUp> dropFrom(GameWorld world, Position tile) {
        PowerUpType type = null;
        if (world.random().nextDouble() < world.powerUpDropChance()) {
            PowerUpType[] types = PowerUpType.values();
            type = types[world.random().nextInt(types.length)];
        }
        if (type != PowerUpType.REMOTE_DETONATOR && remoteStillNeeded(world)) {
            type = PowerUpType.REMOTE_DETONATOR;
        }
        if (type == null) {
            return Optional.empty();
        }
        PowerUp powerUp = new PowerUp(tile, type);
        world.add(powerUp);
        LOG.debug("{} dropped at {}", type, tile);
        return Optional.of(powerUp);
    }

    /** True when no block is left to drop a Remote Detonator and none has been made obtainable. */
    private static boolean remoteStillNeeded(GameWorld world) {
        if (!world.entities(DestructibleBlock.class).isEmpty()
                || world.players().stream().anyMatch(Player::isRemoteUnlocked)) {
            return false;
        }
        return world.entities(PowerUp.class).stream()
                .noneMatch(p -> p.type() == PowerUpType.REMOTE_DETONATOR);
    }
}
