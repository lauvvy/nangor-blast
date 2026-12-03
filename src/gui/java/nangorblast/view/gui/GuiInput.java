package nangorblast.view.gui;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import nangorblast.core.GameState;
import nangorblast.input.Action;
import nangorblast.input.Command;
import nangorblast.input.InputSource;
import nangorblast.input.KeyBindings;

/** Converts desktop keyboard events to the same commands as the terminal. Window thread only. */
public final class GuiInput extends InputAdapter implements InputSource {

    private static final Command UNBOUND = new Command(0, Action.UNBOUND);
    private final KeyBindings bindings;
    private final Set<Integer> pressed = new HashSet<>();
    private final LinkedHashMap<Integer, Command> movement = new LinkedHashMap<>();
    private Consumer<Command> sink;
    private Integer pending;

    public GuiInput(KeyBindings bindings) {
        this.bindings = Objects.requireNonNull(bindings);
    }

    @Override
    public void start(Consumer<Command> sink) {
        this.sink = Objects.requireNonNull(sink);
    }

    @Override
    public boolean keyDown(int keycode) {
        if (sink == null) {
            return false;
        }
        finishPending();
        if (isModifier(keycode)) {
            return false;
        }
        if (pressed.add(keycode)) {
            String name = namedKey(keycode);
            if (name != null) {
                submit(keycode, name);
            } else {
                // LWJGL3 delivers the printable character after the physical press.
                pending = keycode;
            }
        }
        return true;
    }

    @Override
    public boolean keyTyped(char character) {
        if (pending == null) {
            return false; // OS text repeat does not come with a new press.
        }
        int keycode = pending;
        pending = null;
        String name = character > ' ' && character < 127
                ? String.valueOf(character).toLowerCase(Locale.ROOT) : null;
        submit(keycode, name);
        return true;
    }

    @Override
    public boolean keyUp(int keycode) {
        finishPending();
        movement.remove(keycode);
        return pressed.remove(keycode);
    }

    public void repeatMovement(GameState state) {
        finishPending();
        if (state == GameState.PLAYING && !movement.isEmpty()) {
            Set<Integer> seen = new HashSet<>();
            for (Command held : movement.reversed().values()) {
                if (seen.add(held.playerIndex())) {
                    sink.accept(held);
                }
            }
        }
    }

    /** A new world waits for fresh presses, even when a key was held across the transition. */
    public void newSession() {
        pending = null;
        movement.clear();
    }

    /** A key may be released in another window without generating an event here. */
    public void clearKeys() {
        newSession();
        pressed.clear();
    }

    @Override
    public void close() {
        clearKeys();
        sink = null;
    }

    private void finishPending() {
        if (pending != null) {
            int keycode = pending;
            pending = null;
            submit(keycode, null);
        }
    }

    private void submit(int keycode, String name) {
        Command command = name == null ? UNBOUND : bindings.commandFor(name).orElse(UNBOUND);
        switch (command.action()) {
            case MOVE_UP, MOVE_DOWN, MOVE_LEFT, MOVE_RIGHT -> {
                movement.put(keycode, new Command(command.playerIndex(), command.action(), true));
            }
            case PAUSE, CONFIRM, BACK, CHOICE_1, CHOICE_2, CHOICE_3 -> movement.clear();
            default -> { }
        }
        sink.accept(command);
    }

    private static boolean isModifier(int keycode) {
        return switch (keycode) {
            case Keys.SHIFT_LEFT, Keys.SHIFT_RIGHT, Keys.CONTROL_LEFT, Keys.CONTROL_RIGHT,
                    Keys.ALT_LEFT, Keys.ALT_RIGHT, Keys.SYM, Keys.CAPS_LOCK, Keys.NUM_LOCK -> true;
            default -> false;
        };
    }

    private static String namedKey(int keycode) {
        return switch (keycode) {
            case Keys.UP -> "UP";
            case Keys.DOWN -> "DOWN";
            case Keys.LEFT -> "LEFT";
            case Keys.RIGHT -> "RIGHT";
            case Keys.ENTER, Keys.NUMPAD_ENTER -> "ENTER";
            case Keys.ESCAPE -> "ESCAPE";
            case Keys.SPACE -> "SPACE";
            case Keys.BACKSPACE -> "BACKSPACE";
            case Keys.TAB -> "TAB";
            default -> null;
        };
    }
}
