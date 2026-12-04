package nangorblast.view.gui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder.VertexInfo;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.CylinderShapeBuilder;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import java.util.HashMap;
import java.util.Map;

/** Renders Deeper in the lobby and loading screen. */
final class LobbyAvatar implements Disposable {

    private static final int PODIUM_SIDES = 48;
    private final ModelBatch batch = new ModelBatch();
    private final PerspectiveCamera camera = new PerspectiveCamera();
    private final Environment lights = new Environment();
    private final Model podium = podiumModel();
    private final ModelInstance platform = new ModelInstance(podium);
    private final Map<Geometry, AvatarPose> avatars = new HashMap<>();
    private float time;
    private int previousWidth;
    private int previousHeight;

    LobbyAvatar() {
        camera.fieldOfView = 36f;
        camera.near = .1f;
        camera.far = 30f;
        lights.set(ColorAttribute.createAmbientLight(.57f, .61f, .77f, 1));
        lights.add(new DirectionalLight().set(.78f, .76f, .76f, -.45f, -.78f, -.42f));
        lights.add(new DirectionalLight().set(.21f, .12f, .29f, .68f, -.36f, .45f));
    }

    void draw(DeeperStyle style, int left, int bottom, int width, int height, float frameSeconds,
              boolean manualHeading, float heading) {
        if (width <= 0 || height <= 0) {
            return;
        }
        time += Math.clamp(frameSeconds, 0, .10f);
        AvatarPose avatar = avatarFor(style);
        avatar.animate(time, manualHeading, heading);
        render(avatar, left, bottom, width, height, true);
    }

    void drawLoading(DeeperStyle style, int left, int bottom, int width, int height, float elapsed) {
        if (width <= 0 || height <= 0) {
            return;
        }
        AvatarPose avatar = avatarFor(style);
        avatar.animateLoading(elapsed);
        render(avatar, left, bottom, width, height, false);
    }

    private AvatarPose avatarFor(DeeperStyle style) {
        Geometry geometry = new Geometry(style.outfit(), style.helmet());
        AvatarPose avatar = avatars.computeIfAbsent(geometry, picked ->
                new AvatarPose(new ModelInstance(StageModels.createPlayer(picked.outfit(), picked.helmet()))));
        avatar.tint(style);
        return avatar;
    }

