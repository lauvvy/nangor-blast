package nangorblast.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.LinkedBlockingQueue;
import nangorblast.core.BombType;
import nangorblast.core.EntityKind;
import nangorblast.core.GameState;
import nangorblast.core.InvalidMapException;
import nangorblast.core.PlayerDamaged;
import nangorblast.core.Position;
import nangorblast.engine.GameFlow;
import nangorblast.engine.GameLoop;
import nangorblast.engine.LifeSystem;
import nangorblast.engine.bomb.BombSystem;
import nangorblast.engine.enemy.EnemySystem;
import nangorblast.input.Action;
import nangorblast.input.Command;
import nangorblast.mapio.GameConfig;
import nangorblast.model.Damage;
import nangorblast.model.DamageSource;
import nangorblast.model.Exit;
import nangorblast.model.GameWorld;
import nangorblast.model.Player;
import nangorblast.model.block.DestructibleBlock;
import nangorblast.model.block.IndestructibleBlock;
import nangorblast.model.bomb.Bomb;
import nangorblast.model.boss.Boss;
import nangorblast.model.boss.Hades;
import nangorblast.model.enemy.ChaseBehavior;
import nangorblast.model.enemy.NormalEnemy;
import nangorblast.model.enemy.PatrolBehavior;
import nangorblast.model.explosion.Explosion;
import nangorblast.model.map.LavaState;
import nangorblast.model.map.LavaTile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RedMountainWorldTest {

    @TempDir
    Path temporary;

    @Test
    void defaultWorldLoadsTheFileWithProductionActorsBlocksAndFreshInitialState() {
        Random random = new Random(42);
        GameWorld world = GameFactory.newWorld(GameFactory.MAP_FILE, random);
        assertEquals("Red Mountain", world.mapName());
        assertEquals(14, world.width());
        assertEquals(10, world.height());
        assertEquals(GameState.MENU, world.state());
        assertEquals(new Position(1, 1), world.player().spawn());
        assertEquals(1, world.entities(Player.class).size());
        assertEquals(5, world.entities(NormalEnemy.class).size());
        assertTrue(world.entities(NormalEnemy.class).stream().allMatch(enemy -> enemy.health() == 1));
        List<NormalEnemy> enemies = world.entities(NormalEnemy.class);

        assertEquals(3L, enemies.stream()
                .filter(enemy -> enemy.getBehavior() instanceof PatrolBehavior)
                .count());

        assertEquals(List.of(new Position(1, 8), new Position(12, 8)),
                enemies.stream()
                        .filter(enemy -> enemy.getBehavior() instanceof ChaseBehavior)
                        .map(NormalEnemy::position)
                        .sorted(java.util.Comparator.comparingInt(Position::col))
                        .toList());
        assertEquals(1, world.entities(Boss.class).size());
        Hades boss = assertInstanceOf(Hades.class, world.entities(Boss.class).get(0));
        assertEquals(new Position(9, 7), boss.position());
        assertEquals(Boss.MAX_HEALTH, boss.health());
        assertFalse(boss.isVulnerable());
        assertEquals(4, world.entities(DestructibleBlock.class).size());
        assertFalse(world.entities(IndestructibleBlock.class).isEmpty());
        assertEquals(new Position(12, 1), world.entities(Exit.class).get(0).position());
        assertFalse(world.entities(Exit.class).get(0).isOpen());
        assertEquals(8, world.map().lavaTiles().size());
        for (var lava : world.map().lavaTiles()) {
            assertInstanceOf(LavaTile.class, lava);
            assertEquals(EntityKind.LAVA_DORMANT, lava.kind());
            assertTrue(lava.isWalkable());
            assertEquals(List.of(lava), world.entitiesAt(lava.position()));
        }
        assertEquals(300.0, world.timeLeft());
        assertEquals(0, world.score());
        assertEquals(3, world.player().lives());
        assertEquals(1, world.player().bombCapacity());
        assertEquals(1, world.player().blastRange());
        assertEquals(4.0, world.player().speed());
        assertTrue(world.entities(Bomb.class).isEmpty());
        assertTrue(world.entities(Explosion.class).isEmpty());
        assertSame(random, world.random());
    }

    @Test
    void eachSessionReadsTheCurrentFileRatherThanACachedOrBuiltInLayout() throws IOException {
        Path map = temporary.resolve("reload.txt");
        List<String> layout = Files.readAllLines(GameFactory.MAP_FILE, StandardCharsets.UTF_8);
        Files.write(map, layout, StandardCharsets.UTF_8);
        GameWorld first = GameFactory.newWorld(map, new Random(1));
        first.player().moveTo(new Position(2, 1));
        first.addScore(300);
        first.reduceTime(100);
        first.entities(Exit.class).get(0).open();

        layout.set(1, "#.P.D...H..X.#");
        Files.write(map, layout, StandardCharsets.UTF_8);
        GameWorld next = GameFactory.newWorld(map, new Random(1));
        assertEquals(new Position(1, 1), first.player().spawn());
        assertEquals(new Position(2, 1), next.player().spawn());
        assertEquals(new Position(11, 1), next.entities(Exit.class).get(0).position());
        assertNotSame(first.player(), next.player());
        assertNotSame(first.bus(), next.bus());
        assertEquals(GameState.MENU, next.state());
        assertEquals(0, next.score());
        assertEquals(300.0, next.timeLeft());
        assertFalse(next.entities(Exit.class).get(0).isOpen());
    }

    @Test
    void bootstrapPatrolUsesTheLoadedTerrainAndSupportsAnInitialBom() throws IOException {
        Path map = temporary.resolve("patrol.txt");
        List<String> layout = Files.readAllLines(GameFactory.MAP_FILE, StandardCharsets.UTF_8);
        layout.set(0, "###########.##");
        layout.set(1, "#P..D...H..EX#");
        layout.set(2, "#.##.##.H##..#");
        Files.writeString(map, "\uFEFF" + String.join("\r\n", layout) + "\r\n", StandardCharsets.UTF_8);
        GameWorld world = GameFactory.newWorld(map, new Random(1));
        Position spawn = new Position(11, 1);
        NormalEnemy enemy = world.firstAt(spawn, NormalEnemy.class).orElseThrow();
        new EnemySystem().update(world, 0.05);
        assertEquals(new Position(11, 0), enemy.position());
        new EnemySystem().update(world, 0.5);
        assertEquals(spawn, enemy.position());
    }

    @Test
    void bootstrapPatrolDoesNotChooseAnotherSpawnOrABlock() throws IOException {
        Path map = temporary.resolve("boxed.txt");
        List<String> layout = Files.readAllLines(GameFactory.MAP_FILE, StandardCharsets.UTF_8);
        layout.set(7, "#D..HE...B...#");
        layout.set(8, "#EE.D....H...#");
        Files.write(map, layout, StandardCharsets.UTF_8);
        GameWorld world = GameFactory.newWorld(map, new Random(1));
        Position spawn = new Position(1, 8);
        NormalEnemy enemy = world.firstAt(spawn, NormalEnemy.class).orElseThrow();
        new EnemySystem().update(world, 10);
        assertEquals(spawn, enemy.position());
    }

    @Test
    void unreadableMapsAndUnknownCharactersReportTheSelectedPath() throws IOException {
        Path missing = temporary.resolve("missing.txt");
        InvalidMapException unreadable = assertThrows(InvalidMapException.class,
                () -> GameFactory.newWorld(missing, new Random(1)));
        assertTrue(unreadable.getMessage().contains(missing.toString()));
        assertInstanceOf(IOException.class, unreadable.getCause());

        Path invalid = temporary.resolve("invalid.txt");
        Files.writeString(invalid, "#####\n#P?X#\n#####\n", StandardCharsets.UTF_8);
        InvalidMapException unknown = assertThrows(InvalidMapException.class,
                () -> GameFactory.newWorld(invalid, new Random(1)));
        assertTrue(unknown.getMessage().contains(invalid.toString()));
        assertTrue(unknown.getMessage().contains("row 2, column 3"));
    }

    @Test
    void customGameConfigAppliesAllGameplaySettingsToWorldAndLoop() throws IOException {
        Path configFile = temporary.resolve("custom-game.properties");
        Files.writeString(configFile, """
                player.speed=5.0
                game.timeLimitSeconds=180
                enemy.chaseIds=4,5
                enemy.1.path=11,2 11,3 12,3
                enemy.2.path=2,5 3,5
                enemy.3.path=5,7 6,7 7,7
                enemy.4.path=1,8 2,8 3,8
                enemy.5.path=12,8 11,8 10,8
                game.ticksPerSecond=30
                player.startLives=4
                enemy.speed=3.5
                bomb.normalFuseSeconds=2.0
                bomb.pumpedFuseSeconds=3.5
                powerUp.dropChance=0.75
                lava.dormantSeconds=2.0
                lava.warningSeconds=0.5
                lava.eruptingSeconds=0.75
                """, StandardCharsets.UTF_8);
        GameConfig config = GameConfig.load(configFile);

        GameWorld world = RedMountainWorld.load(GameFactory.MAP_FILE, "Red Mountain", new Random(7), config);
        assertEquals(5.0, world.player().baseSpeed());
        assertEquals(180.0, world.timeLeft());
        assertEquals(4, world.player().lives());
        assertEquals(4, world.player().startLives());
        assertEquals(0.75, world.powerUpDropChance());
        assertTrue(world.entities(NormalEnemy.class).stream().allMatch(e -> e.getSpeed() == 3.5));

        GameFactory.addSecondPlayer(world);
        assertEquals(4, world.player(1).orElseThrow().lives());

        // LifeSystem uses player.startLives() so custom startLives does not emit a false hit.
        List<PlayerDamaged> damaged = new ArrayList<>();
        world.bus().subscribe(PlayerDamaged.class, damaged::add);
        LifeSystem lifeSystem = new LifeSystem();
        lifeSystem.update(world, 0.05);
        assertTrue(damaged.isEmpty());
        world.player().takeDamage(new Damage(1, Damage.newActivationId(), DamageSource.EXPLOSION));
        lifeSystem.update(world, 0.05);
        assertEquals(List.of(new PlayerDamaged(0, 3)), damaged);

        // LavaTile uses configured dormant/warning/erupting durations.
        LavaTile lava = (LavaTile) world.map().lavaTiles().get(0);
        lava.tick(1.9);
        assertEquals(LavaState.DORMANT, lava.state());
        lava.tick(0.1);
        assertEquals(LavaState.WARNING, lava.state());
        lava.tick(0.5);
        assertEquals(LavaState.ERUPTING, lava.state());
        lava.tick(0.75);
        assertEquals(LavaState.DORMANT, lava.state());

        // BombSystem uses configured normal and pumped fuse durations.
        world.setState(GameState.PLAYING);
        BombSystem bombs = new BombSystem(config.normalFuseSeconds(), config.pumpedFuseSeconds());
        world.player().increaseBombCapacity();
        bombs.handle(world, new Command(0, Action.PLACE_BOMB));
        Bomb normal = world.entities(Bomb.class).get(0);
        assertEquals(2.0, normal.fuseTime());

        world.player().moveTo(new Position(2, 1));
        world.player().selectBomb(BombType.PUMPED);
        bombs.handle(world, new Command(0, Action.PLACE_BOMB));
        Bomb pumped = world.firstAt(new Position(2, 1), Bomb.class).orElseThrow();
        assertEquals(3.5, pumped.fuseTime());

        // GameLoop uses configured ticksPerSecond.
        GameLoop loop = GameFactory.newLoop(world, new LinkedBlockingQueue<>(),
                new GameFlow(Action::name, o -> { }), config);
        assertEquals(30, loop.ticksPerSecond());
    }
}
