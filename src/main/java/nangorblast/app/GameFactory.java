package nangorblast.app;

import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import java.util.concurrent.BlockingQueue;
import nangorblast.engine.CommandHandler;
import nangorblast.engine.enemy.EnemySystem;
import nangorblast.engine.enemy.BossSystem;
import nangorblast.engine.GameFlow;
import nangorblast.engine.GameLoop;
import nangorblast.engine.GameSystem;
import nangorblast.engine.LifeSystem;
import nangorblast.engine.PlayerSystem;
import nangorblast.engine.RunStats;     // Bonus
import nangorblast.engine.SnapshotBuilder;
import nangorblast.engine.TimerSystem;
import nangorblast.engine.WinLoseSystem;
import nangorblast.engine.bomb.BombSystem;
import nangorblast.engine.bomb.ExplosionSystem;
import nangorblast.engine.bomb.PowerUpSystem;
import nangorblast.engine.bomb.ScoreSystem;
import nangorblast.engine.hazard.HazardSystem;
import nangorblast.core.GameState;
import nangorblast.core.InvalidMapException;
import nangorblast.core.Position;
import nangorblast.input.Command;
import nangorblast.mapio.EntityFactory;
import nangorblast.mapio.MapLoader;
import nangorblast.model.GameWorld;
import nangorblast.model.Player;
import nangorblast.model.boss.Hades;
import nangorblast.model.enemy.ChaseBehavior;
import nangorblast.model.enemy.NormalEnemy;
import nangorblast.model.enemy.PatrolBehavior;
import nangorblast.model.map.LavaTile;


/** The composition root. Each member registers a system with one line in {@link #systems}. */
public final class GameFactory {

    public static final Path KEY_BINDINGS = Path.of("config", "keybindings.properties");

    private GameFactory() {
    }

    /** A new Red Mountain world in the MENU state. */
    public static GameWorld newWorld() {
        return newWorld(1);
    }

    /** A new world for one or two players (B04). The second player starts beside the first. */
    public static GameWorld newWorld(int players) {
        return newWorld(players, null);
    }

    /**
     * A new world for one or two players, from {@code map} when given (a file made with the
     * Map Maker, B03), otherwise the built-in Red Mountain. Starts in the MENU state.
     */
    public static GameWorld newWorld(int players, Path map) {
        GameWorld world = map == null ? StandInMap.redMountain(new Random()) : loadMap(map);
        if (players == 2) {
            addSecondPlayer(world);
        } else if (players != 1) {
            throw new IllegalArgumentException("Nangor Blast is for 1 or 2 players, got " + players);
        }
        return world;
    }

    /**
     * Loads and validates a map file with the real entities: chasing Normal Enemies that
     * stand on their spawn until a player comes near, Hades, and Lava Tiles. An invalid file
     * gives an {@link InvalidMapException} naming the path and the failed rule.
     */
    public static GameWorld loadMap(Path file) {
        EntityFactory entities = new EntityFactory(StandInMap.PLAYER_SPEED,
                position -> new NormalEnemy(position, new ChaseBehavior(new PatrolBehavior(List.of(position)))),
                Hades::new, LavaTile::new);
        GameWorld world = new MapLoader(entities, StandInMap.TIME_LIMIT).load(file);
        world.setState(GameState.MENU);
        return world;
    }

    /** Adds player two on the free tile closest to player one's spawn point. */
    public static void addSecondPlayer(GameWorld world) {
        Player first = world.player();
        Player probe = new Player(first.spawn(), 1, first.baseSpeed());
        Position spawn = LifeSystem.freeTileNear(world, probe, first.spawn())
                .orElseThrow(() -> new InvalidMapException("No free tile for player two near " + first.spawn()));
        world.addPlayer(new Player(spawn, 1, first.baseSpeed()));
    }

    /**
     * The game loop for one session: fresh systems with the menus of {@code flow}. Restart
     * calls this again with a new world, so no system keeps state from the last game.
     */
    public static GameLoop newLoop(GameWorld world, BlockingQueue<Command> commands, GameFlow flow) {
        RunStats stats = RunStats.listenTo(world);  // Bonus   
        flow.setSummary(stats::lines);              // Bonus
        PlayerSystem players = new PlayerSystem();
        ScoreSystem.attachTo(world); // F08, event driven
        return new GameLoop(world, commands, handlers(players, flow), systems(players),
                GameLoop.DEFAULT_TICKS_PER_SECOND, GameLoop.DEFAULT_MAX_CATCH_UP_TICKS, System::nanoTime,
                w -> SnapshotBuilder.build(w).withPanel(flow.panel()));
    }

    /** Every command handler. {@code players} is the same instance passed to {@link #systems}. */
    public static List<CommandHandler> handlers(PlayerSystem players, GameFlow flow) {
        return List.of(flow, players, new BombSystem());
    }

    /** Every system, in tick order (ARCHITECTURE.md, "Order of work inside one tick"). */
    public static List<GameSystem> systems(PlayerSystem players) {
        return List.of(
                players, // 1
                new EnemySystem(),
                new BossSystem(),
                new BombSystem(), // 3, then ExplosionSystem
                new ExplosionSystem(),
                new HazardSystem(), // 4
                new PowerUpSystem(), // 5
                new LifeSystem(), // 5b, after every damage source
                new TimerSystem(), // 6
                new WinLoseSystem() // 7
        );
    }
}
