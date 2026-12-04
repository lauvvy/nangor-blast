package nangorblast.mapio;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import nangorblast.core.ConfigLoadException;
import nangorblast.core.Position;
import nangorblast.model.Player;

public final class GameConfig {
    private static final int ENEMY_COUNT = 5;

    private final Properties properties;
    private final Map<Integer, List<Position>> patrolPaths = new HashMap<>();
    private final Set<Integer> chaseEnemyIds = new HashSet<>();
    private final double playerSpeed;
    private final double timeLimit;
    private final int ticksPerSecond;
    private final int startLives;
    private final double enemySpeed;
    private final double normalFuseSeconds;
    private final double pumpedFuseSeconds;
    private final double dropChance;
    private final double lavaDormantSeconds;
    private final double lavaWarningSeconds;
    private final double lavaEruptingSeconds;

    private GameConfig(Properties properties) {
        this.properties = properties;
        playerSpeed = requireDouble("player.speed");
        timeLimit = requireDouble("game.timeLimitSeconds");
        ticksPerSecond = requirePositiveInt("game.ticksPerSecond");
        startLives = requireIntInRange("player.startLives", 1, Player.MAX_LIVES);
        enemySpeed = requireDouble("enemy.speed");
        normalFuseSeconds = requireDouble("bomb.normalFuseSeconds");
        pumpedFuseSeconds = requireDouble("bomb.pumpedFuseSeconds");
        dropChance = requireProbability("powerUp.dropChance");
        lavaDormantSeconds = requireDouble("lava.dormantSeconds");
        lavaWarningSeconds = requireDouble("lava.warningSeconds");
        lavaEruptingSeconds = requireDouble("lava.eruptingSeconds");

        String ids = requiredValue("enemy.chaseIds");
        if (!ids.isEmpty()) {
            for (String token : ids.split(",", -1)) {
                int id = parseInt("enemy.chaseIds", token.trim());
                if (id < 1 || id > ENEMY_COUNT || !chaseEnemyIds.add(id)) {
                    throw invalid("enemy.chaseIds", "invalid or repeated enemy ID " + id);
                }
            }
        }

        for (int id = 1; id <= ENEMY_COUNT; id++) {
            String key = pathKey(id);
            List<Position> path = new ArrayList<>();
            for (String token : requiredValue(key).split("\\s+")) {
                String[] pair = token.split(",", -1);
                if (pair.length != 2) {
                    throw invalid(key, "expected col, row, got '" + token + "'");
                }

                int col = parseInt(key, pair[0]);
                int row = parseInt(key, pair[1]);
                if (col < 0 || row < 0) {
                    throw invalid(key, "negative coordinate " + token);
                }
                Position next = new Position(col, row);
                if (!path.isEmpty()) {
                    Position previous = path.get(path.size() - 1);
                    long distance = Math.abs((long) previous.col() - col)
                            + Math.abs((long) previous.row() - row);
                    if (distance != 1) {
                        throw invalid(key, "non-adjacent step " + previous + " to " + next);
                    }
                }
                if (path.contains(next)) {
                    throw invalid(key, "repeated position " + next);
                }
                path.add(next);
            }
            if (path.size() < 2) {
                throw invalid(key, "expected at least two patrol positions");
            }
            patrolPaths.put(id, List.copyOf(path));
        }
    }

    public static GameConfig load(Path file) {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException | IllegalArgumentException ex) {
            throw new ConfigLoadException("Cannot read " + file + ": " + ex.getMessage(), ex);
        }
        return new GameConfig(properties);
    }

    public double requireDouble(String key) {
        String raw = requiredValue(key);
        try {
            double value = Double.parseDouble(raw);
            if (Double.isFinite(value) && value > 0) {
                return value;
            }
        } catch (NumberFormatException ex) {
            throw invalid(key, "invalid number '" + raw + "'");
        }
        throw invalid(key, "expected a finite positive number");
    }

    private int requirePositiveInt(String key) {
        int value = parseInt(key, requiredValue(key));
        if (value < 1) {
            throw invalid(key, "expected a positive integer");
        }
        return value;
    }

    private int requireIntInRange(String key, int min, int max) {
        int value = parseInt(key, requiredValue(key));
        if (value < min || value > max) {
            throw invalid(key, "expected an integer between " + min + " and " + max);
        }
        return value;
    }

    private double requireProbability(String key) {
        String raw = requiredValue(key);
        try {
            double value = Double.parseDouble(raw);
            if (Double.isFinite(value) && value >= 0 && value <= 1) {
                return value;
            }
        } catch (NumberFormatException ex) {
            throw invalid(key, "invalid probability '" + raw + "'");
        }
        throw invalid(key, "expected a probability between 0 and 1");
    }

    public double playerSpeed() {
        return playerSpeed;
    }

    public double enemySpeed() {
        return enemySpeed;
    }

    public double dropChance() {
        return dropChance;
    }

    public double timeLimit() {
        return timeLimit;
    }

    public int ticksPerSecond() {
        return ticksPerSecond;
    }

    public int startLives() {
        return startLives;
    }

    public double normalFuseSeconds() {
        return normalFuseSeconds;
    }

    public double pumpedFuseSeconds() {
        return pumpedFuseSeconds;
    }

    public double lavaDormantSeconds() {
        return lavaDormantSeconds;
    }

    public double lavaWarningSeconds() {
        return lavaWarningSeconds;
    }

    public double lavaEruptingSeconds() {
        return lavaEruptingSeconds;
    }

    List<Position> patrolPath(int id) {
        return patrolPaths.get(id);
    }

    boolean isChaseEnemy(int id) {
        return chaseEnemyIds.contains(id);
    }

    int enemyIdAt(Position spawn) {
        for (var entry : patrolPaths.entrySet()) {
            if (entry.getValue().get(0).equals(spawn)) {
                return entry.getKey();
            }
        }
        throw invalid("enemy.*.path", "no configured route starts at " + spawn);
    }

    void validateRoutes(List<String> rows) {
        int id = 0;
        for (int row = 0; row < rows.size(); row++) {
            for (int col = 0; col < rows.get(row).length(); col++) {
                if (rows.get(row).charAt(col) != 'E') {
                    continue;
                }
                id++;
                List<Position> path = patrolPaths.get(id);
                Position spawn = new Position(col, row);
                if (path == null || !path.get(0).equals(spawn)) {
                    throw invalid(pathKey(id), "route must start at " + spawn);
                }
                for (int step = 1; step < path.size(); step++) {
                    Position tile = path.get(step);
                    if (tile.row() >= rows.size()
                            || tile.col() >= rows.get(tile.row()).length()
                            || ".HX".indexOf(rows.get(tile.row()).charAt(tile.col())) < 0) {
                        throw invalid(pathKey(id), "route enters a blocked or missing tile " + tile);
                    }
                }
            }
        }
        if (id != ENEMY_COUNT) {
            throw invalid("enemy.*.path", "expected five E spawns, found " + id);
        }
    }

    private String requiredValue(String key) {
        String value = properties.getProperty(key);
        if (value == null) {
            throw invalid(key, "missing property");
        }
        return value.trim();
    }

    private static int parseInt(String key, String raw) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            throw invalid(key, "invalid integer '" + raw + "'");
        }
    }

    private static String pathKey(int id) {
        return "enemy." + id + ".path";
    }

    private static ConfigLoadException invalid(String key, String detail) {
        return new ConfigLoadException(key + ": " + detail);
    }
}
