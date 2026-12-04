package nangorblast.view.gui;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import nangorblast.core.EntityKind;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.view.WorldSnapshot;
import nangorblast.view.WorldSnapshot.BossView;
import nangorblast.view.WorldSnapshot.Sprite;

/** Window-side animation clock and tracks. These poses never affect collisions or timers. */
final class SceneAnimation {

    private static final float MAX_FRAME_SECONDS = 0.10f;
    private static final float STEP_FRACTION = 0.72f;
    private static final float EXPLOSION_SECONDS = 0.5f;
    private static final float BOMB_BOUNCE_SECONDS = 0.24f;
    private static final float BLOCK_BURST_SECONDS = .48f;
    private static final float RESPAWN_LIGHT_RISE = .13f;
    private static final float RESPAWN_LIGHT_SECONDS = .54f;
    private static final float[] BUBBLE_X = {-.21f, .20f, .045f};
    private static final float[] BUBBLE_Z = {.10f, -.19f, .225f};
    static final int LAVA_BUBBLE_COUNT = BUBBLE_X.length;
    private final Map<Long, Track> tracks = new HashMap<>();
    private final Map<Position, Double> warnings = new HashMap<>();
    private final Map<Position, BlockBurst> blockBursts = new HashMap<>();
    private WorldSnapshot previous;
    private double snapshotTime;
    private double time;
    private double backdropTime;
    private long revision;

    record Pose(float x, float y, float z, float xzScale, float heightScale) {
        static Pose at(Position tile) {
            return new Pose(tile.col() + .5f, 0, tile.row() + .5f, 1, 1);
        }
    }

    record PlayerPose(Pose body, float heading, float lean, float roll, float stride, float armSpread) {
    }

    private record BlockBurst(EntityKind kind, double started) {
    }

    private static final class Track {
        private Sprite sprite;
        private float fromX;
        private float fromZ;
        private float seconds;
        private double started;
        private double appeared;
        private double respawnedAt = Double.NEGATIVE_INFINITY;
        private long seen;
        private float fromHeading;
        private float toHeading;
        private float strideSide = 1;

        Track(Sprite sprite, double now) {
            this.sprite = sprite;
            appeared = now;
            snap(sprite);
        }

        void update(Sprite next, double now, boolean respawned) {
            if (next.kind() != sprite.kind()) {
                appeared = now;
                snap(next);
            } else if (respawned) {
                snap(next);
            } else if (!next.position().equals(sprite.position())) {
                if (next.stepSeconds() > 0 && next.position().manhattanDistance(sprite.position()) == 1) {
                    Pose current = walkingPose(now);
                    fromX = current.x();
                    fromZ = current.z();
                    boolean player = isPlayer(next);
                    if (player) {
                        fromHeading = heading(progress(now));
                        toHeading = (float) Math.toDegrees(Math.atan2(
                                next.position().col() - sprite.position().col(),
                                next.position().row() - sprite.position().row()));
                        strideSide = -strideSide;
                    }
                    started = now;
                    seconds = next.stepSeconds() * (player ? 1f : STEP_FRACTION);
                } else {
                    snap(next);
                }
            }
            sprite = next;
        }

        private void snap(Sprite next) {
            fromX = next.position().col() + .5f;
            fromZ = next.position().row() + .5f;
            seconds = 0;
        }

        Pose walkingPose(double now) {
            Pose target = Pose.at(sprite.position());
            float progress = progress(now);
            if (progress >= 1) {
                return target;
            }
            boolean player = isPlayer(sprite);
            float travel = player ? progress : smooth(progress);
            float lift = (player ? .026f : .065f) * arch(progress);
            return new Pose(lerp(fromX, target.x(), travel), lift, lerp(fromZ, target.z(), travel), 1, 1);
        }

        float progress(double now) {
            return seconds == 0 ? 1 : clamp((float) ((now - started) / seconds));
        }

