package nangorblast.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import nangorblast.app.GameFactory;
import nangorblast.core.BombType;
import nangorblast.core.Direction;
import nangorblast.core.EnemyDefeated;
import nangorblast.core.GameEnded;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.input.Action;
import nangorblast.input.Command;
import nangorblast.model.Entity;
import nangorblast.model.Exit;
import nangorblast.model.GameWorld;
import nangorblast.model.block.DestructibleBlock;
import nangorblast.model.bomb.Bomb;
import nangorblast.model.boss.Boss;
import nangorblast.model.boss.BossAttackState;
import nangorblast.model.enemy.NormalEnemy;
import nangorblast.model.explosion.Explosion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

/** Acceptance scenarios using the actual GameLoop and every system registered by GameFactory. */
@Timeout(15)
class MvpOneIntegrationTest {

    @TempDir
    Path temporary;

    @Test
    void normalBombsDestroyABlockAndDefeatAPatrolOnTheShippedMap() {
        Driver game = new Driver(GameFactory.newWorld(GameFactory.MAP_FILE, new Random(42)));
        Position patrolSpawn = new Position(11, 2);
        NormalEnemy patrol = game.world.firstAt(patrolSpawn, NormalEnemy.class).orElseThrow();
        game.tick(Action.CONFIRM);
        game.move(Action.MOVE_RIGHT, 2);
        Position block = new Position(4, 1);
        assertEquals(new Position(3, 1), game.world.player().position());
        assertTrue(game.world.firstAt(block, DestructibleBlock.class).isPresent());

        game.tick(Action.PLACE_BOMB);
        assertEquals(BombType.NORMAL, game.world.entities(Bomb.class).get(0).type());
        game.move(Action.MOVE_LEFT, 2);
        game.until(() -> game.world.firstAt(block, DestructibleBlock.class).isEmpty());
        assertTrue(game.world.entities(Explosion.class).stream().noneMatch(explosion -> explosion.position().equals(block)),
                "the destroyed block's cell is excluded from this explosion");
        assertEquals(1, game.world.player().activeBombs());
        game.until(() -> game.world.entities(Explosion.class).isEmpty());
        assertEquals(0, game.world.player().activeBombs());
        assertEquals(3, game.world.player().lives());
        assertEquals(GameState.PLAYING, game.loop.snapshot().state());

        game.walkTo(new Position(11, 1));

        Position farEnd = new Position(12, 3);
        game.until(() -> !patrol.position().equals(farEnd));
        game.until(() -> patrol.position().equals(farEnd));

        game.tick(Action.PLACE_BOMB);
        assertEquals(BombType.NORMAL, game.world.entities(Bomb.class).getFirst().type());
        game.move(Action.MOVE_LEFT, 2);

        game.until(() -> !patrol.isActive());
        assertEquals(4, game.world.entities(NormalEnemy.class).size());
    }

