package nangorblast.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.Input.Keys;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import nangorblast.core.EntityKind;
import nangorblast.core.GameState;
import nangorblast.core.InvalidMapException;
import nangorblast.core.Position;
import nangorblast.editor.MapEditor;
import nangorblast.engine.bomb.ScoreSystem;
import nangorblast.input.KeyBindings;
import nangorblast.model.Entity;
import nangorblast.model.Exit;
import nangorblast.model.Hostile;
import nangorblast.view.WorldSnapshot;
import nangorblast.view.gui.GuiInput;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(12)
class DesktopSessionTest {

    @Test
    void sharesTheRealGameOverFlowAndScoreWithTheWindow() throws InterruptedException {
        KeyBindings bindings = KeyBindings.load(GameFactory.KEY_BINDINGS);
        AtomicInteger worlds = new AtomicInteger();
        try (GuiInput input = new GuiInput(bindings);
                DesktopSession session = new DesktopSession(bindings, players -> {
                    var world = GameFactory.newWorld();
                    if (worlds.getAndIncrement() == 0) {
                        world.reduceTime(world.timeLeft() - 0.05);
                    } else {
                        world.entities().stream().filter(Hostile.class::isInstance).forEach(Entity::deactivate);
                        world.player().moveTo(world.entities(Exit.class).getFirst().position());
                        world.addScore(1250);
                    }
                    return world;
                })) {
            session.start();
            input.start(session::submit);
            tap(input, Keys.ENTER);
            WorldSnapshot lose = await(session, input, s -> s.state() == GameState.LOSE && s.panel() != null);
            assertEquals("Game over", lose.panel().title());
            assertEquals("Play Again", lose.panel().items().getFirst());
            assertEquals("Defeated 0 of 6", lose.panel().lines().get(1));
            assertEquals("Lives lost 0   Time left 0 s", lose.panel().lines().get(2));
            assertEquals(new WorldSnapshot.RoundStats(0, 6, 0), lose.panel().roundStats());

            typed(input, Keys.NUM_1, '1');
            WorldSnapshot win = await(session, input, s -> s.state() == GameState.WIN && s.panel() != null);
            assertEquals("You win!", win.panel().title());
            int finalScore = 1250 + ScoreSystem.LIFE_BONUS * win.hud().lives()
                    + ScoreSystem.SECOND_BONUS * win.hud().secondsLeft();
            assertEquals(finalScore, win.hud().score());
            assertEquals("Final score  " + finalScore, win.panel().lines().getFirst());
        }
    }

    @Test
    void startsRedMountainInSoloAndCoOpAndKeepsThePlayerCountOnRestart() throws InterruptedException {
        KeyBindings bindings = KeyBindings.load(GameFactory.KEY_BINDINGS);
        try (GuiInput input = new GuiInput(bindings);
                DesktopSession session = new DesktopSession(bindings, GameFactory::newWorld)) {
            session.start();
            input.start(session::submit);
            await(session, input, s -> s.panel() != null);

            session.startGame(1);
            WorldSnapshot solo = await(session, input, s -> s.state() == GameState.PLAYING);
            assertEquals(new Position(1, 1), player(solo));
            assertEquals(-1, solo.hud().secondLives());
            tap(input, Keys.ESCAPE);
            await(session, input, s -> s.state() == GameState.PAUSED);
            typed(input, Keys.NUM_3, '3');
            await(session, input, s -> s.state() == GameState.MENU && s.panel() != null);

            session.startGame(2);
            WorldSnapshot coOp = await(session, input, s -> s.state() == GameState.PLAYING);
            assertEquals(new Position(1, 1), player(coOp));
            assertEquals(3, coOp.hud().secondLives());
            assertTrue(coOp.sprites().stream().anyMatch(sprite -> sprite.kind() == EntityKind.PLAYER_TWO));
            tap(input, Keys.ESCAPE);
            await(session, input, s -> s.state() == GameState.PAUSED);
            typed(input, Keys.NUM_2, '2');
            WorldSnapshot restarted = await(session, input, s -> s.state() == GameState.PLAYING);
            assertEquals(player(coOp), player(restarted));
            assertEquals(3, restarted.hud().secondLives());
        }
    }

    @Test
    void restartsTheEditedLayoutAndStartsRedMountainFromTheLobby() throws Exception {
        KeyBindings bindings = KeyBindings.load(GameFactory.KEY_BINDINGS);
        MapEditor editor = MapEditor.open(GameFactory.MAP_FILE);
        editor.place(new Position(2, 1), 'h');
        var layout = new ArrayList<>(editor.rows());
        try (GuiInput input = new GuiInput(bindings);
                DesktopSession session = new DesktopSession(bindings, GameFactory::newWorld)) {
            session.start();
            input.start(session::submit);
            await(session, input, s -> s.panel() != null);
            session.startEditedArena("Test map", layout);
            WorldSnapshot playing = await(session, input, s -> s.state() == GameState.PLAYING);
            assertTrue(playing.sprites().stream().anyMatch(s -> s.kind() == EntityKind.POWER_UP_HEART));
            layout.set(1, Files.readAllLines(GameFactory.MAP_FILE).get(1));

            tap(input, Keys.ESCAPE);
            await(session, input, s -> s.state() == GameState.PAUSED);
            typed(input, Keys.NUM_2, '2');
            WorldSnapshot restarted = await(session, input, s -> s.state() == GameState.PLAYING);
            assertTrue(restarted.sprites().stream().anyMatch(s -> s.kind() == EntityKind.POWER_UP_HEART));

            tap(input, Keys.ESCAPE);
            await(session, input, s -> s.state() == GameState.PAUSED);
            typed(input, Keys.NUM_3, '3');
            await(session, input, s -> s.state() == GameState.MENU && s.panel() != null);
            session.startGame(1);
            WorldSnapshot redMountain = await(session, input, s -> s.state() == GameState.PLAYING);
            assertEquals(new Position(1, 1), player(redMountain));
            assertTrue(redMountain.sprites().stream().noneMatch(sprite -> sprite.kind() == EntityKind.POWER_UP_HEART));
        }
    }

