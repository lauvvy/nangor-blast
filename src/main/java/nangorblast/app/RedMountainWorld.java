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
import nangorblast.mapio.GameConfig;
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

    private static boolean isRedMountain(Path file) {
        return file.toAbsolutePath().normalize()
                .equals(GameFactory.MAP_FILE.toAbsolutePath().normalize());
    }

    static GameWorld load(Path file, String name, Random random) {
        return load(file, name, random, readConfig());
    }

    static GameWorld load(Path file, String name, Random random, GameConfig config) {
        List<String> rows = new ArrayList<>();

        EntityFactory entities;
        if (isRedMountain(file)) {
            entities = new EntityFactory(config, Hades::new, lavaFactory(config));
        } else {
            entities = new EntityFactory(config.playerSpeed(), config.startLives(),
                    position -> new NormalEnemy(position,
                            new PatrolBehavior(initialPatrol(rows, position)),
                            config.enemySpeed()),
                    Hades::new, lavaFactory(config));
        }

        MapLoader loader = new MapLoader(entities, config.timeLimit());
        rows.addAll(loader.readRows(file));
        try {
            return menu(loader.parse(name, rows, random), config);
        } catch (InvalidMapException ex) {
            throw new InvalidMapException("Invalid map file '" + file + "': " + ex.getMessage(), ex);
        }
    }

    static GameWorld loadCustom(Path file) {
        return loadCustom(file, readConfig());
    }

    static GameWorld loadCustom(Path file, GameConfig config) {
        if (isRedMountain(file)) {
            return load(file, "Red Mountain", new Random(), config);
        }

        return menu(customLoader(config).load(file, new Random()), config);
    }

    static GameWorld preview(String name, List<String> rows) {
        GameConfig config = readConfig();
        return menu(customLoader(config).parse(name, rows, new Random()), config);
    }

    static GameConfig readConfig() {
        return GameConfig.load(ConfigPaths.file("game.properties"));
    }

    private static java.util.function.Function<Position, LavaTile> lavaFactory(GameConfig config) {
        return position -> new LavaTile(position,
                config.lavaDormantSeconds(),
                config.lavaWarningSeconds(),
                config.lavaEruptingSeconds());
    }

    private static MapLoader customLoader(GameConfig config) {
        EntityFactory entities = new EntityFactory(config.playerSpeed(), config.startLives(),
                position -> new NormalEnemy(position,
                        new ChaseBehavior(new PatrolBehavior(List.of(position))),
                        config.enemySpeed()),
                Hades::new, lavaFactory(config));
        return new MapLoader(entities, config.timeLimit());
    }

    private static GameWorld menu(GameWorld world, GameConfig config) {
        world.setPowerUpDropChance(config.dropChance());
        world.setState(GameState.MENU);
        return world;
    }

    /**
     * Picks a neighboring patrol tile for layouts without configured Red Mountain routes.
     * An enemy with no available neighboring tile stays at its spawn.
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