    @Test
    void normalBombsDefeatAllFivePatrolsAndHadesThenEnteringTheExitWins() throws IOException {
        Driver game = new Driver(arena());
        List<EnemyDefeated> defeats = new ArrayList<>();
        List<GameEnded> endings = new ArrayList<>();
        game.world.bus().subscribe(EnemyDefeated.class, defeats::add);
        game.world.bus().subscribe(GameEnded.class, endings::add);
        assertEquals(5, game.world.entities(NormalEnemy.class).size());
        Boss boss = game.world.entities(Boss.class).get(0);
        Exit exit = game.world.entities(Exit.class).get(0);
        game.tick(Action.CONFIRM);

        // The enemies genuinely patrol between rows 2 and 3. A flame in row 2 catches
        // each patrol during its 0.5-second lifetime; no direct damage or deactivation.
        for (int defeated = 1; defeated <= 5; defeated++) {
            int column = 2 * defeated - 1;
            game.walkTo(new Position(column, 1));
            NormalEnemy target = game.world.entities(NormalEnemy.class).stream()
                    .filter(enemy -> enemy.position().col() == column).findFirst().orElseThrow();
            game.until(() -> target.position().row() == 2);
            game.tick(Action.PLACE_BOMB);
            game.move(Action.MOVE_RIGHT, 2);
            int remaining = 5 - defeated;
            game.until(() -> game.world.entities(NormalEnemy.class).size() == remaining);
            game.until(() -> game.world.entities(Explosion.class).isEmpty());
            assertFalse(exit.isOpen(), "the real boss still locks the exit");
        }
        assertEquals(5, defeats.size());

        // Position the player for focused boss/bomb integration. Vulnerability, damage,
        // both phases, and defeat all come from the real systems and normal bomb fuses.
        Position safe = new Position(1, 1);
        game.world.player().moveTo(safe);
        for (int hit = 0; hit < Boss.MAX_HEALTH; hit++) {
            game.until(() -> !boss.isVulnerable());
            game.until(boss::isVulnerable);
            int health = boss.health();
            game.world.player().moveTo(new Position(11, 6));
            game.tick(Action.PLACE_BOMB);
            game.move(Action.MOVE_LEFT, 2);
            game.until(() -> boss.health() < health);
            assertEquals(health - 1, boss.health(), "one normal bomb removes one boss health");
            game.world.player().moveTo(safe);
            game.until(() -> game.world.entities(Explosion.class).isEmpty());
        }
        game.until(() -> game.world.entities(Boss.class).isEmpty());
        assertEquals(6, defeats.size());
        assertEquals(1, defeats.stream().filter(EnemyDefeated::boss).count());
        assertTrue(exit.isOpen());
        assertEquals(GameState.PLAYING, game.world.state(), "opening the exit alone is not WIN");

        game.walkTo(exit.position());
        assertEquals(exit.position(), game.world.player().position());
        assertEquals(GameState.WIN, game.world.state());
        assertEquals(GameState.WIN, game.loop.snapshot().state());
        assertEquals(1, endings.size());
        assertEquals(GameState.WIN, endings.get(0).result());
        assertTrue(game.world.timeLeft() > 0);
    }

    @Test
    void pauseFreezesTheBombPatrolsAndTimerInTheComposedLoop() throws IOException {
        Driver game = new Driver(arena());
        game.tick(Action.CONFIRM);
        game.tick(Action.PLACE_BOMB);
        game.tick(Action.PAUSE);
        Bomb bomb = game.world.entities(Bomb.class).get(0);
        double fuse = bomb.fuseTime();
        double timer = game.world.timeLeft();
        List<Position> positions = game.world.entities().stream().map(Entity::position).toList();
        game.seconds(10);
        assertEquals(GameState.PAUSED, game.loop.snapshot().state());
        assertEquals(fuse, bomb.fuseTime());
        assertEquals(timer, game.world.timeLeft());
        assertEquals(positions, game.world.entities().stream().map(Entity::position).toList());
        game.tick(Action.PAUSE);
        assertEquals(GameState.PLAYING, game.world.state());
        assertTrue(bomb.fuseTime() < fuse);
        assertTrue(game.world.timeLeft() < timer);
    }

    @Test
    void selfInflictedNormalBombDamageCanEndInLose() throws IOException {
        Driver game = new Driver(arena());
        List<GameEnded> endings = new ArrayList<>();
        game.world.bus().subscribe(GameEnded.class, endings::add);
        game.tick(Action.CONFIRM);
        for (int hit = 0; hit < 3; hit++) {
            int lives = game.world.player().lives();
            game.tick(Action.PLACE_BOMB);
            game.until(() -> game.world.player().lives() < lives);
            if (game.world.player().isAlive()) {
                game.until(() -> !game.world.player().isInvulnerable());
            }
        }
        assertEquals(0, game.world.player().lives());
        assertEquals(GameState.LOSE, game.loop.snapshot().state());
        assertEquals(1, endings.size());
        assertEquals(GameState.LOSE, endings.get(0).result());
    }

    private GameWorld arena() throws IOException {
        Path map = temporary.resolve("integration-arena.txt");
        Files.writeString(map, String.join("\n", List.of(
                "#............#",
                "#P..........X#",
                "#.#.#.#.#.#..#",
                "#E#E#E#E#E#..#",
                "############.#",
                "#............#",
                "#............#",
                "#..........B.#",
                "#D...........#",
                "##############")) + "\n", StandardCharsets.UTF_8);
        return GameFactory.newWorld(map, new Random(42));
    }

