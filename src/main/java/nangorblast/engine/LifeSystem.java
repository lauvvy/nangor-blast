package nangorblast.engine;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import nangorblast.core.Direction;
import nangorblast.core.PlayerDamaged;
import nangorblast.core.Position;
import nangorblast.model.GameWorld;
import nangorblast.model.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Lives, invulnerability, and respawn (F01.2.2, F01.2.4). Runs after every damage source
 * in the tick, so a hit from any system is handled the same way, for each player:
 *
 * <ul>
 *   <li>a lost life publishes {@link PlayerDamaged} once;
 *   <li>with lives left, the player goes back to the spawn point, or the nearest free tile
 *       when something stands there, with fresh invulnerability;
 *   <li>otherwise invulnerability counts down by {@code dt}.
 * </ul>
 *
 * In a two-player game (B04) a player out of lives leaves the map while the other plays on.
 * LOSE is {@link WinLoseSystem}'s job.
 */
public final class LifeSystem implements GameSystem {

    private static final Logger LOG = LoggerFactory.getLogger(LifeSystem.class);

    private final double respawnProtectionSeconds;
    private final Map<Integer, Integer> lastLives = new HashMap<>();

    public LifeSystem() {
        this(Player.INVULNERABLE_SECONDS);
    }

    public LifeSystem(double respawnProtectionSeconds) {
        if (!Double.isFinite(respawnProtectionSeconds) || respawnProtectionSeconds <= 0) {
            throw new IllegalArgumentException("Respawn protection must be a positive duration");
        }
        this.respawnProtectionSeconds = respawnProtectionSeconds;
    }

    @Override
    public void update(GameWorld world, double dt) {
        boolean coop = world.players().size() > 1;
        for (Player player : world.players()) {
            update(world, player, coop, dt);
        }
    }

    private void update(GameWorld world, Player player, boolean coop, double dt) {
        int last = lastLives.getOrDefault(player.playerIndex(), player.startLives());
        if (player.lives() < last) {
            world.bus().publish(new PlayerDamaged(player.playerIndex(), player.lives()));
        }
        lastLives.put(player.playerIndex(), player.lives());

        if (coop && !player.isAlive() && player.isActive()) {
            player.deactivate();
            LOG.info("Player {} is out of lives and leaves the map", player.playerIndex());
        } else if (player.isRespawnPending()) {
            Position tile = respawnTile(world, player).orElse(player.position());
            player.respawnAt(tile, respawnProtectionSeconds);
            LOG.info("Player {} respawned at {} with {} lives", player.playerIndex(), tile, player.lives());
        } else {
            player.tickInvulnerability(dt);
        }
    }

    /**
     * The spawn point if it is free, otherwise the free tile closest to it by walking
     * distance, searched breadth-first over tiles the player can enter. A free tile is on
     * the map and holds no entity besides the player, so the player never lands on lava,
     * a bomb, a power-up, or the exit.
     */
    static Optional<Position> respawnTile(GameWorld world, Player player) {
        return freeTileNear(world, player, player.spawn());
    }

    /** The free tile closest to {@code start} by walking distance for {@code mover}. */
    public static Optional<Position> freeTileNear(GameWorld world, Player mover, Position start) {
        Deque<Position> queue = new ArrayDeque<>();
        Set<Position> seen = new HashSet<>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty()) {
            Position tile = queue.poll();
            if (isFree(world, mover, tile)) {
                return Optional.of(tile);
            }
            for (Direction direction : Direction.values()) {
                Position next = tile.translate(direction);
                if (seen.add(next) && !world.isBlockedFor(mover, next)) {
                    queue.add(next);
                }
            }
        }
        return Optional.empty();
    }

    private static boolean isFree(GameWorld world, Player player, Position tile) {
        return world.inBounds(tile) && world.entitiesAt(tile).stream().allMatch(e -> e == player);
    }
}
