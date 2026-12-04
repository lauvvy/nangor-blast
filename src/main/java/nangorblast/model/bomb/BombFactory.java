package nangorblast.model.bomb;

import nangorblast.core.BombType;
import nangorblast.core.Position;
import nangorblast.model.Player;

/** Factory Method: creates the bomb for a {@link BombType}. The only place a bomb class is chosen. */
public final class BombFactory {

    private BombFactory() {
    }

    public static Bomb create(BombType type, Position position, Player owner) {
        return create(type, position, owner, NormalBomb.FUSE_SECONDS, PumpedBomb.FUSE_SECONDS);
    }

    public static Bomb create(BombType type, Position position, Player owner,
            double normalFuseSeconds, double pumpedFuseSeconds) {
        return switch (type) {
            case NORMAL -> new NormalBomb(position, owner, normalFuseSeconds);
            case PUMPED -> new PumpedBomb(position, owner, pumpedFuseSeconds);
            case REMOTE -> new RemoteBomb(position, owner);
        };
    }
}
