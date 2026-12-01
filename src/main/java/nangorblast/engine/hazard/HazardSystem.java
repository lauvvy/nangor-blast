package nangorblast.engine.hazard;

import nangorblast.core.GameState;
import nangorblast.engine.GameSystem;
import nangorblast.model.GameWorld;
import nangorblast.model.map.LavaTile;

/**
 * Step 4 of the tick: runs the Lava Tile cycle (F07.3.3). Only while PLAYING, so pause
 * freezes the cycle. Keeps no state of its own; each tile carries its phase.
 */
public final class HazardSystem implements GameSystem {

    @Override
    public void update(GameWorld world, double dt) {
        if (world.state() != GameState.PLAYING) {
            return;
        }
        for (LavaTile lava : world.entities(LavaTile.class)) {
            lava.tick(dt);
        }
    }
}