        float heading(float progress) {
            float turn = smooth(clamp(progress / .6f));
            float shortestTurn = (float) Math.IEEEremainder(toHeading - fromHeading, 360);
            return fromHeading + shortestTurn * turn;
        }
    }

    private static boolean isPlayer(Sprite sprite) {
        return sprite.kind() == EntityKind.PLAYER || sprite.kind() == EntityKind.PLAYER_TWO;
    }

    void update(WorldSnapshot snapshot, float frameSeconds) {
        GameState state = snapshot.state();
        float delta = Math.clamp(frameSeconds, 0, MAX_FRAME_SECONDS);
        if (state == GameState.MENU || state == GameState.PLAYING) {
            backdropTime += delta;
        }
        boolean playing = previous != null && previous.state() == GameState.PLAYING && state == GameState.PLAYING;
        if (playing) {
            time += delta;
            blockBursts.values().removeIf(burst -> time - burst.started() >= BLOCK_BURST_SECONDS);
        }
        if (snapshot == previous) {
            return;
        }
        if (previous != null && (previous.width() != snapshot.width() || previous.height() != snapshot.height()
                || (state == GameState.MENU && previous.state() != GameState.MENU)
                || (state == GameState.PLAYING && previous.state() != GameState.PLAYING
                        && playerId(previous) != playerId(snapshot)))) {
            tracks.clear();
            warnings.clear();
            blockBursts.clear();
            time = 0;
        } else if (playing) {
            startBlockBursts(snapshot);
        }
        boolean lostLife = previous != null && snapshot.hud().lives() < previous.hud().lives();
        boolean secondLostLife = previous != null && snapshot.hud().secondLives() >= 0
                && snapshot.hud().secondLives() < previous.hud().secondLives();
        revision++;
        for (Sprite sprite : snapshot.sprites()) {
            if (animates(sprite)) {
                Track track = tracks.computeIfAbsent(sprite.id(), ignored -> new Track(sprite, time));
                boolean lostPlayerLife = switch (sprite.kind()) {
                    case PLAYER -> lostLife;
                    case PLAYER_TWO -> secondLostLife;
                    default -> false;
                };
                track.update(sprite, time, lostPlayerLife);
                if (lostPlayerLife && state == GameState.PLAYING) {
                    int lives = sprite.kind() == EntityKind.PLAYER ? snapshot.hud().lives() : snapshot.hud().secondLives();
                    if (lives > 0) {
                        track.respawnedAt = time;
                    }
                }
                track.seen = revision;
            }
        }
        tracks.values().removeIf(track -> track.seen != revision);
        warnings.keySet().retainAll(snapshot.bossWarnings());
        for (Position warning : snapshot.bossWarnings()) {
            warnings.putIfAbsent(warning, time);
        }
        previous = snapshot;
        snapshotTime = time;
    }

    float bossProgress(BossView boss) {
        float duration = boss.duration();
        float sinceSnapshot = (float) Math.min(time - snapshotTime, MAX_FRAME_SECONDS);
        return duration <= 0 ? 1 : clamp((duration - boss.remaining() + sinceSnapshot) / duration);
    }

    double backdropTime() {
        return backdropTime;
    }

    private void startBlockBursts(WorldSnapshot snapshot) {
        var flames = snapshot.sprites().stream().filter(sprite -> sprite.kind() == EntityKind.EXPLOSION)
                .map(Sprite::position).toList();
        if (flames.isEmpty()) {
            return;
        }
        Set<Long> remaining = new HashSet<>();
        for (Sprite sprite : snapshot.sprites()) {
            if (isBreakable(sprite)) {
                remaining.add(sprite.id());
            }
        }
        for (Sprite sprite : previous.sprites()) {
            // Blasts end before a block tile, so a destroyed block can be next to the last flame.
            if (isBreakable(sprite) && !remaining.contains(sprite.id())
                    && flames.stream().anyMatch(flame -> sprite.position().manhattanDistance(flame) <= 1)) {
                blockBursts.put(sprite.position(), new BlockBurst(sprite.kind(), time));
            }
        }
    }

