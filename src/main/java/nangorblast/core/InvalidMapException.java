package nangorblast.core;

import java.util.Objects;

/** A map file breaks a rule in F00.3 or uses an unknown character. The message names the rule. */
public class InvalidMapException extends GameException {

    private static final long serialVersionUID = 1L;
    private final MapRule rule;

    public InvalidMapException(String message) {
        super(message);
        rule = null;
    }

    public InvalidMapException(String message, Throwable cause) {
        super(message, cause);
        rule = cause instanceof InvalidMapException invalid ? invalid.rule() : null;
    }

    public InvalidMapException(MapRule rule, String message) {
        super(Objects.requireNonNull(rule, "rule") + ": " + message);
        this.rule = rule;
    }

    /** The failed rule, or null for I/O and non-validation construction errors. */
    public MapRule rule() {
        return rule;
    }
}
