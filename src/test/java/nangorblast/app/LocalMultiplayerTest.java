package nangorblast.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import nangorblast.TestWorlds;
import nangorblast.core.EntityKind;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.engine.LifeSystem;
import nangorblast.engine.PlayerSystem;
import nangorblast.engine.SnapshotBuilder;
import nangorblast.engine.WinLoseSystem;
import nangorblast.engine.bomb.BombSystem;
import nangorblast.engine.bomb.ExplosionSystem;
import nangorblast.engine.bomb.PowerUpSystem;
import nangorblast.engine.bomb.ScoreSystem;
import nangorblast.engine.enemy.EnemySystem;
import nangorblast.input.Action;
import nangorblast.input.Command;
import nangorblast.input.KeyBindings;
import nangorblast.model.Damage;
import nangorblast.model.DamageSource;
import nangorblast.model.GameWorld;
import nangorblast.model.Player;
import nangorblast.model.bomb.Bomb;
import nangorblast.model.bomb.NormalBomb;
import nangorblast.model.enemy.NormalEnemy;
import nangorblast.model.enemy.PatrolBehavior;
import nangorblast.model.powerup.PowerUp;
import nangorblast.model.powerup.PowerUpType;
import nangorblast.view.WorldSnapshot;
import org.junit.jupiter.api.Test;

/** X-04: the eight rules of bonus B04, one test or more each, plus the wiring. */
class LocalMultiplayerTest {

    private static final double DT = 0.05;

    private final PlayerSystem players = new PlayerSystem();
    private final BombSystem bombs = new BombSystem();

    /** {@code rows} with player one at P and player two at {@code second}. */
    private static GameWorld twoPlayers(Position second, String... rows) {
        GameWorld world = TestWorlds.fromAscii(rows);
        world.addPlayer(new Player(second, 1, TestWorlds.PLAYER_SPEED));
        return world;
    }

    private void command(GameWorld world, int playerIndex, Action action) {
        players.handle(world, new Command(playerIndex, action));
        bombs.handle(world, new Command(playerIndex, action));
    }

    private static void outOfLives(Player player) {
        while (player.isAlive()) {
            player.takeDamage(new Damage(1, Damage.newActivationId(), DamageSource.EXPLOSION));
            player.tickInvulnerability(10);
        }
    }

    // --- Wiring ---

    @Test
    void twoPlayerWorldPutsPlayerTwoOnAFreeTileBesideOne() {
        GameWorld world = GameFactory.newWorld(2);
        Player one = world.player();
        Player two = world.player(1).orElseThrow();
        assertEquals(2, world.players().size());
        assertEquals(1, Math.abs(one.position().col() - two.position().col())
                + Math.abs(one.position().row() - two.position().row()));
        assertEquals(List.of(two), world.entitiesAt(two.position()));
        assertEquals(EntityKind.PLAYER_TWO, two.kind());
        assertEquals(1, GameFactory.newWorld().players().size());
        assertThrows(IllegalArgumentException.class, () -> GameFactory.newWorld(3));
    }

    @Test
    void argumentsChooseThePlayerCount() {
        assertEquals(1, Main.players());
        assertEquals(2, Main.players("--players", "2"));
        assertEquals(1, Main.players("--players", "1"));
        assertThrows(IllegalArgumentException.class, () -> Main.players("--players", "3"));
        assertThrows(IllegalArgumentException.class, () -> Main.players("2"));
    }

    @Test
    void hudShowsBothPlayersLives() {
        GameWorld world = GameFactory.newWorld(2);
        world.player(1).orElseThrow().takeDamage(new Damage(1, Damage.newActivationId(), DamageSource.EXPLOSION));
        WorldSnapshot.Hud hud = SnapshotBuilder.build(world).hud();
        assertEquals(3, hud.lives());
        assertEquals(2, hud.secondLives());
        assertEquals(-1, SnapshotBuilder.build(GameFactory.newWorld()).hud().secondLives());
    }

    // --- Rule 1: own controls and status ---

