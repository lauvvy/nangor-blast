package nangorblast.engine.bomb;

import nangorblast.core.EnemyDefeated;
import nangorblast.core.GameEnded;
import nangorblast.core.GameState;
import nangorblast.model.GameWorld;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * F08 score. Has no slot in the tick: it listens on the world's {@link nangorblast.core.EventBus}
 * (Observer). Each defeated enemy adds its {@code scoreValue} (100 for a Normal Enemy, 500 for
 * Hades), and WIN adds 100 per life and 10 per second left. LOSE adds nothing. Restart builds a
 * new world with score 0 and attaches again.
 */
public final class ScoreSystem {

    public static final int LIFE_BONUS = 100;
    public static final int SECOND_BONUS = 10;

    private static final Logger LOG = LoggerFactory.getLogger(ScoreSystem.class);

    private ScoreSystem() {
    }

    /** Subscribes the score rules to {@code world}'s event bus. Call once per world. */
    public static void attachTo(GameWorld world) {
        world.bus().subscribe(EnemyDefeated.class, event -> world.addScore(event.scoreValue()));
        world.bus().subscribe(GameEnded.class, event -> {
            if (event.result() == GameState.WIN) {
                int bonus = LIFE_BONUS * event.livesLeft() + SECOND_BONUS * event.secondsLeft();
                world.addScore(bonus);
                LOG.info("WIN bonus {}, final score {}", bonus, world.score());
            }
        });
    }
}
