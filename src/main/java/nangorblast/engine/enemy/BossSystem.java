package nangorblast.engine.enemy;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import nangorblast.core.EnemyDefeated;
import nangorblast.core.Position;
import nangorblast.engine.GameSystem;
import nangorblast.model.Damage;
import nangorblast.model.DamageSource;
import nangorblast.model.GameWorld;
import nangorblast.model.Player;
import nangorblast.model.boss.AttackPattern;
import nangorblast.model.boss.Boss;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BossSystem implements GameSystem {
    private static final Logger LOG = LoggerFactory.getLogger(BossSystem.class);

    @Override
    public void update(GameWorld world, double dt) {
        for (Boss boss : world.entities(Boss.class)) {
            if (boss.isDefeated()) {
                defeat(world, boss);
                continue;
            }
            boss.advance(dt);
            switch (boss.state()) {
                case COOLDOWN -> whileCooldown(world, boss);
                case WARNING -> whileWarning(world, boss);
                case ACTIVE -> whileActive(world, boss);
            }
        }
    }

    private static void whileCooldown(GameWorld world, Boss boss) {
        if (!boss.isTimerDone()) {
            return;
        }
        boss.faceTowards(world.closestLivingPlayer(boss.position()).position());
        Map<AttackPattern, Set<Position>> candidates = usableAttack(world, boss);
        if (candidates.size() > 1) {
            candidates.remove(boss.lastPattern());
        }
        if (candidates.isEmpty()) {
            return;
        }

        List<AttackPattern> patterns = new ArrayList<>(candidates.keySet());
        AttackPattern next = patterns.get(world.random().nextInt(patterns.size()));
        Set<Position> tiles = candidates.get(next);
        boss.startWarning(next, tiles);
        world.setWarnings(boss, tiles);
        LOG.debug("Boss at {} warns {} on {} tiles", boss.position(), next.name(), tiles.size());
    }

    private static void whileWarning(GameWorld world, Boss boss) {
        if (!boss.isTimerDone()) {
            return;
        }
        world.clearWarnings(boss);
        boss.startActive(boss.currentPattern().duration(boss.phase()));
        LOG.debug("Boss at {} attacks with {}", boss.position(), boss.currentPattern().name());
    }

    private static void whileActive(GameWorld world, Boss boss) {
        for (Position tile : boss.tiles()) {
            world.firstAt(tile, Player.class).ifPresent(player -> 
                    player.takeDamage(new Damage(1, boss.activationId(), DamageSource.BOSS_ATTACK))); {
            }
        }
        if (boss.isTimerDone()) {
            boss.startCooldown();
            LOG.debug("Boss at {} cools down, vulnerable: {}", boss.activationId(), DamageSource.BOSS_ATTACK);
        }
    }

    private static Map<AttackPattern, Set<Position>> usableAttack(GameWorld world, Boss boss) {
        Map<AttackPattern, Set<Position>> candidates = new LinkedHashMap<>();
        for (AttackPattern pattern : boss.patterns()) {
            if (pattern.isUsable(boss, world, boss.phase())) {
                Set<Position> tiles = pattern.tiles(boss, world, boss.phase());
                if (!tiles.isEmpty()) {
                    candidates.put(pattern, tiles);
                }
            }
        }
        return candidates;
    }

    private static void defeat(GameWorld world, Boss boss) {
        world.clearWarnings(boss);
        boss.deactivate();
        world.bus().publish(new EnemyDefeated(boss.position(), Boss.SCORE_VALUE, true));
        LOG.info("Boss defeated at {}", boss.position());
    }
}