    private void render(AvatarPose avatar, int left, int bottom, int width, int height, boolean showPodium) {
        if (width != previousWidth || height != previousHeight) {
            aim(width, height);
        }
        HdpiUtils.glViewport(left, bottom, width, height);
        Gdx.gl.glDepthMask(true);
        Gdx.gl.glClear(GL20.GL_DEPTH_BUFFER_BIT);
        batch.begin(camera);
        if (showPodium) {
            batch.render(platform, lights);
        }
        batch.render(avatar.instance, lights);
        batch.end();
        HdpiUtils.glViewport(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    private void aim(int width, int height) {
        previousWidth = width;
        previousHeight = height;
        camera.viewportWidth = width;
        camera.viewportHeight = height;
        float aspect = (float) width / height;
        float verticalHalfFrame = Math.max(.94f, .74f / aspect);
        float distance = verticalHalfFrame / MathUtils.tanDeg(camera.fieldOfView * .5f) + .33f;
        float focusHeight = .36f;
        camera.position.set(0, focusHeight + .22f * distance, distance);
        camera.up.set(Vector3.Y);
        camera.lookAt(0, focusHeight, 0);
        camera.normalizeUp();
        camera.update();
    }

    private static Model podiumModel() {
        ModelBuilder builder = new ModelBuilder();
        builder.begin();
        var plinth = StageModels.part(builder, "plinth", 0x2B204A);
        roundWall(plinth, -.440f, .506f, -.406f, .572f);
        roundWall(plinth, -.406f, .572f, -.366f, .572f);
        var plinthBevel = StageModels.part(builder, "plinth-bevel", 0x785BA2);
        roundWall(plinthBevel, -.366f, .572f, -.330f, .493f);
        roundWall(plinth, -.330f, .493f, -.320f, .451f);

        roundWall(StageModels.part(builder, "pedestal-body", 0x534082), -.320f, .451f, -.154f, .411f);
        roundWall(plinthBevel, -.154f, .411f, -.122f, .503f);
        var deckEdge = StageModels.part(builder, "deck-edge", 0x49366F);
        roundWall(deckEdge, -.122f, .503f, -.091f, .559f);
        roundWall(deckEdge, -.091f, .559f, -.069f, .559f);
        roundWall(StageModels.part(builder, "deck-bevel", 0x9875C7), -.069f, .559f, -.037f, .526f);
        cylinder(StageModels.part(builder, "deck", 0x6650AA), -.024f, 1.052f, .027f);
        StageModels.torus(StageModels.glowingPart(builder, "podium-edge-light", 0x8DF5E4, .38f),
                -.004f, 0, .517f, .012f);
        return builder.end();
    }

    private static void roundWall(MeshPartBuilder part, float lowerY, float lowerRadius,
                                  float upperY, float upperRadius) {
        VertexInfo lower = new VertexInfo();
        VertexInfo upper = new VertexInfo();
        VertexInfo nextUpper = new VertexInfo();
        VertexInfo nextLower = new VertexInfo();
        Vector3 normal = new Vector3();
        float slope = (lowerRadius - upperRadius) / (upperY - lowerY);
        for (int side = 0; side < PODIUM_SIDES; side++) {
            float angle = side * 360f / PODIUM_SIDES;
            float nextAngle = (side + 1) * 360f / PODIUM_SIDES;
            float x = MathUtils.cosDeg(angle);
            float z = MathUtils.sinDeg(angle);
            normal.set(x, slope, z).nor();
            lower.setPos(x * lowerRadius, lowerY, z * lowerRadius).setNor(normal);
            upper.setPos(x * upperRadius, upperY, z * upperRadius).setNor(normal);
            x = MathUtils.cosDeg(nextAngle);
            z = MathUtils.sinDeg(nextAngle);
            normal.set(x, slope, z).nor();
            nextUpper.setPos(x * upperRadius, upperY, z * upperRadius).setNor(normal);
            nextLower.setPos(x * lowerRadius, lowerY, z * lowerRadius).setNor(normal);
            part.rect(lower, upper, nextUpper, nextLower);
        }
    }

    private static void cylinder(MeshPartBuilder part, float y, float diameter, float height) {
        part.setVertexTransform(new Matrix4().setToTranslation(0, y, 0));
        CylinderShapeBuilder.build(part, diameter, height, diameter, PODIUM_SIDES);
        part.setVertexTransform(null);
    }

    @Override
    public void dispose() {
        batch.dispose();
        for (AvatarPose avatar : avatars.values()) {
            avatar.instance.model.dispose();
        }
        podium.dispose();
    }

    private record Geometry(DeeperStyle.Outfit outfit, DeeperStyle.Helmet helmet) {
    }

    private static final class AvatarPose {
        private final ModelInstance instance;
        private final Node leftArm;
        private final Node rightArm;
        private final Node leftLeg;
        private final Node rightLeg;
        private DeeperStyle wornStyle;

        AvatarPose(ModelInstance instance) {
            this.instance = instance;
            leftArm = instance.getNode(StageModels.LEFT_ARM);
            rightArm = instance.getNode(StageModels.RIGHT_ARM);
            leftLeg = instance.getNode(StageModels.LEFT_LEG);
            rightLeg = instance.getNode(StageModels.RIGHT_LEG);
        }

        void tint(DeeperStyle style) {
            if (!style.equals(wornStyle)) {
                StageModels.tintPlayer(instance, style);
                wornStyle = style;
            }
        }

        void animate(float elapsed, boolean manualHeading, float heading) {
            float sway = MathUtils.sin(elapsed * 2);
            float bounce = .5f - .5f * MathUtils.cos(elapsed * 3.3f);
            float wave = (float) Math.pow(Math.max(0, MathUtils.sin(elapsed * .8f)), 5);
            float width = 1.018f - .03f * bounce;
            float yaw = manualHeading ? heading : -12 + 26 * MathUtils.sin(elapsed * .94f);
            float tilt = (manualHeading ? 2.5f : 5) * sway;
            instance.transform.setToTranslation(0, .016f + .068f * bounce, 0)
                    .rotate(Vector3.Y, yaw)
                    .rotate(Vector3.Z, tilt)
                    .scale(width, .98f + .058f * bounce, width);
            leftArm.rotation.setEulerAngles(0, -12 * sway, -15);
            rightArm.rotation.setEulerAngles(0, 12 * sway, 15 + wave * (99 + 14 * MathUtils.sin(elapsed * 16)));
            leftLeg.rotation.setFromAxis(Vector3.X, 5 * sway);
            rightLeg.rotation.setFromAxis(Vector3.X, -5 * sway);
            instance.calculateTransforms();
        }

        void animateLoading(float elapsed) {
            float hops = elapsed / 1.48f;
            int hop = (int) hops;
            float progress = hops - hop;
            float side = hop % 2 == 0 ? 1 : -1;
            float crouch = arch(progress / .16f);
            float air = arch((progress - .16f) / .39f);
            float landing = arch((progress - .55f) / .21f);
            float wave = arch((progress - .06f) / .79f);
            float sway = MathUtils.sin(elapsed * 3.2f);
            float height = 1 - .13f * crouch + .08f * air - .12f * landing;
            float width = 1 / (float) Math.sqrt(height);

            instance.transform.setToTranslation(.08f * side * air, .017f + .18f * air, 0)
                    .rotate(Vector3.Y, -8 + 18 * sway + 14 * side * air)
                    .rotate(Vector3.Z, 5 * sway + 9 * side * air)
                    .scale(width, height, width);
            float raisedArm = wave * (97 + 16 * MathUtils.sin(elapsed * 19));
            float spread = 13 + 19 * air;
            leftArm.rotation.setEulerAngles(0, -17 * air, -(spread + (side < 0 ? raisedArm : 0)));
            rightArm.rotation.setEulerAngles(0, 17 * air, spread + (side > 0 ? raisedArm : 0));
            leftLeg.rotation.setFromAxis(Vector3.X, 25 * side * air);
            rightLeg.rotation.setFromAxis(Vector3.X, -25 * side * air);
            instance.calculateTransforms();
        }

        private static float arch(float progress) {
            return progress > 0 && progress < 1 ? MathUtils.sin(MathUtils.PI * progress) : 0;
        }
    }
}
