package nangorblast.model.map;

import nangorblast.core.EntityKind;

/** The three phases of a Lava Tile (F07.3.3), each with its length in seconds (PRD question 2). */
public enum LavaState {
    DORMANT(3.0, EntityKind.LAVA_DORMANT),
    WARNING(1.0, EntityKind.LAVA_WARNING),
    ERUPTING(1.0, EntityKind.LAVA_ERUPTING);

    private final double seconds;
    private final EntityKind kind;

    LavaState(double seconds, EntityKind kind) {
        this.seconds = seconds;
        this.kind = kind;
    }

    public double seconds() {
        return seconds;
    }

    public EntityKind kind() {
        return kind;
    }

    /** DORMANT → WARNING → ERUPTING → DORMANT. */
    public LavaState next() {
        return switch (this) {
            case DORMANT -> WARNING;
            case WARNING -> ERUPTING;
            case ERUPTING -> DORMANT;
        };
    }
}
