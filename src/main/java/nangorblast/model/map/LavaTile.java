package nangorblast.model.map;

import nangorblast.core.EntityKind;
import nangorblast.core.Position;
import nangorblast.model.Damage;

/**
 * F07.3.3: walkable terrain that cycles DORMANT 3 s, WARNING 1 s, ERUPTING 1 s, then DORMANT
 * again. Every Lava Tile starts DORMANT at 0 s and is ticked with the same {@code dt}, so all of
 * them erupt together (PRD question 2). The cycle moves only through {@link #tick}, which the
 * hazard system calls while PLAYING, so pause freezes it.
 */
public final class LavaTile extends Tile {

    private static final double EPSILON = 1e-9; // absorbs rounding in repeated dt sums

    private final double dormantSeconds;
    private final double warningSeconds;
    private final double eruptingSeconds;
    private LavaState state = LavaState.DORMANT;
    private double elapsed;
    private long eruptionId;

    public LavaTile(Position position) {
        this(position, LavaState.DORMANT.seconds(), LavaState.WARNING.seconds(), LavaState.ERUPTING.seconds());
    }

    public LavaTile(Position position, double dormantSeconds, double warningSeconds, double eruptingSeconds) {
        super(position);
        this.dormantSeconds = requirePositive("dormantSeconds", dormantSeconds);
        this.warningSeconds = requirePositive("warningSeconds", warningSeconds);
        this.eruptingSeconds = requirePositive("eruptingSeconds", eruptingSeconds);
    }

    private static double requirePositive(String name, double seconds) {
        if (!Double.isFinite(seconds) || seconds <= 0) {
            throw new IllegalArgumentException(name + " must be finite and positive, got " + seconds);
        }
        return seconds;
    }

    public LavaState state() {
        return state;
    }

    /** Seconds spent in the current state. */
    public double elapsed() {
        return elapsed;
    }

    /**
     * The damage activation of the current eruption: the same for the whole eruption, new for
     * the next one, so a player loses at most one life per eruption (F07.3.3).
     */
    public long eruptionId() {
        return eruptionId;
    }

    /** Advances the cycle by {@code dt}, passing through as many states as {@code dt} covers. */
    public void tick(double dt) {
        if (dt < 0) {
            throw new IllegalArgumentException("dt must not be negative, got " + dt);
        }
        elapsed += dt;
        while (elapsed + EPSILON >= durationOf(state)) {
            elapsed = Math.max(0, elapsed - durationOf(state));
            state = state.next();
            if (state == LavaState.ERUPTING) {
                eruptionId = Damage.newActivationId();
            }
        }
    }

    private double durationOf(LavaState phase) {
        return switch (phase) {
            case DORMANT -> dormantSeconds;
            case WARNING -> warningSeconds;
            case ERUPTING -> eruptingSeconds;
        };
    }

    @Override
    public EntityKind kind() {
        return state.kind();
    }
}
