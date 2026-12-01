package nangorblast.engine.hazard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import nangorblast.TestWorlds;
import nangorblast.app.GameFactory;
import nangorblast.core.PlayerDamaged;
import nangorblast.core.Position;
import nangorblast.engine.LifeSystem;
import nangorblast.engine.PlayerSystem;
import nangorblast.engine.enemy.EnemySystem;
import nangorblast.model.GameWorld;
import nangorblast.model.Player;
import nangorblast.model.enemy.NormalEnemy;
import nangorblast.model.enemy.PatrolBehavior;
import nangorblast.model.map.LavaState;
import nangorblast.model.map.LavaTile;
import nangorblast.engine.GameSystem;
import org.junit.jupiter.api.Test;

/** M-04 completion criteria for F07.3.3 and F01.2.2. */
class LavaDamageTest {

    private static final double DT = 0.05;

    private final HazardSystem hazards = new HazardSystem();

    private static GameWorld world(String... rows) {
        return TestWorlds.fromAscii(Map.of('H', LavaTile::new), rows);
    }

    private void run(GameWorld world, double seconds) {
        int ticks = (int) Math.round(seconds / DT);
        for (int i = 0; i < ticks; i++) {
            hazards.update(world, DT);
        }
    }

    @Test
    void aPlayerOnEruptingLavaLosesExactlyOneLifePerEruption() {
        GameWorld world = world("PH.");
        Player player = world.player();
        player.moveTo(new Position(1, 0));

        run(world, 3.95);
        assertEquals(Player.START_LIVES, player.lives(), "no damage while dormant or warning");
        run(world, 0.05); // t = 4.0: eruption starts
        assertEquals(Player.START_LIVES - 1, player.lives());
        player.tickInvulnerability(10); // even with no invulnerability left
        run(world, 0.95); // rest of the same eruption
        assertEquals(Player.START_LIVES - 1, player.lives(), "at most one life per eruption");
    }

    @Test
    void theNextEruptionHurtsAgain() {
        GameWorld world = world("PH.");
        Player player = world.player();
        player.moveTo(new Position(1, 0));
        run(world, 4.0);
        assertEquals(Player.START_LIVES - 1, player.lives());
        player.tickInvulnerability(10);
        run(world, 5.0); // t = 9.0: second eruption
        assertEquals(Player.START_LIVES - 2, player.lives());
    }

    @Test
    void anInvulnerablePlayerTakesNoDamage() {
        GameWorld world = world("PH.");
        Player player = world.player();
        player.moveTo(new Position(1, 0));
        run(world, 3.9);
        player.makeInvulnerable(10);
        run(world, 1.1); // the whole eruption
        assertEquals(Player.START_LIVES, player.lives());
    }

    @Test
    void movingToAnotherLavaTileInTheSameEruptionCostsNoSecondLife() {
        GameWorld world = world("PHH");
        Player player = world.player();
        player.moveTo(new Position(1, 0));
        run(world, 4.0);
        assertEquals(Player.START_LIVES - 1, player.lives());
        player.moveTo(new Position(2, 0));
        run(world, 0.5);
        assertEquals(Player.START_LIVES - 1, player.lives());
    }

    @Test
    void aPlayerBesideTheLavaIsSafe() {
        GameWorld world = world("PH");
        run(world, 5.0);
        assertEquals(Player.START_LIVES, world.player().lives());
    }

    @Test
    void enemiesAreNotHurtByLava() {
        GameWorld world = world("P.H");
        Position at = new Position(2, 0);
        NormalEnemy enemy = new NormalEnemy(at, new PatrolBehavior(List.of(at)));
        world.add(enemy);
        run(world, 5.0);
        new EnemySystem().update(world, DT);
        assertTrue(enemy.isActive());
    }

    @Test
    void warningTilesArePublishedOnlyDuringWarning() {
        GameWorld world = world("PH.H");
        Set<Position> lava = Set.of(new Position(1, 0), new Position(3, 0));
        run(world, 2.95);
        assertTrue(world.warningTiles().isEmpty(), "dormant");
        run(world, 0.05);
        assertEquals(lava, world.warningTiles(), "warning");
        run(world, 0.95);
        assertEquals(lava, world.warningTiles(), "still warning");
        run(world, 0.05);
        assertTrue(world.warningTiles().isEmpty(), "erupting");
        run(world, 1.0);
        assertTrue(world.warningTiles().isEmpty(), "dormant again");
    }

    @Test
    void bothPlayersAreBurnedInCoop() {
        GameWorld world = world("PHH");
        world.addPlayer(new Player(new Position(0, 0), 1, TestWorlds.PLAYER_SPEED));
        world.player().moveTo(new Position(1, 0));
        world.player(1).orElseThrow().moveTo(new Position(2, 0));
        run(world, 4.0);
        assertEquals(Player.START_LIVES - 1, world.player().lives());
        assertEquals(Player.START_LIVES - 1, world.player(1).orElseThrow().lives());
    }

    @Test
    void theRealTickRespawnsTheBurnedPlayerWithOnePlayerDamagedEvent() {
        GameWorld world = GameFactory.newWorld();
        world.setState(nangorblast.core.GameState.PLAYING);
        LavaTile lava = world.entities(LavaTile.class).get(0);
        world.player().moveTo(lava.position());
        List<PlayerDamaged> events = new java.util.ArrayList<>();
        world.bus().subscribe(PlayerDamaged.class, events::add);
        List<GameSystem> systems = GameFactory.systems(new PlayerSystem());
        for (int i = 0; i < 100; i++) { // 5 s: one full cycle
            for (GameSystem system : systems) {
                system.update(world, DT);
            }
            world.removeInactive();
        }
        assertEquals(1, events.size());
        assertEquals(Player.START_LIVES - 1, world.player().lives());
        assertEquals(world.player().spawn(), world.player().position(), "respawned at the spawn point");
        assertEquals(LavaState.DORMANT, lava.state());
    }

    @Test
    void lifeSystemStillHandlesLavaLikeAnyOtherDamage() {
        GameWorld world = world("PH");
        world.player().moveTo(new Position(1, 0));
        run(world, 4.0);
        new LifeSystem().update(world, DT);
        assertEquals(new Position(0, 0), world.player().position());
        assertTrue(world.player().isInvulnerable());
    }
}
