package nangorblast.view.gui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelCache;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.ScreenUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import nangorblast.core.EntityKind;
import nangorblast.core.Position;
import nangorblast.view.Renderer;
import nangorblast.view.WorldSnapshot;
import nangorblast.view.WorldSnapshot.Sprite;
import nangorblast.view.gui.SceneAnimation.PlayerPose;
import nangorblast.view.gui.SceneAnimation.Pose;

/** Draws game snapshots on a 3D stage viewed from the front. Runs only on the window thread. */
final class GuiRenderer implements Renderer, Disposable {

    private static final Color BACKGROUND = new Color(0x21172EFF);
    private final PerspectiveCamera camera = new PerspectiveCamera();
    private final QuarryBackdrop backdrop = new QuarryBackdrop();
    private final ModelBatch batch = new ModelBatch();
    private final ModelCache ground = new ModelCache();
    private final StageModels models = new StageModels();
    private final ModelInstance firstRespawnLight = new ModelInstance(models.respawnLight);
    private final ModelInstance secondRespawnLight = new ModelInstance(models.respawnLight);
    private final Environment lights = new Environment();
    private final SceneAnimation animation = new SceneAnimation();
    private final Map<Long, MountedSprite> mounted = new HashMap<>();
    private final Array<ModelInstance> pieces = new Array<>();
    private final Array<ModelInstance> wallShadows = new Array<>();
    private final Array<ModelInstance> pieceShadows = new Array<>();
    private final Array<MountedSprite> animated = new Array<>();
    private final Array<ModelInstance> warningPieces = new Array<>();
    private final Array<WarningMarker> warningMarkers = new Array<>();
    private final Array<CrystalGlint> crystalGlints = new Array<>();
    private final Array<ModelInstance> ambientPieces = new Array<>();
    private final Map<Position, ModelInstance> debris = new HashMap<>();
    private List<Sprite> rocks = List.of();
    private long revision;
    private WorldSnapshot last;
    private PlayerAppearances appearances = PlayerAppearances.DEFAULT;
    private boolean styleChanged;
    private int windowWidth;
    private int windowHeight;

    GuiRenderer() {
        lights.set(new ColorAttribute(ColorAttribute.AmbientLight, .52f, .55f, .70f, 1));
        lights.add(new DirectionalLight().set(.92f, .85f, .80f, .48f, -.78f, .42f));
        lights.add(new DirectionalLight().set(.18f, .22f, .31f, -.58f, -.47f, -.56f));
    }

    @Override
    public void render(WorldSnapshot snapshot) {
        render(snapshot, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    void renderLobby(WorldSnapshot snapshot) {
        animation.update(snapshot, Gdx.graphics.getDeltaTime());
        drawBackdrop();
    }

    void renderLoading(WorldSnapshot snapshot) {
        animation.update(snapshot, Gdx.graphics.getDeltaTime());
        ScreenUtils.clear(BACKGROUND, true);
        drawLoadingBackdrop(1);
    }

    void drawLoadingBackdrop(float opacity) {
        backdrop.draw(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), 0, opacity, 1.02f);
    }

    void setAppearances(PlayerAppearances selection) {
        if (!appearances.equals(selection)) {
            appearances = selection;
            styleChanged = true;
        }
    }

    /** Draws the arena in the lower-right portion of the window reserved by the overlay. */
    void render(WorldSnapshot snapshot, int left, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }

        boolean boardChanged = last == null || snapshot.width() != last.width() || snapshot.height() != last.height();
        if (boardChanged || width != windowWidth || height != windowHeight) {
            BoardCamera.fit(camera, snapshot.width(), snapshot.height(), width, height);
            windowWidth = width;
            windowHeight = height;
        }
        animation.update(snapshot, Gdx.graphics.getDeltaTime());
        if (boardChanged || styleChanged || !snapshot.sprites().equals(last.sprites())) {
            updateGround(snapshot, boardChanged);
            updatePieces(snapshot);
            styleChanged = false;
        }
        if (boardChanged || !snapshot.bossWarnings().equals(last.bossWarnings())) {
            updateWarnings(snapshot);
        }
        animatePieces(snapshot);
        last = snapshot;

        drawBackdrop();
        HdpiUtils.glViewport(left, 0, width, height);
        batch.begin(camera);
        batch.render(ground, lights);
        batch.render(pieces, lights);
        batch.render(wallShadows);
        batch.render(pieceShadows);
        batch.render(warningPieces, lights);
        batch.render(ambientPieces, lights);
        renderDebris();
        batch.end();
    }

