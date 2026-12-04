package nangorblast.view.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import nangorblast.core.BombType;
import nangorblast.core.Direction;
import nangorblast.core.EntityKind;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.model.boss.BossAttackState;
import nangorblast.view.WorldSnapshot;
import nangorblast.view.WorldSnapshot.BossAttackType;
import nangorblast.view.WorldSnapshot.BossView;
import nangorblast.view.WorldSnapshot.Hud;
import nangorblast.view.WorldSnapshot.Sprite;
import org.junit.jupiter.api.Test;

class SceneAnimationTest {

    private final SceneAnimation animation = new SceneAnimation();

    @Test
    void interpolatesBossMotionBetweenTicksAndFreezesItWhilePaused() {
        var sprite = new Sprite(5, EntityKind.BOSS, new Position(8, 6));
        var status = new BossView(BossAttackType.SPIN, BossAttackState.ACTIVE, Direction.RIGHT,
                Set.of(new Position(9, 6)), 1, .70f, false);
        var hud = new Hud(3, 0, 300, BombType.NORMAL, false);
        var playing = new WorldSnapshot(14, 10, List.of(sprite), Set.of(), hud, GameState.PLAYING,
                null, Set.of(), Map.of(sprite.id(), status));
        animation.update(playing, 0);
        assertEquals(.30f, animation.bossProgress(status), .001f);
        animation.update(playing, .026f);
        assertEquals(.326f, animation.bossProgress(status), .001f);

        var paused = new WorldSnapshot(14, 10, List.of(sprite), Set.of(), hud, GameState.PAUSED,
                null, Set.of(), Map.of(sprite.id(), status));
        animation.update(paused, .05f);
        float frozen = animation.bossProgress(status);
        animation.update(paused, 2);
        assertEquals(frozen, animation.bossProgress(status));
    }

    @Test
    void travelsAtAnEvenPaceThroughoutAnAdjacentPlayerStep() {
        Sprite first = actor(1, 1);
        Sprite next = actor(2, 1);
        animation.update(frame(GameState.PLAYING, 3, first), 0);
        WorldSnapshot moved = frame(GameState.PLAYING, 3, next);
        animation.update(moved, .02f);
        assertEquals(1.5f, animation.pose(next).x());
        animation.update(moved, .10f);
        assertEquals(1.9f, animation.pose(next).x(), .002f);
        assertTrue(animation.pose(next).y() > 0);
        animation.update(moved, .10f);
        assertEquals(2.3f, animation.pose(next).x(), .002f);
        animation.update(moved, .05f);
        assertEquals(SceneAnimation.Pose.at(next.position()), animation.pose(next));

        Sprite following = actor(3, 1);
        WorldSnapshot chained = frame(GameState.PLAYING, 3, following);
        animation.update(chained, 0);
        animation.update(chained, .05f);
        assertEquals(2.7f, animation.pose(following).x(), .002f);
        assertEquals(new Position(2, 1), moved.sprites().getFirst().position());
    }

    @Test
    void freezesTheVisualPoseOnPauseAndFinishesAfterResume() {
        Sprite first = actor(1, 1);
        Sprite next = actor(2, 1);
        animation.update(frame(GameState.PLAYING, 3, first), 0);
        WorldSnapshot moved = frame(GameState.PLAYING, 3, next);
        animation.update(moved, 0);
        animation.update(moved, .09f);
        var midway = animation.pose(next);
        var running = animation.playerPose(next);
        WorldSnapshot pause = frame(GameState.PAUSED, 3, next);
        animation.update(pause, .10f);
        animation.update(pause, 8);
        assertEquals(midway, animation.pose(next));
        assertEquals(running, animation.playerPose(next));
        animation.update(moved, .10f);
        assertEquals(midway, animation.pose(next));
        assertEquals(running, animation.playerPose(next));
        animation.update(moved, .10f);
        animation.update(moved, .10f);
        assertEquals(SceneAnimation.Pose.at(next.position()), animation.pose(next));
    }

