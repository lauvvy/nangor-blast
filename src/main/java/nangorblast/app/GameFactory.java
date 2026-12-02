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
import nangorblast.core.InvalidMapException;
import nangorblast.core.Position;
import nangorblast.input.Command;
import nangorblast.model.GameWorld;
import nangorblast.model.Player;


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
        GameWorld world = StandInMap.redMountain(new Random());
        if (players == 2) {
            addSecondPlayer(world);
        } else if (players != 1) {
            throw new IllegalArgumentException("Nangor Blast is for 1 or 2 players, got " + players);
        }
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