    private static boolean isBreakable(Sprite sprite) {
        return sprite.kind() == EntityKind.DESTRUCTIBLE_BLOCK || sprite.kind() == EntityKind.REINFORCED_BLOCK;
    }

    private static long playerId(WorldSnapshot snapshot) {
        return snapshot.sprites().stream().filter(sprite -> sprite.kind() == EntityKind.PLAYER)
                .mapToLong(Sprite::id).findFirst().orElse(-1);
    }

    Set<Position> shatteringTiles() {
        return blockBursts.keySet();
    }

    EntityKind shatteredKind(Position tile) {
        return blockBursts.get(tile).kind();
    }

    Pose blockFragments(Position tile) {
        float progress = clamp((float) ((time - blockBursts.get(tile).started()) / BLOCK_BURST_SECONDS));
        float height = .24f + .43f * arch(progress) - .23f * progress;
        float size = 1 - .96f * smooth(clamp((progress - .65f) / .35f));
        float spread = .56f + .87f * (1 - (1 - progress) * (1 - progress));
        return new Pose(tile.col() + .5f, height, tile.row() + .5f, spread * size, size);
    }

    static boolean animates(Sprite sprite) {
        return sprite.stepSeconds() > 0 || switch (sprite.kind()) {
            case PLAYER, PLAYER_TWO, BOSS, BOMB_NORMAL, BOMB_PUMPED, BOMB_REMOTE,
                    EXPLOSION, LAVA_DORMANT, LAVA_WARNING, LAVA_ERUPTING -> true;
            default -> false;
        };
    }

    Pose pose(Sprite sprite) {
        Track track = tracks.get(sprite.id());
        if (track == null) {
            return Pose.at(sprite.position());
        }
        float age = (float) (time - track.appeared);
        Pose center = Pose.at(sprite.position());
        return switch (sprite.kind()) {
            case BOMB_NORMAL, BOMB_PUMPED, BOMB_REMOTE -> bombBounce(track.walkingPose(time), age);
            case EXPLOSION -> {
                float progress = clamp(age / EXPLOSION_SECONDS);
                float expansion = smooth(clamp(progress / .25f));
                float decay = smooth(clamp((progress - .25f) / .75f));
                yield new Pose(center.x(), 0, center.z(), .58f + .50f * expansion - .50f * decay,
                        .52f + .79f * expansion - .94f * decay);
            }
            case LAVA_DORMANT -> new Pose(center.x(), 0, center.z(), 1, .94f + .10f * pulse(age, 2.4f));
            case LAVA_WARNING -> new Pose(center.x(), 0, center.z(), 1, 1 + .30f * pulse(age, .80f));
            case LAVA_ERUPTING -> new Pose(center.x(), 0, center.z(), 1, 1);
            default -> track.walkingPose(time);
        };
    }

    PlayerPose playerPose(Sprite sprite) {
        Track track = tracks.get(sprite.id());
        if (track == null) {
            return new PlayerPose(Pose.at(sprite.position()), 0, 0, 0, 0, 0);
        }
        float progress = track.progress(time);
        float hop = arch(progress);
        float stride = track.strideSide * hop;
        float landing = arch(clamp((progress - .68f) / .32f));
        float breath = .032f * pulse((float) (time - track.appeared), 1.8f);
        float height = 1 + breath * (1 - hop) + .06f * hop - .10f * landing;
        float width = 1 / (float) Math.sqrt(height);
        Pose travel = track.walkingPose(time);
        Pose body = new Pose(travel.x(), travel.y() + .025f * hop, travel.z(), width, height);
        return new PlayerPose(body, track.heading(progress), 10 * hop, -6 * stride, stride, 6 * landing);
    }

    float respawnGlow(Sprite sprite) {
        Track track = tracks.get(sprite.id());
        if (track == null) {
            return 0;
        }
        float age = (float) (time - track.respawnedAt);
        float rise = smooth(clamp(age / RESPAWN_LIGHT_RISE));
        float fade = smooth(clamp((age - RESPAWN_LIGHT_RISE) / (RESPAWN_LIGHT_SECONDS - RESPAWN_LIGHT_RISE)));
        return rise * (1 - fade);
    }