    @Test
    void rule1EachPlayerHasOwnKeysPositionAndLives() {
        KeyBindings bindings = KeyBindings.load(GameFactory.KEY_BINDINGS);
        for (Action action : List.of(Action.MOVE_UP, Action.MOVE_DOWN, Action.MOVE_LEFT, Action.MOVE_RIGHT,
                Action.PLACE_BOMB, Action.KICK, Action.DETONATE,
                Action.SELECT_NORMAL, Action.SELECT_PUMPED, Action.SELECT_REMOTE)) {
            List<String> one = bindings.keysFor(new Command(0, action));
            List<String> two = bindings.keysFor(new Command(1, action));
            assertFalse(two.isEmpty(), "p2." + action + " has no key");
            assertTrue(two.stream().noneMatch(one::contains), action + " shares a key");
        }

        GameWorld world = twoPlayers(new Position(0, 2), "P...", "....", "....");
        command(world, 1, Action.MOVE_RIGHT);
        assertEquals(new Position(0, 0), world.player().position());
        assertEquals(new Position(1, 2), world.player(1).orElseThrow().position());
        command(world, 0, Action.MOVE_RIGHT); // each player has its own step cooldown
        assertEquals(new Position(1, 0), world.player().position());

        world.player(1).orElseThrow().takeDamage(new Damage(1, Damage.newActivationId(), DamageSource.EXPLOSION));
        assertEquals(Player.START_LIVES, world.player().lives());
        assertEquals(Player.START_LIVES - 1, world.player(1).orElseThrow().lives());
    }

    // --- Rule 2: same map, same enemies ---

    @Test
    void rule2EnemiesHurtAndChaseEitherPlayer() {
        GameWorld world = twoPlayers(new Position(3, 0), "P...");
        Position at = new Position(2, 0);
        NormalEnemy enemy = new NormalEnemy(at, new PatrolBehavior(List.of(at, new Position(3, 0))));
        world.add(enemy);
        new EnemySystem().update(world, DT);
        assertEquals(Player.START_LIVES - 1, world.player(1).orElseThrow().lives());
        assertEquals(Player.START_LIVES, world.player().lives());

        assertEquals(world.player(1).orElseThrow(), world.closestLivingPlayer(new Position(3, 0)));
        assertEquals(world.player(), world.closestLivingPlayer(new Position(0, 0)));
        world.player(1).orElseThrow().deactivate();
        assertEquals(world.player(), world.closestLivingPlayer(new Position(3, 0)));
    }

    // --- Rule 3: both place bombs ---

    @Test
    void rule3BothPlayersPlaceTheirOwnBombs() {
        GameWorld world = twoPlayers(new Position(3, 0), "P...");
        command(world, 0, Action.PLACE_BOMB);
        command(world, 1, Action.PLACE_BOMB);
        command(world, 1, Action.PLACE_BOMB); // second one refused: capacity 1 per player
        List<Bomb> placed = world.entities(Bomb.class);
        assertEquals(2, placed.size());
        assertEquals(world.player(), world.firstAt(new Position(0, 0), Bomb.class).orElseThrow().owner());
        assertEquals(world.player(1).orElseThrow(),
                world.firstAt(new Position(3, 0), Bomb.class).orElseThrow().owner());
        assertEquals(1, world.player().activeBombs());
        assertEquals(1, world.player(1).orElseThrow().activeBombs());
    }

    // --- Rule 4: power-up effect for the collector only ---

    @Test
    void rule4PowerUpOnlyHelpsTheOneWhoTookIt() {
        GameWorld world = twoPlayers(new Position(3, 0), "P...");
        world.add(new PowerUp(new Position(3, 0), PowerUpType.FIRE_UP));
        new PowerUpSystem().update(world, DT);
        assertEquals(Player.START_BLAST_RANGE + 1, world.player(1).orElseThrow().blastRange());
        assertEquals(Player.START_BLAST_RANGE, world.player().blastRange());
    }

    // --- Rule 5: shared score and timer ---