    private static final class Driver {
        private static final double DT = 0.05;
        private final GameWorld world;
        private final BlockingQueue<Command> commands = new LinkedBlockingQueue<>();
        private final GameLoop loop;
        private long nanos;

        Driver(GameWorld world) {
            this.world = world;
            PlayerSystem players = new PlayerSystem();
            GameFlow flow = new GameFlow(Action::name, ignored -> { });
            loop = new GameLoop(world, commands, GameFactory.handlers(players, flow), GameFactory.systems(players),
                    20, 5, () -> nanos, w -> SnapshotBuilder.build(w).withPanel(flow.panel()));
            assertEquals(0, loop.advance());
        }

        void tick(Action... actions) {
            if (actions.length == 0 && world.state() == GameState.PLAYING && dangerous(world.player().position())) {
                Direction escape = route(position -> !dangerous(position), false);
                if (escape != null) {
                    commands.add(new Command(0, moveAction(escape)));
                }
            }
            for (Action action : actions) {
                commands.add(new Command(0, action));
            }
            nanos += 50_000_000L;
            assertEquals(1, loop.advance());
        }

        void seconds(double seconds) {
            for (int tick = 0; tick < Math.round(seconds / DT); tick++) {
                tick();
            }
        }

        void move(Action action, int tiles) {
            for (int tile = 0; tile < tiles; tile++) {
                tick(action);
                seconds(0.25);
            }
        }

        void walkTo(Position target) {
            for (int steps = 0; !world.player().position().equals(target); steps++) {
                assertTrue(steps < 1_000 && world.state() == GameState.PLAYING,
                        "cannot walk to " + target + "; player=" + world.player().position() + ", state=" + world.state());
                Direction direction = nextStep(target);
                if (direction == null) {
                    tick(); // Wait out an attack or a moving occupant, dodging warnings.
                } else {
                    tick(moveAction(direction));
                    seconds(0.25);
                }
            }
        }

        private Direction nextStep(Position target) {
            return route(target::equals, true);
        }

        /** Warning tiles can be crossed before activation to escape a three-lane phase-2 beam. */
        private Direction route(Predicate<Position> goal, boolean avoidWarnings) {
            Position start = world.player().position();
            Deque<Position> queue = new ArrayDeque<>();
            Set<Position> seen = new HashSet<>();
            Map<Position, Direction> first = new HashMap<>();
            queue.add(start);
            seen.add(start);
            while (!queue.isEmpty()) {
                Position at = queue.removeFirst();
                for (Direction direction : Direction.values()) {
                    Position next = at.translate(direction);
                    if (!seen.add(next) || world.isBlockedFor(world.player(), next) || harmful(next)
                            || (avoidWarnings && world.warningTiles().contains(next))) {
                        continue;
                    }
                    Direction step = at.equals(start) ? direction : first.get(at);
                    if (goal.test(next)) {
                        return step;
                    }
                    first.put(next, step);
                    queue.addLast(next);
                }
            }
            return null;
        }

        private boolean dangerous(Position at) {
            return world.warningTiles().contains(at) || harmful(at);
        }

        private boolean harmful(Position at) {
            return world.firstAt(at, Explosion.class).isPresent()
                    || world.entities(Boss.class).stream().anyMatch(boss -> boss.state() == BossAttackState.ACTIVE
                            && boss.tiles().contains(at));
        }

        private static Action moveAction(Direction direction) {
            return switch (direction) {
                case UP -> Action.MOVE_UP;
                case DOWN -> Action.MOVE_DOWN;
                case LEFT -> Action.MOVE_LEFT;
                case RIGHT -> Action.MOVE_RIGHT;
            };
        }

        void until(BooleanSupplier condition) {
            for (int tick = 0; !condition.getAsBoolean(); tick++) {
                assertTrue(tick < 6_000 && world.state() == GameState.PLAYING,
                        "condition not reached; state=" + world.state() + ", time=" + world.timeLeft()
                                + ", player=" + world.player().position() + ", lives=" + world.player().lives());
                tick();
            }
        }
    }
}
