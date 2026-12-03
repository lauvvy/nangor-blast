package nangorblast.app;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import nangorblast.core.Direction;
import nangorblast.core.GameState;
import nangorblast.core.InvalidMapException;
import nangorblast.core.Position;
import nangorblast.mapio.EntityFactory;
import nangorblast.mapio.MapLoader;
import nangorblast.model.GameWorld;
import nangorblast.model.boss.Hades;
import nangorblast.model.enemy.ChaseBehavior;
import nangorblast.model.enemy.NormalEnemy;
import nangorblast.model.enemy.PatrolBehavior;
import nangorblast.model.map.LavaTile;

/** Loads validated arenas with the runtime entities used on Red Mountain. */
final class RedMountainWorld {

    private RedMountainWorld() {
    }

    static GameWorld load(Path file, String name, Random random) {
        // Filled before parse invokes the creators. Each PatrolBehavior copies its path.
        List<String> rows = new ArrayList<>();
        EntityFactory entities = new EntityFactory(GameFactory.PLAYER_SPEED,
                position -> new NormalEnemy(position, new PatrolBehavior(initialPatrol(rows, position))),
                Hades::new, LavaTile::new);
        MapLoader loader = new MapLoader(entities, GameFactory.TIME_LIMIT);
        rows.addAll(loader.readRows(file));
        try {
            GameWorld world = loader.parse(name, rows, random);
            world.setState(GameState.MENU);
            return world;
        } catch (InvalidMapException ex) {
            throw new InvalidMapException("Invalid map file '" + file + "': " + ex.getMessage(), ex);
        }
    }

    static GameWorld loadCustom(Path map) {
        return menu(customLoader().load(map, new Random()));
    }

    static GameWorld preview(String name, List<String> rows) {
        return menu(customLoader().parse(name, rows, new Random()));
    }

    private static MapLoader customLoader() {
        EntityFactory entities = new EntityFactory(GameFactory.PLAYER_SPEED,
                position -> new NormalEnemy(position, new ChaseBehavior(new PatrolBehavior(List.of(position)))),
                Hades::new, LavaTile::new);
        return new MapLoader(entities, GameFactory.TIME_LIMIT);
    }

    private static GameWorld menu(GameWorld world) {
        world.setState(GameState.MENU);
        return world;
    }

    /**
     * Bootstrap route data until M-05 supplies explicit patrol paths and the Chase split.
     * Pick a free adjacent terrain cell; the real PatrolBehavior handles movement and turns.
     * A boxed-in enemy keeps a one-cell path until its surroundings become configurable.
     */
    private static List<Position> initialPatrol(List<String> rows, Position spawn) {
        for (Direction direction : Direction.values()) {
            Position next = spawn.translate(direction);
            if (next.row() < 0 || next.row() >= rows.size() || next.col() < 0) {
                continue;
            }
            String line = rows.get(next.row());
            if (next.row() == 0 && line.startsWith("\uFEFF")) {
                line = line.substring(1);
            }
            if (next.col() < line.length() && ".HX".indexOf(line.charAt(next.col())) >= 0) {
                return List.of(spawn, next);
            }
        }
        return List.of(spawn);
    }

}