    @Test
    void rule5ScoreAndTimerAreShared() {
        GameWorld world = twoPlayers(new Position(1, 0), "P.X");
        ScoreSystem.attachTo(world);
        world.addScore(100);
        world.reduceTime(100);
        world.player(1).orElseThrow().takeDamage(new Damage(1, Damage.newActivationId(), DamageSource.EXPLOSION));
        world.player(1).orElseThrow().moveTo(new Position(2, 0));
        new WinLoseSystem().update(world, DT);
        assertEquals(GameState.WIN, world.state());
        // 100 + 100 per life of both players (3 + 2) + 10 per second left (200)
        assertEquals(100 + 500 + 2000, world.score());
    }

    // --- Rule 6: explosions hurt both, owner included ---

    @Test
    void rule6ExplosionHurtsBothPlayersIncludingTheOwner() {
        GameWorld world = twoPlayers(new Position(2, 0), "P...");
        NormalBomb bomb = new NormalBomb(new Position(1, 0), world.player());
        world.add(bomb);
        world.player().bombPlaced();
        bomb.trigger();
        new ExplosionSystem().update(world, DT);
        assertEquals(Player.START_LIVES - 1, world.player().lives());
        assertEquals(Player.START_LIVES - 1, world.player(1).orElseThrow().lives());
    }

    // --- Rule 7: LOSE at time 0 or when every player is out of lives ---

    @Test
    void rule7LoseOnlyWhenEveryPlayerIsOutOfLives() {
        GameWorld world = twoPlayers(new Position(1, 0), "P...");
        LifeSystem lives = new LifeSystem();
        WinLoseSystem winLose = new WinLoseSystem();

        outOfLives(world.player());
        lives.update(world, DT);
        winLose.update(world, DT);
        assertEquals(GameState.PLAYING, world.state());
        assertFalse(world.player().isActive(), "a player out of lives leaves the map");
        command(world, 0, Action.MOVE_RIGHT);
        assertEquals(new Position(0, 0), world.player().position(), "and takes no more commands");
        command(world, 1, Action.MOVE_RIGHT);
        assertEquals(new Position(2, 0), world.player(1).orElseThrow().position(), "the other plays on");

        outOfLives(world.player(1).orElseThrow());
        lives.update(world, DT);
        winLose.update(world, DT);
        assertEquals(GameState.LOSE, world.state());
    }

    @Test
    void rule7LoseWhenTheTimerEnds() {
        GameWorld world = twoPlayers(new Position(1, 0), "P...");
        world.reduceTime(300);
        new WinLoseSystem().update(world, DT);
        assertEquals(GameState.LOSE, world.state());
    }

    // --- Rule 8: WIN when one living player reaches the open exit ---

    @Test
    void rule8WinWhenEitherLivingPlayerReachesTheOpenExit() {
        GameWorld world = twoPlayers(new Position(1, 0), "P.X");
        world.player(1).orElseThrow().moveTo(new Position(2, 0));
        new WinLoseSystem().update(world, DT);
        assertEquals(GameState.WIN, world.state());
    }

    @Test
    void rule8NoWinWhileAnEnemyIsLeft() {
        GameWorld world = twoPlayers(new Position(1, 0), "P.X.");
        Position at = new Position(3, 0);
        world.add(new NormalEnemy(at, new PatrolBehavior(List.of(at))));
        world.player(1).orElseThrow().moveTo(new Position(2, 0));
        new WinLoseSystem().update(world, DT);
        assertEquals(GameState.PLAYING, world.state());
    }

    @Test
    void onePlayerGameIsUnchanged() {
        GameWorld world = TestWorlds.fromAscii("P..");
        assertEquals(Optional.empty(), world.player(1));
        outOfLives(world.player());
        new LifeSystem().update(world, DT);
        assertTrue(world.player().isActive(), "a lone player stays drawn on the LOSE screen");
        new WinLoseSystem().update(world, DT);
        assertEquals(GameState.LOSE, world.state());
        assertNotEquals(EntityKind.PLAYER_TWO, world.player().kind());
    }
}
