package nangorblast.view.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import nangorblast.core.BombType;
import nangorblast.core.EntityKind;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.view.WorldSnapshot;
import nangorblast.view.WorldSnapshot.Hud;
import nangorblast.view.WorldSnapshot.Sprite;
import nangorblast.view.gui.DesktopAudio.Effect;
import org.junit.jupiter.api.Test;

class DesktopAudioTest {

    @Test
    void combinesBlastTilesAndDoesNotReplayTheSameSnapshot() {
        Sprite oneBlast = sprite(1, EntityKind.EXPLOSION, 3, 3);
        Sprite anotherBlast = sprite(2, EntityKind.EXPLOSION, 4, 3);
        WorldSnapshot before = playing(3, -1);
        WorldSnapshot after = playing(3, -1, oneBlast, anotherBlast);

        assertEquals(Set.of(Effect.BLAST), DesktopAudio.effectsBetween(before, after));
        assertTrue(DesktopAudio.effectsBetween(after, after).isEmpty());
        assertTrue(DesktopAudio.effectsBetween(after, playing(3, -1, oneBlast, anotherBlast)).isEmpty());
    }

    @Test
    void playsOneCueForEachLavaPhaseAndDoesNotTreatLavaAsABossAttack() {
        Position first = new Position(3, 3);
        Position second = new Position(3, 4);
        Hud hud = new Hud(3, 0, 298, BombType.NORMAL, false);
        WorldSnapshot dormant = playing(3, -1, new Sprite(1, EntityKind.LAVA_DORMANT, first),
                new Sprite(2, EntityKind.LAVA_DORMANT, second));
        List<Sprite> lavaWarnings = List.of(new Sprite(1, EntityKind.LAVA_WARNING, first),
                new Sprite(2, EntityKind.LAVA_WARNING, second));
        Set<Position> warningTiles = Set.of(first, second);
        WorldSnapshot warning = new WorldSnapshot(14, 10, lavaWarnings, warningTiles, hud, GameState.PLAYING,
                null, Set.of());
        WorldSnapshot alsoBoss = new WorldSnapshot(14, 10, lavaWarnings, warningTiles, hud, GameState.PLAYING,
                null, Set.of(first));
        WorldSnapshot eruption = playing(3, -1, new Sprite(1, EntityKind.LAVA_ERUPTING, first),
                new Sprite(2, EntityKind.LAVA_ERUPTING, second));

        assertEquals(Set.of(Effect.LAVA_WARNING), DesktopAudio.effectsBetween(dormant, warning));
        assertEquals(Set.of(Effect.WARNING), DesktopAudio.effectsBetween(warning, alsoBoss));
        assertEquals(Set.of(Effect.LAVA_ERUPT), DesktopAudio.effectsBetween(alsoBoss, eruption));
    }

    @Test
    void distinguishesPlacingAndKickingABombAndKeepsCoOpSteps() {
        Sprite secondPlayer = sprite(1, EntityKind.PLAYER_TWO, 1, 0);
        Sprite moved = sprite(1, EntityKind.PLAYER_TWO, 2, 0);
        Sprite placed = sprite(2, EntityKind.BOMB_NORMAL, 1, 0);
        Sprite sliding = new Sprite(2, EntityKind.BOMB_NORMAL, new Position(1, 0), .125f);
        Sprite slid = new Sprite(2, EntityKind.BOMB_NORMAL, new Position(0, 0), .125f);
        WorldSnapshot starting = playing(3, 3, secondPlayer);
        WorldSnapshot withBomb = playing(3, 3, moved, placed);
        WorldSnapshot withKick = playing(3, 3, moved, sliding);

        assertEquals(Set.of(Effect.STEP, Effect.PLACE), DesktopAudio.effectsBetween(starting, withBomb));
        assertEquals(Set.of(Effect.KICK), DesktopAudio.effectsBetween(withBomb, withKick));
        assertTrue(DesktopAudio.effectsBetween(withKick, playing(3, 3, moved, slid)).isEmpty());
    }