    private static Pose bombBounce(Pose center, float age) {
        float progress = clamp(age / BOMB_BOUNCE_SECONDS);
        float hop = arch(progress);
        float landing = arch(clamp((progress - .55f) / .45f));
        float size = lerp(.74f, 1, smooth(clamp(progress / .4f)));
        return new Pose(center.x(), .19f * hop, center.z(),
                size * (1 + .14f * landing), size * (1 + .1f * hop - .22f * landing));
    }

    Pose accent(Sprite sprite) {
        Pose center = Pose.at(sprite.position());
        Track track = tracks.get(sprite.id());
        float age = track == null ? 0 : (float) (time - track.appeared);
        return switch (sprite.kind()) {
            case EXPLOSION -> {
                float progress = clamp(age / EXPLOSION_SECONDS);
                yield new Pose(center.x(), .12f + .42f * progress, center.z(),
                        .66f + .40f * progress, 1f - .80f * progress);
            }
            case LAVA_DORMANT -> {
                Position tile = sprite.position();
                float progress = clamp((lavaPhase(tile, 0) - .44f) / .36f);
                float burst = arch(progress);
                Pose source = lavaBubble(tile, 0);
                yield new Pose(source.x(), .12f + .36f * burst, source.z(),
                        .015f + (.62f + .63f * progress) * burst, .015f + burst);
            }
            case LAVA_WARNING -> new Pose(center.x(), .08f + .09f * pulse(age, .80f), center.z(), 1, 1);
            case LAVA_ERUPTING -> {
                float rise = smooth(clamp(age / .22f));
                yield new Pose(center.x(), .04f, center.z(), .80f + .18f * rise,
                        .36f + .70f * rise + .10f * pulse(age, .95f));
            }
            default -> center;
        };
    }

    Pose lavaBubble(Position tile, int index) {
        float phase = lavaPhase(tile, index);
        float swell = smooth(clamp(phase / .46f));
        float collapse = smooth(clamp((phase - .46f) / .15f));
        float size = .015f + 1.10f * swell * (1 - collapse);
        float x = tile.col() + .5f + BUBBLE_X[index] + .10f * (swell - .5f);
        float z = tile.row() + .5f + BUBBLE_Z[index] - .075f * swell;
        return new Pose(x, .092f + .22f * swell, z, size, size);
    }

    private float lavaPhase(Position tile, int index) {
        double offset = .17 * tile.col() + .28 * tile.row() + .43 * index;
        return cycle(time + offset, 1.4 + .21 * index);
    }

    Pose crystalGlint(float x, float z, int index) {
        float phase = cycle(time + .26 + .46 * index, 1.9 + .17 * index);
        float rise = clamp((phase - .12f) / .37f);
        float size = .015f + 1.03f * arch(rise);
        return new Pose(x + .07f - .13f * rise, .49f + .30f * rise, z - .06f, size, size);
    }

    Pose warningMarker(Position tile) {
        double age = time - warnings.getOrDefault(tile, time);
        float lift = .32f + .15f * pulse((float) age, .78f);
        return new Pose(tile.col() + .5f, lift, tile.row() + .5f, 1, 1);
    }

    private static float pulse(float seconds, float period) {
        return .5f - .5f * (float) Math.cos(seconds * 2.0 * Math.PI / period);
    }

    private static float cycle(double seconds, double period) {
        return (float) ((seconds % period) / period);
    }

    private static float arch(float progress) {
        return progress > 0 && progress < 1 ? (float) Math.sin(Math.PI * progress) : 0;
    }

    private static float clamp(float value) {
        return Math.clamp(value, 0, 1);
    }

    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }

    private static float lerp(float from, float to, float t) {
        return from + (to - from) * t;
    }
}