    @Test
    void playerFacesTheMoveAndAlternatesStridesWithACompressedLanding() {
        Sprite first = actor(1, 1);
        Sprite east = actor(2, 1);
        animation.update(frame(GameState.PLAYING, 3, first), 0);
        WorldSnapshot moved = frame(GameState.PLAYING, 3, east);
        animation.update(moved, 0);
        assertEquals(0f, animation.playerPose(east).heading());
        animation.update(moved, .09f);
        var run = animation.playerPose(east);
        assertTrue(run.heading() > 0 && run.heading() < 90);
        assertTrue(run.stride() < 0);
        assertTrue(run.body().heightScale() > 1);
        animation.update(moved, .10f);
        animation.update(moved, .02f);
        assertTrue(animation.playerPose(east).body().heightScale() < 1);
        animation.update(moved, .05f);
        var rest = animation.playerPose(east);
        assertEquals(90f, rest.heading());
        assertEquals(0f, rest.stride(), .001f);
        assertEquals(0f, rest.body().y());
        assertEquals(2.5f, rest.body().x());

        Sprite north = actor(2, 0);
        WorldSnapshot turned = frame(GameState.PLAYING, 3, north);
        animation.update(turned, 0);
        assertEquals(rest.heading(), animation.playerPose(north).heading());
        animation.update(turned, .09f);
        var nextStride = animation.playerPose(north);
        assertTrue(nextStride.heading() > 90 && nextStride.heading() < 180);
        assertTrue(nextStride.stride() > 0);
    }

    @Test
    void idleBreathingChangesTheBodyScaleAtTheSameTile() {
        Sprite player = actor(1, 1);
        WorldSnapshot idle = frame(GameState.PLAYING, 3, player);
        animation.update(idle, 0);
        var rest = animation.playerPose(player);
        animation.update(idle, .1f);
        animation.update(idle, .1f);
        var breath = animation.playerPose(player);
        assertEquals(rest.body().x(), breath.body().x());
        assertEquals(rest.body().z(), breath.body().z());
        assertEquals(0f, breath.stride());
        assertTrue(breath.body().heightScale() > rest.body().heightScale());
    }

    @Test
    void adjacentRespawnAndLongJumpsSnapWithoutWalkingThroughTheArena() {
        Sprite first = actor(1, 1);
        Sprite spawn = actor(2, 1);
        animation.update(frame(GameState.PLAYING, 3, first), 0);
        animation.update(frame(GameState.PLAYING, 2, spawn), .04f);
        assertEquals(SceneAnimation.Pose.at(spawn.position()), animation.pose(spawn));
        Sprite elsewhere = actor(10, 4);
        animation.update(frame(GameState.PLAYING, 2, elsewhere), .04f);
        assertEquals(SceneAnimation.Pose.at(elsewhere.position()), animation.pose(elsewhere));
    }

    @Test
    void brieflyLightsOnlyTheRespawnedPlayer() {
        Sprite first = actor(1, 1);
        Sprite second = new Sprite(2, EntityKind.PLAYER_TWO, new Position(1, 2));
        List<Sprite> players = List.of(first, second);
        var before = new Hud(3, 0, 300, BombType.NORMAL, false, 3, false);
        var protectedSecond = new Hud(3, 0, 300, BombType.NORMAL, false, 2, true);
        animation.update(new WorldSnapshot(14, 10, players, Set.of(), before, GameState.PLAYING), 0);
        var respawn = new WorldSnapshot(14, 10, players, Set.of(), protectedSecond, GameState.PLAYING);
        animation.update(respawn, .02f);
        assertEquals(0, animation.respawnGlow(second));
        animation.update(respawn, .065f);
        assertEquals(.5f, animation.respawnGlow(second), .001f);
        assertEquals(0, animation.respawnGlow(first));
        animation.update(respawn, .065f);
        assertEquals(1, animation.respawnGlow(second));

        var paused = new WorldSnapshot(14, 10, players, Set.of(), protectedSecond, GameState.PAUSED);
        animation.update(paused, 8);
        assertEquals(1, animation.respawnGlow(second));
        animation.update(respawn, 0);
        animation.update(respawn, .10f);
        animation.update(respawn, .10f);
        float fading = animation.respawnGlow(second);
        assertTrue(fading > 0 && fading < 1);
        for (int frame = 0; frame < 3; frame++) {
            animation.update(respawn, .10f);
        }
        assertEquals(0, animation.respawnGlow(second));
    }