    @Test
    void usesOccupancyForPickupsAndSkipsFootstepWhenThePlayerRespawns() {
        Sprite player = sprite(1, EntityKind.PLAYER, 1, 0);
        Sprite respawned = sprite(1, EntityKind.PLAYER, 2, 0);
        Sprite pickup = sprite(3, EntityKind.POWER_UP_FIRE_UP, 2, 0);
        WorldSnapshot before = playing(3, -1, player, pickup);

        assertEquals(Set.of(Effect.STEP, Effect.PICKUP),
                DesktopAudio.effectsBetween(before, playing(3, -1, respawned)));
        assertEquals(Set.of(Effect.HURT, Effect.RESPAWN),
                DesktopAudio.effectsBetween(before, playing(2, -1, respawned, pickup)));
        assertTrue(DesktopAudio.effectsBetween(before, playing(3, -1, player)).isEmpty());
    }

    @Test
    void ignoresNewSessionSpawnsAndPlaysAResultOnlyOnce() {
        Sprite bomb = sprite(1, EntityKind.BOMB_REMOTE, 1, 0);
        WorldSnapshot paused = snapshot(GameState.PAUSED, 3, -1, bomb);
        WorldSnapshot restarted = playing(3, -1);
        WorldSnapshot won = snapshot(GameState.WIN, 3, -1);
        WorldSnapshot timedOut = new WorldSnapshot(14, 10, List.of(), Set.of(),
                new Hud(3, 0, 0, BombType.NORMAL, false), GameState.LOSE);

        assertTrue(DesktopAudio.effectsBetween(paused, restarted).isEmpty());
        assertEquals(Set.of(Effect.WIN), DesktopAudio.effectsBetween(restarted, won));
        assertEquals(Set.of(Effect.LOSE), DesktopAudio.effectsBetween(restarted, timedOut));
        assertTrue(DesktopAudio.effectsBetween(won, snapshot(GameState.WIN, 3, -1)).isEmpty());
        assertTrue(DesktopAudio.effectsBetween(timedOut, timedOut.withPanel(null)).isEmpty());
    }

    @Test
    void playsBlastPlayerDownAndGameOverWhenABombEndsTheRound() {
        Sprite bomb = sprite(1, EntityKind.BOMB_NORMAL, 3, 3);
        Sprite explosion = sprite(2, EntityKind.EXPLOSION, 3, 3);
        WorldSnapshot before = playing(1, -1, bomb);
        WorldSnapshot lost = snapshot(GameState.LOSE, 0, -1, explosion);

        assertEquals(Set.of(Effect.BLAST, Effect.PLAYER_DOWN, Effect.LOSE),
                DesktopAudio.effectsBetween(before, lost));
        assertTrue(DesktopAudio.effectsBetween(lost, lost.withPanel(null)).isEmpty());
    }

    @Test
    void playsPlayerDownForEitherCoOpPlayerWithoutEndingTheRound() {
        WorldSnapshot before = playing(1, 1);
        WorldSnapshot firstDown = playing(0, 1);
        WorldSnapshot secondDown = playing(1, 0);

        assertEquals(Set.of(Effect.PLAYER_DOWN), DesktopAudio.effectsBetween(before, firstDown));
        assertEquals(Set.of(Effect.PLAYER_DOWN), DesktopAudio.effectsBetween(before, secondDown));
        assertTrue(DesktopAudio.effectsBetween(secondDown, playing(1, 0)).isEmpty());
    }

    @Test
    void playsBothLifeLossAndRespawnCuesOnceInCoOp() {
        WorldSnapshot before = playing(3, 3);
        WorldSnapshot after = playing(2, 2);
        assertEquals(Set.of(Effect.HURT, Effect.RESPAWN), DesktopAudio.effectsBetween(before, after));
        assertTrue(DesktopAudio.effectsBetween(after, playing(2, 2)).isEmpty());
    }

    private static Sprite sprite(long id, EntityKind kind, int col, int row) {
        return new Sprite(id, kind, new Position(col, row));
    }

    private static WorldSnapshot playing(int first, int second, Sprite... sprites) {
        return snapshot(GameState.PLAYING, first, second, sprites);
    }

    private static WorldSnapshot snapshot(GameState state, int first, int second, Sprite... sprites) {
        return new WorldSnapshot(14, 10, List.of(sprites), Set.of(),
                new Hud(first, 0, 300, BombType.NORMAL, false, second), state);
    }
}
