package nangorblast.engine.enemy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import nangorblast.TestWorlds;
import nangorblast.core.EnemyDefeated;
import nangorblast.core.Position;
import nangorblast.model.Damage;
import nangorblast.model.DamageSource;
import nangorblast.model.GameWorld;
import nangorblast.model.block.Block;
import nangorblast.model.boss.AttackPattern;
import nangorblast.model.boss.Boss;
import nangorblast.model.boss.BossAttackState;
import nangorblast.model.boss.BossPhase;
import nangorblast.model.boss.HeavyPunch;
import nangorblast.model.boss.SpinAttack;
import org.junit.jupiter.api.Test;

class BossSystemTest {
    private static final double DT = 0.05;

    private record FakeAttack(String name, double length, boolean designated) implements AttackPattern {
        @Override
        public boolean isUsable(Boss boss, GameWorld world, BossPhase phase) {
            return true;
        }

        @Override
        public Set<Position> tiles(Boss boss, GameWorld world, BossPhase phase) {
            return Set.of(new Position(3, 0));
        }

        @Override
        public double duration(BossPhase phase) {
            return length;
        }

        @Override
        public boolean grantsVulnerability() {
            return designated;
        }
    }

    private static final class TestBoss extends Boss {
        TestBoss(Position at, List<AttackPattern> patterns) {
            super(at, patterns);
        }
    }

    private static TestBoss addBoss(GameWorld world, AttackPattern... patterns) {
        TestBoss boss = new TestBoss(new Position(5, 0), List.of(patterns));
        world.add(boss);
        return boss;
    }

    private static void run(BossSystem system, GameWorld world, int ticks) {
        for (int i = 0; i < ticks; i++) {
            system.update(world, DT);
        }
    }

    private static double secondsUntil(BossSystem system, GameWorld world, Boss boss, BossAttackState target) {
        int ticks = 0;
        while (boss.state() != target && ticks < 10_000) {
            system.update(world, DT);
            ticks++;
        }
        return ticks * DT;
    }
    
    private static void reachCooldownAfterAnAttack(BossSystem system, GameWorld world, Boss boss) {
        secondsUntil(system, world, boss, BossAttackState.WARNING);
        secondsUntil(system, world, boss, BossAttackState.ACTIVE);
        secondsUntil(system, world, boss, BossAttackState.COOLDOWN);
    }

    @Test
    void followsWarningActiveAndCooldownTimings() {
        GameWorld world = TestWorlds.fromAscii("P.......");
        TestBoss boss = addBoss(world, new FakeAttack("fake", 2.0, true));
        BossSystem system = new BossSystem();

        assertEquals(5.0, secondsUntil(system, world, boss, BossAttackState.WARNING), 0.06);
        assertEquals(1.0, secondsUntil(system, world, boss, BossAttackState.ACTIVE), 0.06);
        assertEquals(2.0, secondsUntil(system, world, boss, BossAttackState.COOLDOWN), 0.06);
        assertEquals(5.0, secondsUntil(system, world, boss, BossAttackState.WARNING), 0.06);
    }

    @Test
    void isVulnerableOnlyForFourSecondsAfterADesignatedAttack() {
        GameWorld world = TestWorlds.fromAscii("P.......");
        TestBoss boss = addBoss(world, new FakeAttack("designated", 1.0, true));
        BossSystem system = new BossSystem();

        reachCooldownAfterAnAttack(system, world, boss);
        assertTrue(boss.isVulnerable());
        run(system, world, 78);
        assertTrue(boss.isVulnerable());
        run(system, world, 4);
        assertFalse(boss.isVulnerable());
    }

    @Test
    void isNotVulnerableAfterAnOrdinaryAttack() {
        GameWorld world = TestWorlds.fromAscii("P.......");
        TestBoss boss = addBoss(world, new FakeAttack("ordinary", 1.0, false));
        BossSystem system = new BossSystem();

        reachCooldownAfterAnAttack(system, world, boss);
        assertFalse(boss.isVulnerable());
        assertFalse(boss.takeDamage(new Damage(1, Damage.newActivationId(), DamageSource.EXPLOSION)));
        assertEquals(Boss.MAX_HEALTH, boss.health());
    }

    @Test
    void damageComesFromTheBombAndPhaseTwoStartsAtHalfHealth() {
        GameWorld world = TestWorlds.fromAscii("P.......");
        TestBoss boss = addBoss(world, new FakeAttack("designated", 1.0, true));
        BossSystem system = new BossSystem();
        reachCooldownAfterAnAttack(system, world, boss);
        
        Damage normal = new Damage(1, Damage.newActivationId(), DamageSource.EXPLOSION);
        assertTrue(boss.takeDamage(normal));
        assertEquals(7, boss.health());
        assertFalse(boss.takeDamage(normal));
        assertEquals(7, boss.health());

        assertTrue(boss.takeDamage(new Damage(2, Damage.newActivationId(), DamageSource.EXPLOSION)));
        assertEquals(5, boss.health());
        assertEquals(BossPhase.PHASE_ONE, boss.phase());

        assertTrue(boss.takeDamage(new Damage(1, Damage.newActivationId(), DamageSource.EXPLOSION)));
        assertEquals(4, boss.health());
        assertEquals(BossPhase.PHASE_TWO, boss.phase());
    }

