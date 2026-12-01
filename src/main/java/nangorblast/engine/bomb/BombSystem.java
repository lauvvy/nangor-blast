package nangorblast.engine.bomb;

import java.util.Optional;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.engine.CommandHandler;
import nangorblast.engine.GameSystem;
import nangorblast.input.Action;
import nangorblast.input.Command;
import nangorblast.model.Entity;
import nangorblast.model.GameWorld;
import nangorblast.model.Hostile;
import nangorblast.model.Player;
import nangorblast.model.bomb.Bomb;
import nangorblast.model.bomb.BombFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Places bombs (F01.2.5, F02.3.1), counts their fuses down (F02.2.1), and kicks and slides
 * them (B02).
 *
 * <p>A handler and a system with no state of its own, so separate instances in the handler
 * list and the system list behave the same.
 */
public final class BombSystem implements CommandHandler, GameSystem {

    /** B02: tiles per second a kicked bomb slides. */
    public static final double KICK_SPEED = 8.0;

    private static final Logger LOG = LoggerFactory.getLogger(BombSystem.class);

    @Override
    public void handle(GameWorld world, Command command) {
        Optional<Player> found = world.player(command.playerIndex());
        if (world.state() != GameState.PLAYING || found.isEmpty() || !found.get().isAlive()
                || !found.get().isActive()) {
            return;
        }
        Player player = found.get();
        if (command.action() == Action.PLACE_BOMB) {
            place(world, player);
        } else if (command.action() == Action.KICK) {
            kick(world, player);
        }
    }

    private static void place(GameWorld world, Player player) {
        Position tile = player.position();
        if (!player.canPlaceBomb()) {
            LOG.debug("Player {} cannot place a bomb: capacity {} is full", player.playerIndex(),
                    player.bombCapacity());
            return;
        }
        if (world.firstAt(tile, Bomb.class).isPresent()) {
            LOG.debug("Player {} cannot place a bomb: {} already holds one", player.playerIndex(), tile);
            return;
        }
        Bomb bomb = BombFactory.create(player.selectedBomb(), tile, player);
        world.add(bomb);
        player.bombPlaced();
        LOG.debug("Player {} placed a {} bomb at {}", player.playerIndex(), bomb.type(), tile);
    }

    /** B02: kicks the resting bomb on the tile the player faces, in the direction the player faces. */
    private static void kick(GameWorld world, Player player) {
        Position front = player.position().translate(player.direction());
        Optional<Bomb> bomb = world.firstAt(front, Bomb.class);
        if (bomb.isEmpty() || bomb.get().isSliding()) {
            return;
        }
        bomb.get().kick(player.direction());
        LOG.debug("Player {} kicked the bomb at {} {}", player.playerIndex(), front, player.direction());
    }

    @Override
    public void update(GameWorld world, double dt) {
        // A due bomb is turned into an explosion by ExplosionSystem, later in the same tick.
        for (Bomb bomb : world.entities(Bomb.class)) {
            bomb.tickFuse(dt);
            if (bomb.isSliding()) {
                slide(world, bomb, bomb.addSlide(dt * KICK_SPEED));
            }
        }
    }

    /** Moves a sliding bomb up to {@code steps} tiles; it stops before anything in its way. */
    private static void slide(GameWorld world, Bomb bomb, int steps) {
        for (int i = 0; i < steps; i++) {
            Position next = bomb.position().translate(bomb.slideDirection());
            if (stopsSlide(world, bomb, next)) {
                bomb.stopSliding();
                LOG.debug("Kicked bomb stopped at {}", bomb.position());
                return;
            }
            bomb.moveTo(next);
        }
    }

    /** The map edge, a block, another bomb, a player, an enemy, or the boss stops a slide. */
    private static boolean stopsSlide(GameWorld world, Bomb bomb, Position next) {
        if (world.isBlockedFor(bomb, next)) {
            return true;
        }
        for (Entity other : world.entitiesAt(next)) {
            if (other instanceof Bomb || other instanceof Player || other instanceof Hostile) {
                return true;
            }
        }
        return false;
    }
}
