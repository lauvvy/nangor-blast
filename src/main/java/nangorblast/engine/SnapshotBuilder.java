package nangorblast.engine;

import java.util.stream.Collectors;
import nangorblast.engine.bomb.BombSystem;
import nangorblast.model.Entity;
import nangorblast.model.GameWorld;
import nangorblast.model.Player;
import nangorblast.model.bomb.Bomb;
import nangorblast.model.boss.BeamAttack;
import nangorblast.model.boss.Boss;
import nangorblast.model.boss.GroundSlam;
import nangorblast.model.boss.HeavyPunch;
import nangorblast.model.boss.SpinAttack;
import nangorblast.model.enemy.Enemy;
import nangorblast.view.WorldSnapshot;
import nangorblast.view.WorldSnapshot.BossAttackType;
import nangorblast.view.WorldSnapshot.BossView;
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
        var bosses = world.entities(Boss.class).stream()
                .collect(Collectors.toMap(Boss::id, SnapshotBuilder::bossView));
        return new WorldSnapshot(world.width(), world.height(), sprites, world.warningTiles(), hud, world.state(),
                null, world.warningTilesFrom(Boss.class), bosses);
    }

    private static BossView bossView(Boss boss) {
        BossAttackType attack = switch (boss.currentPattern()) {
            case null -> BossAttackType.NONE;
            case HeavyPunch ignored -> BossAttackType.HEAVY_PUNCH;
            case SpinAttack ignored -> BossAttackType.SPIN;
            case BeamAttack ignored -> BossAttackType.BEAM;
            case GroundSlam ignored -> BossAttackType.GROUND_SLAM;
            default -> BossAttackType.OTHER;
        };
        return new BossView(attack, boss.state(), boss.facing(), boss.tiles(),
                (float) boss.stateDuration(), (float) boss.stateTimeLeft(), boss.isVulnerable());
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
