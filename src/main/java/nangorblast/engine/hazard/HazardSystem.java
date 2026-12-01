package nangorblast.engine.hazard;

import java.util.Set;
import nangorblast.core.GameState;
import nangorblast.engine.GameSystem;
import nangorblast.model.Damage;
import nangorblast.model.DamageSource;
import nangorblast.model.GameWorld;
import nangorblast.model.Player;
import nangorblast.model.map.LavaState;
import nangorblast.model.map.LavaTile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Step 4 of the tick: the Lava Tile cycle and its effects (F07.3.3, F01.2.2). Only while
 * PLAYING, so pause freezes everything here. For each tile:
 *
 * <ul>
 *   <li>the cycle advances by {@code dt} (M-03);
 *   <li>during WARNING the tile is published as a warning tile, and cleared otherwise;
 *   <li>during ERUPTING a player on the tile takes 1 damage under the eruption's activation,
 *       so a player loses at most one life per eruption, and an invulnerable player none.
 *       Lava hurts players only (PRD question 2).
 * </ul>
 *
 * Keeps no state of its own; each tile carries its phase.
 */
public final class HazardSystem implements GameSystem {

    private static final Logger LOG = LoggerFactory.getLogger(HazardSystem.class);

    @Override
    public void update(GameWorld world, double dt) {
        if (world.state() != GameState.PLAYING) {
            return;
        }
        for (LavaTile lava : world.entities(LavaTile.class)) {
            lava.tick(dt);
            if (lava.state() == LavaState.WARNING) {
                world.setWarnings(lava, Set.of(lava.position()));
            } else {
                world.clearWarnings(lava);
            }
            if (lava.state() == LavaState.ERUPTING) {
                burn(world, lava);
            }
        }
    }

    private static void burn(GameWorld world, LavaTile lava) {
        for (Player player : world.players()) {
            if (player.isActive() && player.position().equals(lava.position())
                    && player.takeDamage(new Damage(1, lava.eruptionId(), DamageSource.HAZARD))) {
                LOG.info("Player {} burned by lava at {}, {} lives left",
                        player.playerIndex(), lava.position(), player.lives());
            }
        }
    }
}
