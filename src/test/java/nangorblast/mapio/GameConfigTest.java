package nangorblast.mapio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import nangorblast.core.ConfigLoadException;
import nangorblast.core.Position;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GameConfigTest {

    @TempDir
    Path temporary;

    private static Map<String, String> validProperties() {
        Map<String, String> props = new LinkedHashMap<>();
        props.put("player.speed", "4.0");
        props.put("game.timeLimitSeconds", "300");
        props.put("enemy.chaseIds", "4,5");
        props.put("enemy.1.path", "11,2 11,3 12,3");
        props.put("enemy.2.path", "2,5 3,5");
        props.put("enemy.3.path", "5,7 6,7 7,7");
        props.put("enemy.4.path", "1,8 2,8 3,8");
        props.put("enemy.5.path", "12,8 11,8 10,8");
        props.put("game.ticksPerSecond", "20");
        props.put("player.startLives", "3");
        props.put("enemy.speed", "2.0");
        props.put("bomb.normalFuseSeconds", "3.0");
        props.put("bomb.pumpedFuseSeconds", "4.5");
        props.put("powerUp.dropChance", "0.30");
        props.put("lava.dormantSeconds", "3.0");
        props.put("lava.warningSeconds", "1.0");
        props.put("lava.eruptingSeconds", "1.0");
        return props;
    }

    private Path writeConfig(String name, Map<String, String> props) throws IOException {
        Path file = temporary.resolve(name);
        String body = props.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining("\n"));
        Files.writeString(file, body + "\n", StandardCharsets.UTF_8);
        return file;
    }

    @Test
    void loadsShippedGameProperties() {
        GameConfig config = GameConfig.load(Path.of("config", "game.properties"));
        assertEquals(4.0, config.playerSpeed());
        assertEquals(300.0, config.timeLimit());
        assertEquals(20, config.ticksPerSecond());
        assertEquals(3, config.startLives());
        assertEquals(2.0, config.enemySpeed());
        assertEquals(3.0, config.normalFuseSeconds());
        assertEquals(4.5, config.pumpedFuseSeconds());
        assertEquals(0.30, config.dropChance());
        assertEquals(3.0, config.lavaDormantSeconds());
        assertEquals(1.0, config.lavaWarningSeconds());
        assertEquals(1.0, config.lavaEruptingSeconds());
        assertFalse(config.isChaseEnemy(1));
        assertFalse(config.isChaseEnemy(2));
        assertFalse(config.isChaseEnemy(3));
        assertTrue(config.isChaseEnemy(4));
        assertTrue(config.isChaseEnemy(5));
        assertEquals(List.of(new Position(11, 2), new Position(11, 3), new Position(12, 3)),
                config.patrolPath(1));
    }

    @Test
    void missingPropertyThrowsConfigLoadExceptionNamingKey() throws IOException {
        Map<String, String> props = validProperties();
        props.remove("bomb.normalFuseSeconds");
        Path file = writeConfig("missing.properties", props);

        ConfigLoadException ex = assertThrows(ConfigLoadException.class, () -> GameConfig.load(file));
        assertTrue(ex.getMessage().contains("bomb.normalFuseSeconds"), ex.getMessage());
    }

    @Test
    void invalidNumericAndRangeValuesNameTheirKey() throws IOException {
        assertInvalidValue("player.speed", "0");
        assertInvalidValue("game.timeLimitSeconds", "-10");
        assertInvalidValue("game.ticksPerSecond", "0");
        assertInvalidValue("player.startLives", "0");
        assertInvalidValue("player.startLives", "6");
        assertInvalidValue("enemy.speed", "fast");
        assertInvalidValue("bomb.normalFuseSeconds", "-1.0");
        assertInvalidValue("bomb.pumpedFuseSeconds", "NaN");
        assertInvalidValue("powerUp.dropChance", "-0.1");
        assertInvalidValue("powerUp.dropChance", "1.1");
        assertInvalidValue("lava.dormantSeconds", "0");
        assertInvalidValue("lava.warningSeconds", "-0.5");
        assertInvalidValue("lava.eruptingSeconds", "0");
    }

    @Test
    void invalidChaseIdsAndPatrolPathsNameTheirKey() throws IOException {
        assertInvalidValue("enemy.chaseIds", "4,4");
        assertInvalidValue("enemy.chaseIds", "6");
        assertInvalidValue("enemy.1.path", "11,2");
        assertInvalidValue("enemy.1.path", "11,2 13,2");
        assertInvalidValue("enemy.1.path", "11,2 11,3 11,2");
    }

    @Test
    void unreadableFileThrowsConfigLoadException() {
        Path missing = temporary.resolve("does-not-exist.properties");
        ConfigLoadException ex = assertThrows(ConfigLoadException.class, () -> GameConfig.load(missing));
        assertTrue(ex.getMessage().contains(missing.toString()), ex.getMessage());
    }

    private void assertInvalidValue(String key, String badValue) throws IOException {
        Map<String, String> props = validProperties();
        props.put(key, badValue);
        Path file = writeConfig(key.replace('.', '_') + ".properties", props);
        ConfigLoadException ex = assertThrows(ConfigLoadException.class, () -> GameConfig.load(file),
                "Expected failure for " + key + "=" + badValue);
        assertTrue(ex.getMessage().contains(key),
                "Expected key '" + key + "' in message: " + ex.getMessage());
    }
}