    @Test
    void defeatedBossPublishesOneDefeatEvent() {
        GameWorld world = TestWorlds.fromAscii("P.......");
        TestBoss boss = addBoss(world, new FakeAttack("designated", 1.0, true));
        BossSystem system = new BossSystem();
        List<EnemyDefeated> events = new ArrayList<>();
        world.bus().subscribe(EnemyDefeated.class, events::add);

        reachCooldownAfterAnAttack(system, world, boss);
        assertTrue(boss.isVulnerable());

        for (int hit = 0; hit < 4; hit++) {
            Damage damage = new Damage(2, Damage.newActivationId(), DamageSource.EXPLOSION);
            assertTrue(boss.takeDamage(damage));
        }
        assertEquals(0, boss.health());

        system.update(world, DT);
        assertFalse(boss.isActive());
        assertEquals(1, events.size());

        system.update(world, DT);
        assertEquals(1, events.size());

        EnemyDefeated event = events.get(0);
        assertTrue(event.boss());
        assertEquals(500, event.scoreValue());
    }

    @Test
    void activeAttackCostsOneLifePerActivation() {
        GameWorld world = TestWorlds.fromAscii("P.......");
        TestBoss boss = addBoss(world, new FakeAttack("fake", 2.0, false));
        BossSystem system = new BossSystem();
        int initialLives = world.player().lives();

        world.player().moveTo(new Position(3, 0));
        secondsUntil(system, world, boss, BossAttackState.WARNING);
        run(system, world, 10);
        assertEquals(initialLives, world.player().lives());

        secondsUntil(system, world, boss, BossAttackState.ACTIVE);
        run(system, world, 1);
        assertEquals(initialLives - 1, world.player().lives());

        for (int i = 0; i < 32; i++) {
            world.player().tickInvulnerability(DT);
            system.update(world, DT);
        }

        assertEquals(BossAttackState.ACTIVE, boss.state());
        assertEquals(initialLives - 1, world.player().lives());
    }

    @Test
    void neverRepeatAnAttackWhenAnotherIsUsable() {
        GameWorld world = TestWorlds.fromAscii("P.......");
        TestBoss boss = addBoss(world, new FakeAttack("a", 0.5, false), new FakeAttack("b", 0.5, false));
        BossSystem system = new BossSystem();

        List<AttackPattern> chosen = new ArrayList<>();
        BossAttackState before = boss.state();
        for (int i = 0; i < 4000; i++) {
            system.update(world, DT);
            if (boss.state() == BossAttackState.WARNING && before != BossAttackState.WARNING) {
                chosen.add(boss.currentPattern());
            }
            before = boss.state();
        }

        assertTrue(chosen.size() >= 10);
        for (int i = 1; i < chosen.size(); i++) {
            assertNotEquals(chosen.get(i - 1), chosen.get(i));
        }
    }

    @Test
    void straightAttackStopsAtBlock() {
        GameWorld world = TestWorlds.fromAscii("P..#...");
        TestBoss boss = addBoss(world, new HeavyPunch());
        BossSystem system = new BossSystem();

        secondsUntil(system, world, boss, BossAttackState.WARNING);

        assertEquals(Set.of(new Position(4, 0)), boss.tiles());
    }

    @Test
    void skipHeavyPunchWhenTheFirstTileIsBlocked() {
        GameWorld world = TestWorlds.fromAscii("P...#..");
        AttackPattern spin = new SpinAttack();
        TestBoss boss = addBoss(world, new HeavyPunch(), spin);
        BossSystem system = new BossSystem();

        for (int attack = 0; attack < 2; attack++) {
            secondsUntil(system, world, boss, BossAttackState.WARNING);
            assertEquals(BossAttackState.WARNING, boss.state());
            assertEquals(spin, boss.currentPattern());
            assertFalse(world.warningTiles().isEmpty());

            secondsUntil(system, world, boss, BossAttackState.ACTIVE);
            secondsUntil(system, world, boss, BossAttackState.COOLDOWN);
        }
    }

    @Test
    void bossAttackDoesNotDamageBlocks() {
        GameWorld world = TestWorlds.fromAscii("P...#..");
        TestBoss boss = addBoss(world, new SpinAttack());
        BossSystem system = new BossSystem();
        Block block = world.firstAt(new Position(4, 0), Block.class).orElseThrow();

        secondsUntil(system, world, boss, BossAttackState.WARNING);
        assertTrue(boss.tiles().contains(new Position(4, 0)));
        secondsUntil(system, world, boss, BossAttackState.ACTIVE);
        secondsUntil(system, world, boss, BossAttackState.COOLDOWN);

        assertTrue(block.isActive());
    }

    @Test
    void warningTilesAreInTheWorldForExactlyOneSecond() {
        GameWorld world = TestWorlds.fromAscii("P.......");
        TestBoss boss = addBoss(world, new FakeAttack("fake", 1.0, false));
        BossSystem system = new BossSystem();

        secondsUntil(system, world, boss, BossAttackState.WARNING);
        assertFalse(world.warningTiles().isEmpty());
        assertEquals(boss.tiles(), world.warningTiles());

        run(system, world, 19);
        assertEquals(BossAttackState.WARNING, boss.state());
        assertFalse(world.warningTiles().isEmpty());

        run(system, world, 1);
        assertEquals(BossAttackState.ACTIVE, boss.state());
        assertTrue(world.warningTiles().isEmpty());
    }
}
