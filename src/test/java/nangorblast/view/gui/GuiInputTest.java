package nangorblast.view.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.badlogic.gdx.Input.Keys;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;
import nangorblast.app.GameFactory;
import nangorblast.core.GameState;
import nangorblast.input.Action;
import nangorblast.input.Command;
import nangorblast.input.KeyBindings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class GuiInputTest {

    private final List<Command> received = new ArrayList<>();
    private final GuiInput input = start(KeyBindings.load(GameFactory.KEY_BINDINGS));

    @ParameterizedTest
    @MethodSource("defaultActions")
    void usesSharedBindingsForAllTerminalActions(int key, char character, Action action) {
        input.keyDown(key);
        if (character != 0) {
            input.keyTyped(character);
        }
        input.keyUp(key);
        assertEquals(List.of(new Command(0, action)), received);
    }

    static Stream<Arguments> defaultActions() {
        return Stream.of(
                arguments(Keys.UP, (char) 0, Action.MOVE_UP),
                arguments(Keys.DOWN, (char) 0, Action.MOVE_DOWN),
                arguments(Keys.LEFT, (char) 0, Action.MOVE_LEFT),
                arguments(Keys.D, 'D', Action.MOVE_RIGHT),
                arguments(Keys.SPACE, ' ', Action.PLACE_BOMB),
                arguments(Keys.N, 'n', Action.SELECT_NORMAL),
                arguments(Keys.E, 'e', Action.SELECT_PUMPED),
                arguments(Keys.R, 'r', Action.SELECT_REMOTE),
                arguments(Keys.Q, 'q', Action.DETONATE),
                arguments(Keys.ESCAPE, (char) 0, Action.PAUSE),
                arguments(Keys.NUMPAD_ENTER, (char) 0, Action.CONFIRM),
                arguments(Keys.BACKSPACE, '\b', Action.BACK),
                arguments(Keys.NUM_1, '1', Action.CHOICE_1),
                arguments(Keys.NUM_2, '2', Action.CHOICE_2),
                arguments(Keys.NUM_3, '3', Action.CHOICE_3));
    }

    @Test
    void sendsOnePressAndStopsHeldUpdatesOnRelease() {
        input.keyDown(Keys.RIGHT);
        input.repeatMovement(GameState.PLAYING);
        input.keyDown(Keys.RIGHT);
        input.keyUp(Keys.RIGHT);
        input.repeatMovement(GameState.PLAYING);
        assertEquals(List.of(new Command(0, Action.MOVE_RIGHT), new Command(0, Action.MOVE_RIGHT, true)),
                received);
    }

    @Test
    void holdsMovementAndEmitsBombOnceUntilRelease() {
        input.keyDown(Keys.RIGHT);
        input.keyDown(Keys.B);
        input.keyTyped('b');
        input.keyTyped('b');
        input.keyDown(Keys.B);
        input.keyTyped('b');
        input.repeatMovement(GameState.PLAYING);
        input.repeatMovement(GameState.PLAYING);
        input.keyUp(Keys.B);
        input.keyDown(Keys.B);
        input.keyTyped('b');
        assertEquals(List.of(new Command(0, Action.MOVE_RIGHT), new Command(0, Action.PLACE_BOMB),
                new Command(0, Action.MOVE_RIGHT, true), new Command(0, Action.MOVE_RIGHT, true),
                new Command(0, Action.PLACE_BOMB)), received);
    }

    @Test
    void latestHeldDirectionWinsAndReleasingItRestoresTheEarlierDirection() {
        input.keyDown(Keys.UP);
        input.keyDown(Keys.RIGHT);
        input.repeatMovement(GameState.PLAYING);
        input.keyUp(Keys.RIGHT);
        input.repeatMovement(GameState.PLAYING);
        input.keyUp(Keys.UP);
        input.repeatMovement(GameState.PLAYING);
        assertActions(Action.MOVE_UP, Action.MOVE_RIGHT, Action.MOVE_RIGHT, Action.MOVE_UP);
    }

    @Test
    void menusDoNotRepeatAndFocusLossOrPauseCancelsMovement() {
        input.keyDown(Keys.UP);
        input.repeatMovement(GameState.MENU);
        input.clearKeys();
        input.repeatMovement(GameState.PLAYING);
        input.keyDown(Keys.UP);
        input.keyDown(Keys.ESCAPE);
        input.repeatMovement(GameState.PLAYING);
        input.keyDown(Keys.ESCAPE);
        assertActions(Action.MOVE_UP, Action.MOVE_UP, Action.PAUSE);
    }

    @Test
    void newSessionsAndDisposalDiscardHeldKeysWithoutDuplicatePresses() {
        input.keyDown(Keys.RIGHT);
        input.newSession();
        input.repeatMovement(GameState.PLAYING);
        input.keyDown(Keys.RIGHT);
        input.keyUp(Keys.RIGHT);
        input.keyDown(Keys.RIGHT);
        input.close();
        assertFalse(input.keyDown(Keys.ENTER));
        input.repeatMovement(GameState.PLAYING);
        assertActions(Action.MOVE_RIGHT, Action.MOVE_RIGHT);
    }

    @Test
    void usesEditedBindingsIncludingTheTypedCharacterAndSecondPlayer() throws IOException {
        Properties properties = new Properties();
        try (var reader = Files.newBufferedReader(GameFactory.KEY_BINDINGS)) {
            properties.load(reader);
        }
        properties.setProperty("p1.PLACE_BOMB", "!, TAB");
        properties.setProperty("p2.MOVE_LEFT", "j");
        GuiInput custom = start(KeyBindings.parse(properties));
        assertFalse(custom.keyDown(Keys.SHIFT_LEFT));
        custom.keyDown(Keys.NUM_1);
        assertTrue(custom.keyTyped('!'));
        custom.keyUp(Keys.NUM_1);
        custom.keyDown(Keys.TAB);
        custom.keyDown(Keys.RIGHT);
        custom.keyDown(Keys.J);
        custom.keyTyped('j');
        custom.repeatMovement(GameState.PLAYING);
        assertEquals(List.of(
                new Command(0, Action.PLACE_BOMB), new Command(0, Action.PLACE_BOMB),
                new Command(0, Action.MOVE_RIGHT), new Command(1, Action.MOVE_LEFT),
                new Command(1, Action.MOVE_LEFT, true), new Command(0, Action.MOVE_RIGHT, true)), received);
    }

    @Test
    void sendsUnboundCommandsForUnknownKeysWithoutTextEvents() {
        input.keyDown(Keys.F4);
        input.repeatMovement(GameState.MENU);
        input.keyUp(Keys.F4);
        assertActions(Action.UNBOUND);
    }

    private GuiInput start(KeyBindings bindings) {
        GuiInput adapter = new GuiInput(bindings);
        adapter.start(received::add);
        return adapter;
    }

    private void assertActions(Action... actions) {
        assertEquals(List.of(actions), received.stream().map(Command::action).toList());
    }
}
