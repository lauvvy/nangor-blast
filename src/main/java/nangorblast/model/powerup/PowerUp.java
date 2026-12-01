package nangorblast.model.powerup;

import java.util.Objects;
import nangorblast.core.EntityKind;
import nangorblast.core.Position;
import nangorblast.model.Entity;
import nangorblast.model.Player;

/**
 * A power-up lying on the map (F06.1). Walkable by everyone, collected only by a player
 * (F06.3.1, .3), and not {@code Damageable}, so explosions leave it alone (F03.2.3).
 */
public final class PowerUp extends Entity {

    private final PowerUpType type;

    public PowerUp(Position position, PowerUpType type) {
        super(position);
        this.type = Objects.requireNonNull(type, "type");
    }

    public PowerUpType type() {
        return type;
    }

    /** Gives the effect to {@code player} and removes this power-up from the map (F06.3.2). */
    public void applyTo(Player player) {
        if (!isActive()) {
            return;
        }
        type.applyTo(player);
        deactivate();
    }

    @Override
    public EntityKind kind() {
        return type.kind();
    }
}
