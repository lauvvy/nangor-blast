package nangorblast.app;

import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import java.util.concurrent.BlockingQueue;
import nangorblast.core.GameState;
import nangorblast.core.InvalidMapException;
import nangorblast.core.Position;
import nangorblast.engine.CommandHandler;
import nangorblast.engine.GameFlow;
import nangorblast.engine.GameLoop;
import nangorblast.engine.GameSystem;
import nangorblast.engine.LifeSystem;
import nangorblast.engine.PlayerSystem;
import nangorblast.engine.RunStats;
import nangorblast.engine.SnapshotBuilder;
import nangorblast.engine.TimerSystem;
import nangorblast.engine.WinLoseSystem;
import nangorblast.engine.bomb.BombSystem;
import nangorblast.engine.bomb.ExplosionSystem;
import nangorblast.engine.bomb.PowerUpSystem;
import nangorblast.engine.bomb.ScoreSystem;
import nangorblast.engine.enemy.BossSystem;
import nangorblast.engine.enemy.EnemySystem;
import nangorblast.engine.hazard.HazardSystem;
import nangorblast.input.Command;
import nangorblast.mapio.GameConfig;
import nangorblast.model.GameWorld;
import nangorblast.model.Player;

/** The composition root. Each member registers a system with one line in {@link #systems}. */
public final class GameFactory {

    public static final Path KEY_BINDINGS = ConfigPaths.file("keybindings.properties");
    public static final Path MAP_FILE = ConfigPaths.file("maps", "red-mountain.txt");

    private GameFactory() {
    }

    /** A new Red Mountain world in the MENU state. */
    public static GameWorld newWorld() {
        return newWorld(1);
    }

    /** A new Red Mountain world for one or two local players. */
    public static GameWorld newWorld(int players) {
        return newWorld(MAP_FILE, "Red Mountain", new Random(), players);
    }

    /** Loads fresh file contents for every session, preserving a caller's seeded Random. */
    public static GameWorld newWorld(Path mapFile, Random random) {
        return newWorld(mapFile, "Red Mountain", random, 1);
    }

    /** Starts a local game on a named layout using the same validated loader as the CLI. */
    public static GameWorld newWorld(Path mapFile, String name, Random random, int players) {
        validatePlayerCount(players);
        return localPlayers(RedMountainWorld.load(mapFile, name, random), players);
    }

    /** Loads a saved Map Maker layout, or the default arena when no file was supplied. */
    public static GameWorld newWorld(int players, Path map) {
        if (map == null) {
            return newWorld(players);
        }
        validatePlayerCount(players);
        return localPlayers(loadMap(map), players);
    }

    /** Loads a validated saved layout with the Map Maker enemy strategy. */
    public static GameWorld loadMap(Path map) {
        return RedMountainWorld.loadCustom(map);
    }

    private static void validatePlayerCount(int players) {
        if (players != 1 && players != 2) {
            throw new IllegalArgumentException("Nangor Blast is for 1 or 2 players, got " + players);
        }
    }

    private static GameWorld localPlayers(GameWorld world, int players) {
        if (players == 2) {
            addSecondPlayer(world);
        }
        return world;
    }

    /** Adds player two on the free tile closest to player one's spawn point. */
    public static void addSecondPlayer(GameWorld world) {
        Player first = world.player();
        Player probe = new Player(first.spawn(), 1, first.baseSpeed(), first.startLives());
        Position spawn = LifeSystem.freeTileNear(world, probe, first.spawn())
                .orElseThrow(() -> new InvalidMapException("No free tile for player two near " + first.spawn()));
        world.addPlayer(new Player(spawn, 1, first.baseSpeed(), first.startLives()));
    }

    /**
     * The game loop for one session: fresh systems with the menus of {@code flow}. Restart
     * calls this again with a new world, so no system keeps state from the last game.
     */
    public static GameLoop newLoop(GameWorld world, BlockingQueue<Command> commands, GameFlow flow) {
        return newLoop(world, commands, flow, new LifeSystem());
    }

    /** With the caller's {@link LifeSystem} (the GUI sets its own respawn protection). */
    static GameLoop newLoop(GameWorld world, BlockingQueue<Command> commands, GameFlow flow, LifeSystem lives) {
        return newLoop(world, commands, flow, lives, RedMountainWorld.readConfig());
    }

    /** With an explicit configuration (M-05): tick rate and bomb fuses. */
    static GameLoop newLoop(GameWorld world, BlockingQueue<Command> commands, GameFlow flow, GameConfig config) {
        return newLoop(world, commands, flow, new LifeSystem(), config);
    }

    static GameLoop newLoop(GameWorld world, BlockingQueue<Command> commands, GameFlow flow, LifeSystem lives,
                            GameConfig config) {
        RunStats stats = RunStats.listenTo(world);
        flow.setSummary(stats::lines);
        PlayerSystem players = new PlayerSystem();
        BombSystem bombs = new BombSystem(config.normalFuseSeconds(), config.pumpedFuseSeconds());
        ScoreSystem.attachTo(world);
        return new GameLoop(world, commands, handlers(players, flow, bombs), systems(players, bombs, lives),
                config.ticksPerSecond(), GameLoop.DEFAULT_MAX_CATCH_UP_TICKS, System::nanoTime,
                w -> {
                    var panel = flow.panel();
                    if (panel != null && (w.state() == GameState.WIN || w.state() == GameState.LOSE)) {
                        panel = panel.withRoundStats(stats.snapshot());
                    }
                    return SnapshotBuilder.build(w).withPanel(panel);
                });
    }

    /** Every command handler. {@code players} is the same instance passed to {@link #systems}. */
    public static List<CommandHandler> handlers(PlayerSystem players, GameFlow flow) {
        return handlers(players, flow, new BombSystem());
    }

    public static List<CommandHandler> handlers(PlayerSystem players, GameFlow flow, BombSystem bombs) {
        return List.of(flow, players, bombs);
    }

    /** Every system, in tick order (ARCHITECTURE.md, "Order of work inside one tick"). */
    public static List<GameSystem> systems(PlayerSystem players) {
        return systems(players, new BombSystem());
    }

    public static List<GameSystem> systems(PlayerSystem players, BombSystem bombs) {
        return systems(players, bombs, new LifeSystem());
    }

    private static List<GameSystem> systems(PlayerSystem players, BombSystem bombs, LifeSystem lives) {
        return List.of(
                players, // 1
                new EnemySystem(),
                new BossSystem(),
                bombs, // 3, then ExplosionSystem
                new ExplosionSystem(),
                new HazardSystem(), // 4
                new PowerUpSystem(), // 5
                lives, // 5b, after every damage source
                new TimerSystem(), // 6
                new WinLoseSystem() // 7
        );
    }
}
