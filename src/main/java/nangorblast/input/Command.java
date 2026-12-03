package nangorblast.input;

import java.util.Objects;

/**
 * One player action as an object (Command pattern): input sources create commands, the
 * command queue carries them to the game-loop thread, and the engine applies them.
 *
 * @param playerIndex 0 for the first player, 1 for the second (bonus B04)
 * @param repeated true for a movement update from a held key
 */
public record Command(int playerIndex, Action action, boolean repeated) {

    public Command(int playerIndex, Action action) {
        this(playerIndex, action, false);
    }

    public Command {
        if (playerIndex < 0) {
            throw new IllegalArgumentException("Player index must not be negative, got " + playerIndex);
        }
        Objects.requireNonNull(action, "action");
    }
}