    private void drawBackdrop() {
        ScreenUtils.clear(BACKGROUND, true);
        backdrop.draw(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), animation.backdropTime());
    }

    private void renderDebris() {
        var tiles = animation.shatteringTiles();
        debris.keySet().retainAll(tiles);
        for (Position tile : tiles) {
            ModelInstance fragments = debris.computeIfAbsent(tile,
                    position -> new ModelInstance(models.fragments(animation.shatteredKind(position))));
            place(fragments, animation.blockFragments(tile));
            batch.render(fragments, lights);
        }
    }

    private void updateGround(WorldSnapshot snapshot, boolean boardChanged) {
        List<Sprite> currentRocks = snapshot.sprites().stream()
                .filter(sprite -> sprite.kind() == EntityKind.INDESTRUCTIBLE_BLOCK).toList();
        if (!boardChanged && currentRocks.equals(rocks)) {
            return;
        }
        rocks = currentRocks;
        int width = snapshot.width();
        int height = snapshot.height();
        float centerX = width * .5f;
        float centerZ = height * .5f;
        crystalGlints.clear();
        wallShadows.clear();
        ground.begin();
        ground.add(slab(models.base, centerX, -.352f, centerZ, width + 1.30f, .49f, height + 1.30f));
        ground.add(slab(models.stratum, centerX, -.177f, centerZ, width + 1.37f, .071f, height + 1.37f));
        ground.add(slab(models.deck, centerX, -.103f, centerZ, width + 1.17f, .146f, height + 1.17f));
        for (float z : new float[] {-.35f, height + .35f}) {
            ground.add(slab(models.rim, centerX, .008f, z, width + .77f, .066f, .071f));
        }
        for (float x : new float[] {-.35f, width + .35f}) {
            ground.add(slab(models.rim, x, .008f, centerZ, .071f, .066f, height + .70f));
        }
        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
                ground.add(new ModelInstance(models.floor(col, row), col + .5f, 0, row + .5f));
            }
        }
        for (Sprite rock : rocks) {
            Position tile = rock.position();
            ground.add(new ModelInstance(models.model(rock, appearances.playerOne()), tile.col() + .5f, 0, tile.row() + .5f));
            ModelInstance shadow = new ModelInstance(models.contactShadow);
            placeShadow(shadow, Pose.at(tile), 1.03f);
            wallShadows.add(shadow);
        }
        for (float x : new float[] {-.30f, width + .30f}) {
            for (float z : new float[] {-.30f, height + .30f}) {
                ground.add(new ModelInstance(models.crystals, x, -.08f, z));
                crystalGlints.add(new CrystalGlint(x, z, new ModelInstance(models.crystalGlint)));
            }
        }
        ground.end();
    }

    private void updatePieces(WorldSnapshot snapshot) {
        pieces.clear();
        pieceShadows.clear();
        animated.clear();
        revision++;
        for (Sprite sprite : snapshot.sprites()) {
            if (sprite.kind() == EntityKind.INDESTRUCTIBLE_BLOCK) {
                continue;
            }
            boolean second = sprite.kind() == EntityKind.PLAYER_TWO;
            DeeperStyle appearance = appearances.forPlayer(second);
            Model model = models.model(sprite, appearance);
            if (model == null) {
                continue;
            }
            MountedSprite piece = mounted.get(sprite.id());
            if (piece == null || piece.model.model != model) {
                Model bubble = sprite.kind() == EntityKind.LAVA_DORMANT ? models.lavaBubble : null;
                piece = new MountedSprite(model, models.accent(sprite.kind()), bubble, models.contactShadow,
                        sprite.kind());
                mounted.put(sprite.id(), piece);
            }
            piece.sprite = sprite;
            piece.seen = revision;
            if (piece.rig != null) {
                StageModels.tintPlayer(piece.model, appearance);
            }
            pieces.add(piece.model);
            if (piece.shadow != null) {
                pieceShadows.add(piece.shadow);
            }
            if (piece.accent != null && piece.bubbles.length == 0) {
                pieces.add(piece.accent);
            }
            if (SceneAnimation.animates(sprite)) {
                animated.add(piece);
            } else {
                Pose pose = Pose.at(sprite.position());
                place(piece.model, pose);
                placeShadow(piece.shadow, pose, piece.shadowSize);
            }
        }
        mounted.values().removeIf(piece -> piece.seen != revision);
    }

    private void updateWarnings(WorldSnapshot snapshot) {
        warningPieces.clear();
        warningMarkers.clear();
        for (Position position : snapshot.bossWarnings()) {
            warningPieces.add(new ModelInstance(models.warning, position.col() + .5f, 0, position.row() + .5f));
            ModelInstance marker = new ModelInstance(models.warningMarker);
            warningPieces.add(marker);
            warningMarkers.add(new WarningMarker(position, marker));
        }
    }

    private void animatePieces(WorldSnapshot snapshot) {
        ambientPieces.clear();
        for (MountedSprite piece : animated) {
            Pose body;
            if (piece.bossRig != null) {
                var boss = snapshot.bosses().get(piece.sprite.id());
                float progress = boss == null ? 0 : animation.bossProgress(boss);
                body = piece.bossRig.place(piece.sprite.position(), boss, progress, models, ambientPieces);
            } else if (piece.rig == null) {
                body = animation.pose(piece.sprite);
                place(piece.model, body);
            } else {
                PlayerPose player = animation.playerPose(piece.sprite);
                body = player.body();
                piece.rig.place(player);
                showRespawnLight(piece.sprite, body);
            }
            placeShadow(piece.shadow, body, piece.shadowSize);
            if (piece.accent != null) {
                Pose pose = animation.accent(piece.sprite);
                if (piece.bubbles.length == 0) {
                    place(piece.accent, pose);
                } else {
                    showAmbient(piece.accent, pose);
                }
            }
            for (int index = 0; index < piece.bubbles.length; index++) {
                showAmbient(piece.bubbles[index], animation.lavaBubble(piece.sprite.position(), index));
            }
        }
        for (WarningMarker marker : warningMarkers) {
            place(marker.model(), animation.warningMarker(marker.tile()));
        }
        for (int index = 0; index < crystalGlints.size; index++) {
            CrystalGlint glint = crystalGlints.get(index);
            showAmbient(glint.model(), animation.crystalGlint(glint.x(), glint.z(), index));
        }
    }

    private void showAmbient(ModelInstance model, Pose pose) {
        if (pose.xzScale() >= .035f) {
            place(model, pose);
            ambientPieces.add(model);
        }
    }

    private void showRespawnLight(Sprite sprite, Pose body) {
        float glow = animation.respawnGlow(sprite);
        if (glow > 0) {
            ModelInstance light = sprite.kind() == EntityKind.PLAYER_TWO ? secondRespawnLight : firstRespawnLight;
            float spread = .85f + .18f * glow;
            light.transform.setToTranslation(body.x(), .025f, body.z()).scale(spread, 1, spread);
            light.materials.first().get(BlendingAttribute.class, BlendingAttribute.Type).opacity = glow;
            ambientPieces.add(light);
        }
    }

    private static void place(ModelInstance model, Pose pose) {
        model.transform.setToTranslation(pose.x(), pose.y(), pose.z())
                .scale(pose.xzScale(), pose.heightScale(), pose.xzScale());
    }

    private static void placeShadow(ModelInstance shadow, Pose body, float size) {
        if (shadow != null) {
            float offset = .13f * size + .17f * body.y();
            shadow.transform.setToTranslation(body.x() + offset, .008f, body.z() + offset)
                    .scale(size, 1, size * 1.08f);
        }
    }

    private static ModelInstance slab(Model model, float x, float y, float z, float width, float height, float depth) {
        ModelInstance instance = new ModelInstance(model, x, y, z);
        instance.transform.scale(width, height, depth);
        return instance;
    }

    @Override
    public void dispose() {
        backdrop.dispose();
        batch.dispose();
        ground.dispose();
        models.dispose();
    }

    private static final class MountedSprite {
        final ModelInstance model;
        final ModelInstance accent;
        final ModelInstance shadow;
        final float shadowSize;
        final ModelInstance[] bubbles;
        final PlayerRig rig;
        final BossRig bossRig;
        Sprite sprite;
        long seen;

        MountedSprite(Model shape, Model extra, Model bubble, Model softShadow, EntityKind kind) {
            model = new ModelInstance(shape);
            accent = extra == null ? null : new ModelInstance(extra);
            rig = kind == EntityKind.PLAYER || kind == EntityKind.PLAYER_TWO ? new PlayerRig(model) : null;
            bossRig = kind == EntityKind.BOSS ? new BossRig(model) : null;
            shadowSize = switch (kind) {
                case DESTRUCTIBLE_BLOCK, REINFORCED_BLOCK -> .99f;
                case BOSS -> .87f;
                case PLAYER, PLAYER_TWO, NORMAL_ENEMY -> .66f;
                case BOMB_NORMAL, BOMB_PUMPED, BOMB_REMOTE -> .49f;
                default -> 0;
            };
            shadow = shadowSize == 0 ? null : new ModelInstance(softShadow);
            bubbles = new ModelInstance[bubble == null ? 0 : SceneAnimation.LAVA_BUBBLE_COUNT];
            for (int index = 0; index < bubbles.length; index++) {
                bubbles[index] = new ModelInstance(bubble);
            }
        }
    }

    private static final class PlayerRig {
        private final ModelInstance model;
        private final Node leftArm;
        private final Node rightArm;
        private final Node leftLeg;
        private final Node rightLeg;

        PlayerRig(ModelInstance model) {
            this.model = model;
            leftArm = model.getNode(StageModels.LEFT_ARM);
            rightArm = model.getNode(StageModels.RIGHT_ARM);
            leftLeg = model.getNode(StageModels.LEFT_LEG);
            rightLeg = model.getNode(StageModels.RIGHT_LEG);
        }

        void place(PlayerPose pose) {
            Pose body = pose.body();
            model.transform.setToTranslation(body.x(), body.y(), body.z())
                    .rotate(Vector3.Y, pose.heading())
                    .rotate(Vector3.X, pose.lean())
                    .rotate(Vector3.Z, pose.roll())
                    .scale(body.xzScale(), body.heightScale(), body.xzScale());
            float armSwing = 54 * pose.stride();
            float armSpread = 10 + pose.armSpread();
            leftArm.rotation.setEulerAngles(0, -armSwing, -armSpread);
            rightArm.rotation.setEulerAngles(0, armSwing, armSpread);
            leftLeg.rotation.setFromAxis(Vector3.X, 40 * pose.stride());
            rightLeg.rotation.setFromAxis(Vector3.X, -40 * pose.stride());
            model.calculateTransforms();
        }
    }

    private record WarningMarker(Position tile, ModelInstance model) {
    }

    private record CrystalGlint(float x, float z, ModelInstance model) {
    }
}
