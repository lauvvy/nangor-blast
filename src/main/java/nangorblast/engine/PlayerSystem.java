package nangorblast.engine;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import nangorblast.core.BombType;
import nangorblast.core.Direction;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.input.Command;
import nangorblast.model.Damage;
import nangorblast.model.DamageSource;
import nangorblast.model.Entity;
import nangorblast.model.GameWorld;
import nangorblast.model.Hostile;
import nangorblast.model.Player;
import nangorblast.model.bomb.Bomb;
import nangorblast.model.bomb.RemoteBomb;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Moves the player one tile per step (F01.2.1) under the "Who blocks whom" table, and
 * reports contact when the player steps into an enemy (F01.2.3).
 *
 * <p>A handler and a system: {@link #handle} receives move commands at the start of the
 * tick, {@link #update} counts the step cooldown down. After a step the player waits
 * {@code 1 / speed} seconds. A movement press during the cooldown is buffered for up to
 * {@link #BUFFER_SECONDS} and replaced by a newer press. Repeated input can step once
 * the cooldown is ready.
 */
public final class PlayerSystem implements CommandHandler, GameSystem {

    private static final Logger LOG = LoggerFactory.getLogger(PlayerSystem.class);

    public static final double BUFFER_SECONDS = 0.15;
    private static final double EPSILON = 1e-9; // absorbs rounding in repeated dt sums

    /** Step timing of one player. Each player moves on its own (B04). */
    private static final class Stepper {
        double cooldown;
        Direction buffered;
        double bufferLeft;
    }

    // Game-loop thread only.
    private final Map<Integer, Stepper> steppers = new HashMap<>();

    private Stepper stepper(Player player) {
        return steppers.computeIfAbsent(player.playerIndex(), i -> new Stepper());
    }

    @Override
    public void handle(GameWorld world, Command command) {
        Optional<Player> found = world.player(command.playerIndex());
        if (found.isEmpty() || !found.get().isAlive() || !found.get().isActive()) {
            return;
        }
        Player player = found.get();
        Stepper s = stepper(player);

        switch (command.action()) {
            case SELECT_NORMAL -> {
                if (world.state() == GameState.PLAYING) {
                    player.selectBomb(BombType.NORMAL);
                }
                return;
            }
            case SELECT_PUMPED -> {
                if (world.state() == GameState.PLAYING) {
                    player.selectBomb(BombType.PUMPED);
                }
                return;
            }
            case SELECT_REMOTE -> {
                if (world.state() == GameState.PLAYING && player.isRemoteUnlocked()) {
                    player.selectBomb(BombType.REMOTE);
                }
                return;
            }
            case DETONATE -> {
                if (world.state() == GameState.PLAYING) {
                    detonateRemoteBombs(world, player);
                }
                return;
            }
            default -> { }
        }

        Optional<Direction> direction = directionOf(command);
        if (direction.isEmpty() || world.state() != GameState.PLAYING) {
            return;
        }
        if (s.cooldown <= EPSILON) {
            step(world, player, s, direction.get());
        } else if (!command.repeated()) {
            s.buffered = direction.get();
            s.bufferLeft = BUFFER_SECONDS;
        }
    }

    @Override
    public void update(GameWorld world, double dt) {
        for (Player player : world.players()) {
            update(world, player, stepper(player), dt);
        }
    }

    private void update(GameWorld world, Player player, Stepper s, double dt) {
        // Keeping at most one tick of credit lets speeds that are not a whole number of
        // ticks average out exactly, without an idle player banking extra steps.
        s.cooldown = Math.max(s.cooldown - dt, -dt);
        if (s.buffered == null) {
            return;
        }
        s.bufferLeft -= dt;
        if (s.cooldown <= EPSILON && s.bufferLeft >= -EPSILON) {
            Direction direction = s.buffered;
            s.buffered = null;
            if (player.isAlive() && player.isActive()) {
                step(world, player, s, direction);
            }
        } else if (s.bufferLeft < -EPSILON) {
            s.buffered = null;
        }
    }

    private void step(GameWorld world, Player player, Stepper s, Direction direction) {
        player.face(direction);
        Position target = player.position().translate(direction);
        if (!world.isBlockedFor(player, target)) {
            player.moveTo(target);
            s.cooldown += 1.0 / player.speed();
            return;
        }
        // Blocked: no step, so no cooldown. Stepping into an enemy is contact.
        for (Entity other : world.entitiesAt(target)) {
            if (other instanceof Hostile) {
                Damage contact = new Damage(1, Damage.newActivationId(), DamageSource.ENEMY_CONTACT);
                if (player.takeDamage(contact)) {
                    LOG.info("Player {} stepped into {} at {}, {} lives left",
                            player.playerIndex(), other.kind(), target, player.lives());
                }
                return;
            }
        }
    }

    private static void detonateRemoteBombs(GameWorld world, Player player) {
        for (Bomb bomb : world.entities(Bomb.class)) {
            if (bomb instanceof RemoteBomb && bomb.owner() == player) {
                bomb.trigger();
            }
        }
    }

    private static Optional<Direction> directionOf(Command command) {
        return Optional.ofNullable(switch (command.action()) {
            case MOVE_UP -> Direction.UP;
            case MOVE_DOWN -> Direction.DOWN;
            case MOVE_LEFT -> Direction.LEFT;
            case MOVE_RIGHT -> Direction.RIGHT;
            default -> null;
        });
    }
}
