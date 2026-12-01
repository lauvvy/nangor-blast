package nangorblast.model.powerup;

import java.util.function.Consumer;
import nangorblast.core.EntityKind;
import nangorblast.model.Player;

/** The five power-ups of F06.2. Each effect and its cap live in {@link Player}. */
public enum PowerUpType {
    BOMB_UP(EntityKind.POWER_UP_BOMB_UP, "Bomb Up", Player::increaseBombCapacity),
    FIRE_UP(EntityKind.POWER_UP_FIRE_UP, "Fire Up", Player::increaseBlastRange),
    SPEED_UP(EntityKind.POWER_UP_SPEED_UP, "Speed Up", Player::increaseSpeed),
    REMOTE_DETONATOR(EntityKind.POWER_UP_REMOTE_DETONATOR, "Remote Detonator", Player::unlockRemote),
    HEART(EntityKind.POWER_UP_HEART, "Heart", Player::addLife);

    private final EntityKind kind;
    private final String label;
    private final Consumer<Player> effect;

    PowerUpType(EntityKind kind, String label, Consumer<Player> effect) {
        this.kind = kind;
        this.label = label;
        this.effect = effect;
    }

    public EntityKind kind() {
        return kind;
    }

    /** Name shown on the message line. */
    public String label() {
        return label;
    }

    void applyTo(Player player) {
        effect.accept(player);
    }
}