    @Test
    void explosionExpandsThenShrinksWhileEmbersRiseWithoutResettingOnNewSnapshots() {
        Sprite fire = new Sprite(4, EntityKind.EXPLOSION, new Position(2, 1));
        animation.update(frame(GameState.PLAYING, 3, fire), 0);
        var ignition = animation.pose(fire);
        var firstEmbers = animation.accent(fire);
        animation.update(frame(GameState.PLAYING, 3, fire), .08f);
        animation.update(frame(GameState.PLAYING, 3, fire), .06f);
        var burst = animation.pose(fire);
        assertTrue(burst.xzScale() > ignition.xzScale());
        for (int frame = 0; frame < 4; frame++) {
            animation.update(frame(GameState.PLAYING, 3, fire), .10f);
        }
        assertTrue(animation.pose(fire).xzScale() < burst.xzScale());
        assertTrue(animation.accent(fire).y() > firstEmbers.y());
    }

    @Test
    void aNewBombBouncesThenRestsAtThePublishedTile() {
        Position tile = new Position(2, 1);
        Sprite bomb = new Sprite(4, EntityKind.BOMB_NORMAL, tile);
        animation.update(frame(GameState.PLAYING, 3, bomb), 0);
        assertTrue(animation.pose(bomb).xzScale() < 1);
        animation.update(frame(GameState.PLAYING, 3, bomb), .10f);
        var raised = animation.pose(bomb);
        assertTrue(raised.y() > 0);
        assertEquals(2.5f, raised.x());
        assertEquals(1.5f, raised.z());
        animation.update(frame(GameState.PLAYING, 3, bomb), .10f);
        assertTrue(animation.pose(bomb).heightScale() < 1);
        animation.update(frame(GameState.PLAYING, 3, bomb), .10f);
        assertEquals(SceneAnimation.Pose.at(tile), animation.pose(bomb));
    }

    @Test
    void warningStartsFreshWhenItsTileReturnsAfterBeingCleared() {
        Position tile = new Position(3, 2);
        WorldSnapshot warned = new WorldSnapshot(14, 10, List.of(), Set.of(tile),
                new Hud(3, 0, 300, BombType.NORMAL, false), GameState.PLAYING);
        animation.update(warned, 0);
        var initial = animation.warningMarker(tile);
        animation.update(warned, .10f);
        assertTrue(animation.warningMarker(tile).y() > initial.y());
        animation.update(frame(GameState.PLAYING, 3), .10f);
        animation.update(warned, .10f);
        assertEquals(initial, animation.warningMarker(tile));
    }

