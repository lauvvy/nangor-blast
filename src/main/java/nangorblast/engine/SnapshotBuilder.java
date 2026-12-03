package nangorblast.engine;

import nangorblast.engine.bomb.BombSystem;
import nangorblast.model.Entity;
import nangorblast.model.GameWorld;
import nangorblast.model.Player;
import nangorblast.model.bomb.Bomb;
import nangorblast.model.boss.Boss;
import nangorblast.model.enemy.Enemy;
import nangorblast.view.WorldSnapshot;
import nangorblast.view.WorldSnapshot.Hud;
import nangorblast.view.WorldSnapshot.Sprite;

/** Copies a {@link GameWorld} into an immutable {@link WorldSnapshot} at the end of a tick. */
public final class SnapshotBuilder {

    private SnapshotBuilder() {
    }

    public static WorldSnapshot build(GameWorld world) {
        var sprites = world.entities().stream()
                .map(SnapshotBuilder::sprite)
                .toList();
        Player player = world.player();
        Player second = world.player(1).orElse(null);
        var hud = new Hud(player.lives(), world.score(), (int) Math.ceil(world.timeLeft()), player.selectedBomb(),
                player.isInvulnerable(), second == null ? -1 : second.lives(),
                second != null && second.isInvulnerable());
        return new WorldSnapshot(world.width(), world.height(), sprites, world.warningTiles(), hud, world.state(),
                null, world.warningTilesFrom(Boss.class));
    }

    private static Sprite sprite(Entity entity) {
        float seconds = switch (entity) {
            case Player player -> (float) (1.0 / player.speed());
            case Enemy enemy -> (float) (1.0 / enemy.getSpeed());
            case Bomb bomb when bomb.isSliding() -> (float) (1.0 / BombSystem.KICK_SPEED);
            default -> 0;
        };
        return new Sprite(entity.id(), entity.kind(), entity.position(), seconds);
    }
}
