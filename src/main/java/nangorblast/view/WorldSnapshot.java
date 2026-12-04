package nangorblast.view;

import java.util.List;
import java.util.Map;
import java.util.Set;
import nangorblast.core.BombType;
import nangorblast.core.Direction;
import nangorblast.core.EntityKind;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.model.boss.BossAttackState;

/**
 * An immutable copy of everything a renderer draws, built by the game-loop thread and read
 * by the render thread. Renderers draw only from this; they never see the model.
 */
public record WorldSnapshot(int width, int height, List<Sprite> sprites, Set<Position> warnings,
                            Hud hud, GameState state, Panel panel, Set<Position> bossWarnings,
                            Map<Long, BossView> bosses) {

    /** @param panel the open menu, or {@code null} while playing */
    public WorldSnapshot {
        sprites = List.copyOf(sprites);
        warnings = Set.copyOf(warnings);
        bossWarnings = Set.copyOf(bossWarnings);
        bosses = Map.copyOf(bosses);
    }

    public WorldSnapshot(int width, int height, List<Sprite> sprites, Set<Position> warnings, Hud hud,
                         GameState state, Panel panel, Set<Position> bossWarnings) {
        this(width, height, sprites, warnings, hud, state, panel, bossWarnings, Map.of());
    }

    /** A manually assembled snapshot whose warnings are all boss attacks. */
    public WorldSnapshot(int width, int height, List<Sprite> sprites, Set<Position> warnings, Hud hud,
                         GameState state, Panel panel) {
        this(width, height, sprites, warnings, hud, state, panel, warnings);
    }

    /** A snapshot with no menu open. */
    public WorldSnapshot(int width, int height, List<Sprite> sprites, Set<Position> warnings, Hud hud, GameState state) {
        this(width, height, sprites, warnings, hud, state, null);
    }

    public WorldSnapshot withPanel(Panel newPanel) {
        return new WorldSnapshot(width, height, sprites, warnings, hud, state, newPanel, bossWarnings, bosses);
    }

    /** One entity to draw. A positive step interval is a movement animation hint. */
    public record Sprite(long id, EntityKind kind, Position position, float stepSeconds) {
        public Sprite(long id, EntityKind kind, Position position) {
            this(id, kind, position, 0);
        }
    }

    public enum BossAttackType {
        NONE, HEAVY_PUNCH, SPIN, BEAM, GROUND_SLAM, OTHER
    }

    /** Attack timing and affected tiles for a boss sprite, keyed by the same entity ID. */
    public record BossView(BossAttackType attack, BossAttackState state, Direction facing, Set<Position> tiles,
                           float duration, float remaining, boolean vulnerable) {
        public BossView {
            tiles = Set.copyOf(tiles);
        }
    }

    /**
     * A menu drawn over the dimmed map: a title, text lines, numbered items with one selected,
     * and a message for the message line, such as an invalid-input error ("" for none).
     */
    public record Panel(String title, List<String> lines, List<String> items, int selected, String message,
                        RoundStats roundStats) {

        public Panel(String title, List<String> lines, List<String> items, int selected, String message) {
            this(title, lines, items, selected, message, null);
        }

        public Panel {
            lines = List.copyOf(lines);
            items = List.copyOf(items);
            if (items.isEmpty() || selected < 0 || selected >= items.size()) {
                throw new IllegalArgumentException("Selected item " + selected + " of " + items.size());
            }
        }

        public Panel withRoundStats(RoundStats stats) {
            return new Panel(title, lines, items, selected, message, stats);
        }
    }

    /** Totals from the finished round. Score and time are published in the HUD. */
    public record RoundStats(int defeated, int enemies, int livesLost) {
    }

    /** HUD values and appearance flags. A negative secondLives means player two is absent. */
    public record Hud(int lives, int score, int secondsLeft, BombType selectedBomb, boolean invulnerable,
                      int secondLives, boolean secondInvulnerable) {
        public Hud(int lives, int score, int secondsLeft, BombType selectedBomb, boolean invulnerable) {
            this(lives, score, secondsLeft, selectedBomb, invulnerable, -1);
        }

        public Hud(int lives, int score, int secondsLeft, BombType selectedBomb, boolean invulnerable,
                   int secondLives) {
            this(lives, score, secondsLeft, selectedBomb, invulnerable, secondLives, false);
        }
    }
}
