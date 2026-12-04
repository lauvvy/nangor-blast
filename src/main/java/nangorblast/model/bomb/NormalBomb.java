package nangorblast.model.bomb;

import nangorblast.core.BombType;
import nangorblast.core.EntityKind;
import nangorblast.core.Position;
import nangorblast.model.Player;

/** F02.2.1: the default bomb. Explodes 3 seconds after placement with the owner's blast range. */
public final class NormalBomb extends Bomb {

    // Specification default. M-05 moves it into config/game.properties.
    public static final double FUSE_SECONDS = 3.0;

    public NormalBomb(Position position, Player owner) {
        this(position, owner, FUSE_SECONDS);
    }

    public NormalBomb(Position position, Player owner, double fuseSeconds) {
        super(position, owner, owner.blastRange(), requirePositiveFuse(fuseSeconds));
    }

    private static double requirePositiveFuse(double fuseSeconds) {
        if (!Double.isFinite(fuseSeconds) || fuseSeconds <= 0) {
            throw new IllegalArgumentException("Fuse time must be finite and positive, got " + fuseSeconds);
        }
        return fuseSeconds;
    }

    @Override
    public BombType type() {
        return BombType.NORMAL;
    }

    @Override
    public EntityKind kind() {
        return EntityKind.BOMB_NORMAL;
    }
}