    @Test
    void leavesTheMenuOpenWhenAnArenaCannotBeLoaded() throws InterruptedException {
        KeyBindings bindings = KeyBindings.load(GameFactory.KEY_BINDINGS);
        AtomicInteger loads = new AtomicInteger();
        try (GuiInput input = new GuiInput(bindings);
                DesktopSession session = new DesktopSession(bindings, players -> {
                    if (loads.getAndIncrement() == 1) {
                        throw new InvalidMapException("Missing arena file");
                    }
                    return GameFactory.newWorld(players);
                })) {
            session.start();
            input.start(session::submit);
            await(session, input, s -> s.panel() != null);

            assertThrows(InvalidMapException.class, () -> session.startGame(1));
            assertEquals(GameState.MENU, session.nextSnapshot(input::newSession).state());
            session.startGame(1);
            WorldSnapshot playing = await(session, input, s -> s.state() == GameState.PLAYING);
            assertEquals(new Position(1, 1), player(playing));
        }
    }

    @Test
    void keyboardStartsMovesPlacesBombPausesRestartsReturnsToMenuAndQuits() throws InterruptedException {
        KeyBindings bindings = KeyBindings.load(GameFactory.KEY_BINDINGS);
        AtomicInteger worlds = new AtomicInteger();
        try (GuiInput input = new GuiInput(bindings);
                DesktopSession session = new DesktopSession(bindings, players -> {
                    worlds.incrementAndGet();
                    return GameFactory.newWorld();
                })) {
            session.start();
            input.start(session::submit);
            tap(input, Keys.ENTER);
            WorldSnapshot playing = await(session, input, s -> s.state() == GameState.PLAYING);
            Position spawn = player(playing);
            input.keyDown(Keys.RIGHT);
            tap(input, Keys.SPACE);
            WorldSnapshot moved = await(session, input, s -> !player(s).equals(spawn)
                    && s.sprites().stream().anyMatch(sprite -> sprite.kind() == EntityKind.BOMB_NORMAL));
            assertEquals(spawn.col() + 1, player(moved).col());
            input.keyUp(Keys.RIGHT);

            tap(input, Keys.ESCAPE);
            await(session, input, s -> s.state() == GameState.PAUSED);
            // A real second press is allowed immediately, even inside the terminal repeat window.
            tap(input, Keys.ESCAPE);
            await(session, input, s -> s.state() == GameState.PLAYING);
            tap(input, Keys.ESCAPE);
            await(session, input, s -> s.state() == GameState.PAUSED);
            typed(input, Keys.NUM_2, '2');
            WorldSnapshot restarted = await(session, input, s -> worlds.get() == 2 && s.state() == GameState.PLAYING);
            assertEquals(spawn, player(restarted));
            assertEquals(300, restarted.hud().secondsLeft());
            assertTrue(restarted.sprites().stream().noneMatch(sprite -> sprite.kind() == EntityKind.BOMB_NORMAL));

            tap(input, Keys.ESCAPE);
            await(session, input, s -> s.state() == GameState.PAUSED);
            typed(input, Keys.NUM_3, '3');
            await(session, input, s -> worlds.get() == 3 && s.state() == GameState.MENU);
            typed(input, Keys.NUM_3, '3');
            assertNull(await(session, input, s -> s == null));
        }
    }

    private static void tap(GuiInput input, int key) {
        input.keyDown(key);
        input.keyUp(key);
    }

    private static void typed(GuiInput input, int key, char character) {
        input.keyDown(key);
        input.keyTyped(character);
        input.keyUp(key);
    }

    private static Position player(WorldSnapshot snapshot) {
        return snapshot.sprites().stream().filter(sprite -> sprite.kind() == EntityKind.PLAYER)
                .findFirst().orElseThrow().position();
    }

    private static WorldSnapshot await(DesktopSession session, GuiInput input, Predicate<WorldSnapshot> expected)
            throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        while (System.nanoTime() < deadline) {
            WorldSnapshot next = session.nextSnapshot(input::newSession);
            if (expected.test(next)) {
                return next;
            }
            assertTrue(next != null, "Desktop session closed before reaching the expected state");
            input.repeatMovement(next.state());
            Thread.sleep(10);
        }
        throw new AssertionError("Expected GUI session state was not reached");
    }
}