    @Test
    void lavaBubblesAndCrystalGlintsUseStaggeredTimingAndFreezeOnPause() {
        Position tile = new Position(5, 3);
        Sprite dormant = new Sprite(9, EntityKind.LAVA_DORMANT, tile);
        WorldSnapshot playing = frame(GameState.PLAYING, 3, dormant);
        animation.update(playing, 0);
        var firstBubble = animation.lavaBubble(tile, 0);
        assertNotEquals(firstBubble.xzScale(), animation.lavaBubble(tile, 1).xzScale());
        var firstGlint = animation.crystalGlint(-.30f, -.30f, 0);

        animation.update(playing, .1f);
        var nextBubble = animation.lavaBubble(tile, 0);
        var nextGlint = animation.crystalGlint(-.30f, -.30f, 0);
        double backdropTime = animation.backdropTime();
        assertNotEquals(firstBubble.xzScale(), nextBubble.xzScale());
        assertNotEquals(firstGlint.xzScale(), nextGlint.xzScale());
        assertEquals(tile.col(), (int) nextBubble.x());
        assertEquals(tile.row(), (int) nextBubble.z());

        WorldSnapshot paused = frame(GameState.PAUSED, 3, dormant);
        animation.update(paused, .1f);
        animation.update(paused, 3);
        assertEquals(nextBubble, animation.lavaBubble(tile, 0));
        assertEquals(nextGlint, animation.crystalGlint(-.30f, -.30f, 0));
        assertEquals(backdropTime, animation.backdropTime());
        animation.update(frame(GameState.MENU, 3, dormant), .1f);
        assertTrue(animation.backdropTime() > backdropTime);
    }

    @Test
    void anAdjacentBlastCreatesFragmentsForTheDestroyedCrateUntilTheySettle() {
        Position tile = new Position(4, 1);
        Sprite crate = new Sprite(11, EntityKind.DESTRUCTIBLE_BLOCK, tile);
        Sprite reinforced = new Sprite(12, EntityKind.REINFORCED_BLOCK, new Position(3, 2));
        Sprite unrelated = new Sprite(13, EntityKind.DESTRUCTIBLE_BLOCK, new Position(9, 7));
        Sprite blast = new Sprite(14, EntityKind.EXPLOSION, new Position(3, 1));
        animation.update(frame(GameState.PLAYING, 3, crate, reinforced, unrelated), 0);
        WorldSnapshot exploded = frame(GameState.PLAYING, 3, reinforced, blast);
        animation.update(exploded, .05f);

        assertEquals(Set.of(tile), animation.shatteringTiles());
        assertEquals(EntityKind.DESTRUCTIBLE_BLOCK, animation.shatteredKind(tile));
        var first = animation.blockFragments(tile);
        animation.update(exploded, .1f);
        assertTrue(animation.blockFragments(tile).y() > first.y());
        assertTrue(animation.blockFragments(tile).xzScale() > first.xzScale());
        for (int frame = 0; frame < 4; frame++) {
            animation.update(exploded, .1f);
        }
        assertTrue(animation.shatteringTiles().isEmpty());
    }

    @Test
    void lavaKeepsItsTileAndStartsTheRisingPlumeWhenItsStateChanges() {
        Position tile = new Position(5, 3);
        Sprite dormant = new Sprite(9, EntityKind.LAVA_DORMANT, tile);
        Sprite warning = new Sprite(9, EntityKind.LAVA_WARNING, tile);
        Sprite eruption = new Sprite(9, EntityKind.LAVA_ERUPTING, tile);
        animation.update(frame(GameState.PLAYING, 3, dormant), 0);
        animation.update(frame(GameState.PLAYING, 3, warning), .1f);
        assertEquals(.08f, animation.accent(warning).y(), .0001f);
        WorldSnapshot active = frame(GameState.PLAYING, 3, eruption);
        animation.update(active, .1f);
        var firstPlume = animation.accent(eruption);
        animation.update(active, .10f);
        animation.update(active, .10f);
        assertTrue(animation.accent(eruption).heightScale() > firstPlume.heightScale());
        assertEquals(SceneAnimation.Pose.at(tile), animation.pose(eruption));
    }

    private static Sprite actor(int col, int row) {
        return new Sprite(1, EntityKind.PLAYER, new Position(col, row), .25f);
    }

    private static WorldSnapshot frame(GameState state, int lives, Sprite... sprites) {
        return new WorldSnapshot(14, 10, List.of(sprites), Set.of(), new Hud(lives, 0, 300, BombType.NORMAL, false),
                state);
    }
}
