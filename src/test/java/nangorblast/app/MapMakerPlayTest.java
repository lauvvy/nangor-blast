package nangorblast.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import nangorblast.core.GameState;
import nangorblast.core.InvalidMapException;
import nangorblast.core.MapRule;
import nangorblast.core.Position;
import nangorblast.editor.MapEditor;
import nangorblast.editor.MapMakerSession;
import nangorblast.engine.GameSystem;
import nangorblast.engine.PlayerSystem;
import nangorblast.engine.bomb.BombSystem;
import nangorblast.input.Action;
import nangorblast.input.Command;
import nangorblast.model.GameWorld;
import nangorblast.model.block.DestructibleBlock;
import nangorblast.model.boss.Hades;
import nangorblast.model.enemy.NormalEnemy;
import nangorblast.model.map.LavaTile;
import nangorblast.model.powerup.PowerUp;
import nangorblast.model.powerup.PowerUpType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** X-03: a map saved by the Map Maker loads with real entities and can be played. */
class MapMakerPlayTest {

    private static final double DT = 0.05;

    @TempDir
    Path temporary;

    /** Red Mountain with two power-ups added, saved through the Map Maker. */
    private Path savedMap() throws Exception {
        Path file = temporary.resolve("custom.txt");
        MapEditor editor = MapEditor.open(Path.of("config", "maps", "red-mountain.txt"));
        MapMakerSession session = new MapMakerSession(editor, file);
        session.handle("RIGHT");
        session.handle("h");                  // Heart at (2,1)
        session.handle("DOWN");
        session.handle("DOWN");
        session.handle("+");                  // Bomb Up at (2,3)
        session.handle("ENTER");
        assertTrue(session.isSaved(), session.message());
        return file;
    }

    @Test
    void aSavedMapLoadsWithRealEnemiesBossLavaAndPowerUps() throws Exception {
        GameWorld world = GameFactory.loadMap(savedMap());
        assertEquals("custom", world.mapName());
        assertEquals(GameState.MENU, world.state());
        assertEquals(new Position(1, 1), world.player().spawn());
        assertEquals(5, world.entities(NormalEnemy.class).size());
        assertEquals(1, world.entities(Hades.class).size());
        assertEquals(8, world.entities(LavaTile.class).size());
        assertEquals(4, world.entities(DestructibleBlock.class).size());
        List<PowerUp> powerUps = world.entities(PowerUp.class);
        assertEquals(2, powerUps.size());
        assertEquals(PowerUpType.HEART, world.firstAt(new Position(2, 1), PowerUp.class).orElseThrow().type());
        assertEquals(PowerUpType.BOMB_UP, world.firstAt(new Position(2, 3), PowerUp.class).orElseThrow().type());
    }

    @Test
    void aSavedMapCanBePlayedWithTheRealSystems() throws Exception {
        GameWorld world = GameFactory.newWorld(1, savedMap());
        world.setState(GameState.PLAYING);
        PlayerSystem players = new PlayerSystem();
        BombSystem bombs = new BombSystem();
        List<GameSystem> systems = GameFactory.systems(players);

        // Walk onto the Heart, then to (3,1), drop a bomb beside the Destructible Block at (4,1), and run.
        players.handle(world, new Command(0, Action.MOVE_RIGHT));
        tick(world, systems, 6);
        assertEquals(Player4Lives.LIVES, world.player().lives(), "the Heart was collected");
        players.handle(world, new Command(0, Action.MOVE_RIGHT));
        tick(world, systems, 6);
        assertEquals(new Position(3, 1), world.player().position());
        bombs.handle(world, new Command(0, Action.PLACE_BOMB));
        players.handle(world, new Command(0, Action.MOVE_LEFT));
        tick(world, systems, 6);
        players.handle(world, new Command(0, Action.MOVE_LEFT));
        tick(world, systems, 70); // past the 3-second fuse and the flames

        assertTrue(world.firstAt(new Position(4, 1), DestructibleBlock.class).isEmpty(),
                "a real Destructible Block was destroyed");
        assertEquals(GameState.PLAYING, world.state());
    }

    /** Lives after collecting one Heart. */
    private static final class Player4Lives {
        static final int LIVES = nangorblast.model.Player.START_LIVES + 1;
    }

    private static void tick(GameWorld world, List<GameSystem> systems, int ticks) {
        for (int i = 0; i < ticks; i++) {
            for (GameSystem system : systems) {
                system.update(world, DT);
            }
            world.removeInactive();
        }
    }

    @Test
    void twoPlayersCanPlayASavedMap() throws Exception {
        GameWorld world = GameFactory.newWorld(2, savedMap());
        assertEquals(2, world.players().size());
    }

    @Test
    void anInvalidFileIsRefusedWithItsPathAndRule() throws Exception {
        Path file = temporary.resolve("broken.txt");
        List<String> rows = new java.util.ArrayList<>(Files.readAllLines(Path.of("config", "maps", "red-mountain.txt")));
        rows.set(2, rows.get(2).replace('E', '.'));
        Files.write(file, rows);
        InvalidMapException error = assertThrows(InvalidMapException.class, () -> GameFactory.loadMap(file));
        assertEquals(MapRule.COUNTS, error.rule());
        assertTrue(error.getMessage().contains(file.toString()));
        assertEquals(1, Main.run(1, file), "the game refuses to start");
    }

    @Test
    void argumentsChooseTheMapOrTheMapMaker() {
        Main.Options plain = Main.options();
        assertEquals(1, plain.players());
        assertNull(plain.map());
        assertNull(plain.mapMaker());

        Main.Options custom = Main.options("--players", "2", "--map", "config/maps/x.txt");
        assertEquals(2, custom.players());
        assertEquals(Path.of("config/maps/x.txt"), custom.map());

        assertEquals(Path.of("m.txt"), Main.options("--map-maker", "m.txt").mapMaker());
        assertThrows(IllegalArgumentException.class, () -> Main.options("--map-maker", "m.txt", "--players", "2"));
        assertThrows(IllegalArgumentException.class, () -> Main.options("--map"));
        assertThrows(IllegalArgumentException.class, () -> Main.options("--level", "3"));
        assertFalse(Main.options("--players", "1").players() == 2);
    }
}
