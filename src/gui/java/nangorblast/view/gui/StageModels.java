package nangorblast.view.gui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.DepthTestAttribute;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.graphics.g3d.model.NodePart;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder.VertexInfo;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.BoxShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.ConeShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.CylinderShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.SphereShapeBuilder;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import nangorblast.core.EntityKind;
import nangorblast.view.gui.DeeperStyle.Helmet;
import nangorblast.view.gui.DeeperStyle.Outfit;
import nangorblast.view.gui.DeeperStyle.Skin;
import nangorblast.view.WorldSnapshot.BossAttackType;
import nangorblast.view.WorldSnapshot.Sprite;

/** Low-poly Red Mountain geometry, shared by all instances in the scene. */
final class StageModels implements Disposable {

    static final String LEFT_ARM = "left-arm";
    static final String RIGHT_ARM = "right-arm";
    static final String LEFT_LEG = "left-leg";
    static final String RIGHT_LEG = "right-leg";
    static final String BOSS_LEFT_ARM = "hades-left-arm";
    static final String BOSS_RIGHT_ARM = "hades-right-arm";
    static final String BOSS_CORE = "hades-core";
    private static final long VERTICES = Usage.Position | Usage.Normal;
    private static final int ROCK_DARK = 0x292640;
    private static final int BASALT = 0x5D5477;
    private static final int LAVA_RIM = 0x642E48;
    private static final int IRON = 0x282323;
    private static final int AMBER = 0xFFD54F;
    private static final int SUIT_HARDWARE = 0x37314B;
    private static final int SILVER = 0xD3DBE8;
    private static final String SUIT_TINT = "deeper-suit-tint";
    private static final String STRIPE_TINT = "deeper-stripe-tint";
    private static final String MOSAIC_TINT = "deeper-mosaic-tint";
    private static final float SUIT_WIDTH = .496f;
    private static final float SUIT_DEPTH = .40f;
    private static final int SUIT_SIDES = 48;
    private static final int CRATE = 0xD4843E;
    private static final int STEEL = 0x7C7F86;
    private static final float BLOCK_WIDTH = .91f;
    private static final float BLOCK_HEIGHT = .67f;
    private final ModelBuilder builder = new ModelBuilder();
    private final Array<Model> owned = new Array<>();
    private final EnumMap<EntityKind, Model> sprites = new EnumMap<>(EntityKind.class);
    private final EnumMap<BossAttackType, Model> bossImpacts = new EnumMap<>(BossAttackType.class);
    private final Map<PlayerGeometry, Model> players = new HashMap<>();

    final Model base = cube(ROCK_DARK);
    final Model stratum = cube(0x764D8B);
    final Model deck = cube(0x485D8C);
    final Model rim = trim();
    final Model contactShadow = contactShadow();
    final Model respawnLight = groundDisk("respawn-light", 0xC5FFF4, new float[] {.23f, .37f, .51f},
            new float[] {.88f, .43f, 0}, GL20.GL_ONE);
    final Model crystals = crystals();
    final Model crystalGlint = crystalGlint();
    final Model lavaBubble = lavaBubble();
    private final Model[] floorTiles = {floorTile(0x4C6898), floorTile(0x5270A0), floorTile(0x5677A9)};
    private final Model[] rocks = {rock(0x9386B9, 0xD7B6ED, -26), rock(0x9B8CC1, 0xC0ADDF, 36),
            rock(0x897CAF, 0xE1B7DE, 67)};
    private final Model crateFragments = fragments(CRATE, AMBER);
    private final Model steelFragments = fragments(STEEL, 0xC1A6E5);
    final Model warning = warning();
    final Model warningMarker = signal(0xFFEB3B, "boss-signal");
    private final Model embers = embers();
    private final Model lavaSplash = lavaSplash();
    private final Model lavaSignal = signal(0xFFD078, "lava-signal");
    private final Model lavaPlume = lavaPlume();

    StageModels() {
        for (EntityKind kind : EntityKind.values()) {
            sprites.put(kind, sprite(kind));
        }
        for (BossAttackType attack : BossAttackType.values()) {
            if (attack != BossAttackType.NONE) {
                bossImpacts.put(attack, buildBossImpact(attack));
            }
        }
    }

    Model model(Sprite sprite, DeeperStyle style) {
        EntityKind kind = sprite.kind();
        if (kind == EntityKind.INDESTRUCTIBLE_BLOCK) {
            int pattern = (sprite.position().col() * 7) ^ (sprite.position().row() * 11);
            return rocks[Math.floorMod(pattern, rocks.length)];
        }
        if (kind == EntityKind.PLAYER || kind == EntityKind.PLAYER_TWO) {
            return players.computeIfAbsent(new PlayerGeometry(style.outfit(), style.helmet()), geometry -> {
                Model model = createPlayer(geometry.outfit(), geometry.helmet());
                owned.add(model);
                return model;
            });
        }
        return sprites.get(kind);
    }

    static void tintPlayer(ModelInstance instance, DeeperStyle style) {
        int rgba = (style.rgb() << 8) | 0xFF;
        for (Material material : instance.materials) {
            if (SUIT_TINT.equals(material.id)) {
                ColorAttribute diffuse = (ColorAttribute) material.get(ColorAttribute.Diffuse);
                Color.rgba8888ToColor(diffuse.color, rgba);
            } else if (STRIPE_TINT.equals(material.id) || MOSAIC_TINT.equals(material.id)) {
                ColorAttribute diffuse = (ColorAttribute) material.get(ColorAttribute.Diffuse);
                Color.rgba8888ToColor(diffuse.color, rgba);
                Color base = diffuse.color;
                float lightness = .24f * base.r + .67f * base.g + .09f * base.b;
                base.lerp(lightness > .57f ? Color.BLACK : Color.WHITE, .53f);
            }
        }
        for (Node node : instance.nodes) {
            for (NodePart part : node.parts) {
                if (STRIPE_TINT.equals(part.material.id)) {
                    part.enabled = style.skin() == Skin.STRIPED;
                } else if (MOSAIC_TINT.equals(part.material.id)) {
                    part.enabled = style.skin() == Skin.MOSAIC;
                }
            }
        }
    }

    Model fragments(EntityKind kind) {
        return kind == EntityKind.REINFORCED_BLOCK ? steelFragments : crateFragments;
    }

    Model floor(int column, int row) {
        return floorTiles[(column * 2 + row) % floorTiles.length];
    }

    Model accent(EntityKind kind) {
        return switch (kind) {
            case EXPLOSION -> embers;
            case LAVA_DORMANT -> lavaSplash;
            case LAVA_WARNING -> lavaSignal;
            case LAVA_ERUPTING -> lavaPlume;
            default -> null;
        };
    }

    Model bossImpact(BossAttackType attack) {
        return bossImpacts.get(attack);
    }

    private Model sprite(EntityKind kind) {
        return switch (kind) {
            case DESTRUCTIBLE_BLOCK -> crate(CRATE);
            case REINFORCED_BLOCK -> crate(STEEL);
            case NORMAL_ENEMY -> enemy();
            case BOSS -> boss();
            case EXIT_LOCKED -> exit(0xC1A6E5);
            case EXIT_OPEN -> exit(0x76E0A0);
            case LAVA_DORMANT -> lava(0xC74A48, 0xFF9950);
            case LAVA_WARNING -> lava(0xF28A35, 0xFFD85B);
            case LAVA_ERUPTING -> lava(0xFF5632, 0xFFE080);
            case EXPLOSION -> explosion();
            case BOMB_NORMAL -> bomb(0.30f, AMBER);
            case BOMB_PUMPED -> bomb(0.46f, 0xF18441);
            case BOMB_REMOTE -> bomb(0.36f, 0x26C6DA);
            case POWER_UP_BOMB_UP, POWER_UP_FIRE_UP, POWER_UP_SPEED_UP,
                    POWER_UP_REMOTE_DETONATOR, POWER_UP_HEART -> pickup();
            default -> null;
        };
    }

    private Model floorTile(int color) {
        builder.begin();
        beveledSquare(part("slate", color), .970f, -.144f, .144f, .023f);
        return finish();
    }

    private Model rock(int color, int chipColor, float angle) {
        builder.begin();
        beveledSquare(part("basalt", color), BLOCK_WIDTH, 0, BLOCK_HEIGHT, .103f);
        MeshPartBuilder minerals = part("mineral-chips", chipColor);
        rotatedBox(minerals, -.14f, BLOCK_HEIGHT, -.08f, .145f, .032f, .069f, angle);
        rotatedBox(minerals, .135f, BLOCK_HEIGHT, .14f, .087f, .027f, .047f, angle + 32);
        return finish();
    }

    private Model crate(int color) {
        builder.begin();
        beveledSquare(part("crate", color), BLOCK_WIDTH, 0, BLOCK_HEIGHT, .091f);
        MeshPartBuilder braces = part("braces", IRON);
        box(braces, -.258f, BLOCK_HEIGHT * .5f, 0, .097f, BLOCK_HEIGHT + .013f, BLOCK_WIDTH + .018f);
        box(braces, .258f, BLOCK_HEIGHT * .5f, 0, .097f, BLOCK_HEIGHT + .013f, BLOCK_WIDTH + .018f);
        rotatedBox(braces, 0, BLOCK_HEIGHT + .009f, 0, .163f, .031f, .163f, 45);
        MeshPartBuilder studs = part("studs", AMBER);
        rotatedBox(studs, 0, BLOCK_HEIGHT + .032f, 0, .074f, .020f, .074f, 45);
        for (float x : new float[] {-.258f, .258f}) {
            for (float z : new float[] {-.238f, .238f}) {
                box(studs, x, BLOCK_HEIGHT + .029f, z, .060f, .020f, .058f);
            }
        }
        return finish();
    }

    private Model trim() {
        builder.begin();
        box(glowingPart("perimeter", 0x83BCD8, .12f), 0, 0, 0, 1, 1, 1);
        return finish();
    }

    private Model contactShadow() {
        return groundDisk("soft-contact-shadow", 0x151832, new float[] {.28f, .46f, .62f},
                new float[] {.40f, .28f, 0}, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    private Model groundDisk(String name, int rgb, float[] radii, float[] opacity, int destinationBlend) {
        builder.begin();
        Material material = new Material(new BlendingAttribute(GL20.GL_SRC_ALPHA, destinationBlend),
                new DepthTestAttribute(GL20.GL_LEQUAL, false));
        MeshPartBuilder part = builder.part(name, GL20.GL_TRIANGLES,
                Usage.Position | Usage.ColorUnpacked, material);
        Color color = new Color((rgb << 8) | 0xFF);
        color.a = opacity[0];
        VertexInfo vertex = new VertexInfo();
        short center = part.vertex(vertex.setPos(0, 0, 0).setCol(color));
        int sides = 24;
        short[][] rings = new short[radii.length][sides];
        for (int ring = 0; ring < rings.length; ring++) {
            color.a = opacity[ring];
            for (int side = 0; side < sides; side++) {
                float angle = side * MathUtils.PI2 / sides;
                rings[ring][side] = part.vertex(vertex.setPos(radii[ring] * MathUtils.cos(angle),
                        0, radii[ring] * MathUtils.sin(angle)).setCol(color));
            }
        }
        for (int side = 0; side < sides; side++) {
            int next = (side + 1) % sides;
            part.triangle(center, rings[0][next], rings[0][side]);
            for (int ring = 0; ring < rings.length - 1; ring++) {
                part.rect(rings[ring][side], rings[ring][next], rings[ring + 1][next], rings[ring + 1][side]);
            }
        }
        return finish();
    }

    private Model fragments(int color, int chipColor) {
        builder.begin();
        MeshPartBuilder chunks = part("fragments", color);
        rotatedBox(chunks, -.25f, .045f, -.17f, .174f, .11f, .083f, -22);
        rotatedBox(chunks, .24f, .16f, -.12f, .143f, .104f, .105f, 33);
        rotatedBox(chunks, -.18f, .21f, .19f, .121f, .091f, .105f, 68);
        rotatedBox(chunks, .16f, .024f, .24f, .179f, .073f, .096f, -37);
        MeshPartBuilder chips = part("chips", chipColor);
        rotatedBox(chips, .025f, .27f, .04f, .115f, .085f, .07f, 55);
        rotatedBox(chips, .055f, .035f, -.255f, .089f, .070f, .063f, 15);
        return finish();
    }

    private Model crystals() {
        builder.begin();
        beveledSquare(part("stone", BASALT), .48f, 0, .09f, .035f);
        crystal(glowingPart("main-crystal", 0xB85BB4, .18f), -.025f, -.016f, .20f, .63f);
        MeshPartBuilder crystals = glowingPart("side-crystals", 0xF987BD, .14f);
        crystal(crystals, .12f, .09f, .14f, .39f);
        crystal(crystals, -.12f, .105f, .12f, .32f);
        return finish();
    }

    private static void crystal(MeshPartBuilder part, float x, float z, float width, float height) {
        crystal(part, x, 0, z, width, height);
    }

    private static void crystal(MeshPartBuilder part, float x, float y, float z, float width, float height) {
        float shaft = height * .64f;
        float tip = height - shaft;
        part.setVertexTransform(new Matrix4().setToTranslation(x, y + shaft / 2, z));
        CylinderShapeBuilder.build(part, width, shaft, width, 5);
        part.setVertexTransform(new Matrix4().setToTranslation(x, y + shaft + tip / 2, z));
        ConeShapeBuilder.build(part, width, tip, width, 5);
        part.setVertexTransform(null);
    }

    private Model crystalGlint() {
        builder.begin();
        var glint = glowingPart("glint", 0xF8BAE8, .30f);
        VertexInfo center = new VertexInfo().setPos(0, 0, 0).setNor(Vector3.Y);
        float tip = .147f;
        float notch = .027f;
        Vector3[] edge = {
            new Vector3(0, 0, -tip), new Vector3(-notch, 0, -notch),
            new Vector3(-tip, 0, 0), new Vector3(-notch, 0, notch),
            new Vector3(0, 0, tip), new Vector3(notch, 0, notch),
            new Vector3(tip, 0, 0), new Vector3(notch, 0, -notch)
        };
        for (int point = 0; point < edge.length; point++) {
            glint.triangle(center, new VertexInfo().setPos(edge[point]).setNor(Vector3.Y),
                    new VertexInfo().setPos(edge[(point + 1) % edge.length]).setNor(Vector3.Y));
        }
        return finish();
    }

    static Model createPlayer(Outfit outfit, Helmet helmet) {
        ModelBuilder builder = new ModelBuilder();
        builder.begin();
        capsuleSuit(suitPart(builder, "coveralls"));
        var shell = part(builder, "visor-pack", SUIT_HARDWARE);
        softShell(shell, 0, .425f, -.179f, .25f, .239f, .12f, .05f);
        recessedFace(builder);
        var fasteners = part(builder, "helmet-fasteners", SILVER);
        softShell(fasteners, -.223f, .751f, .091f, .065f, .105f, .115f, .027f);
        softShell(fasteners, .223f, .751f, .091f, .065f, .105f, .115f, .027f);
        suitPattern(builder);
        helmetTrim(builder, helmet);
        chestKit(builder, outfit);
        arm(builder, LEFT_ARM, -1);
        arm(builder, RIGHT_ARM, 1);
        leg(builder, LEFT_LEG, -.095f);
        leg(builder, RIGHT_LEG, .095f);
        return builder.end();
    }

    private static void recessedFace(ModelBuilder builder) {
        Vector3[] back = faceRing(.196f, .154f, .107f);
        Vector3[] bevel = faceRing(.198f, .154f, .227f);
        Vector3[] lip = faceRing(.174f, .135f, .257f);
        Vector3[] inset = faceRing(.160f, .123f, .229f);
        Vector3[] middle = faceRing(.104f, .080f, .219f);
        var gasket = part(builder, "face-gasket", 0x302849);
        var frame = part(builder, "face-bevel", 0x635699);
        var screen = part(builder, "ceramic-face", 0x101522);
        var center = new VertexInfo().setPos(0, .749f, .216f).setNor(Vector3.Z);
        for (int index = 0; index < back.length; index++) {
            int next = (index + 1) % back.length;
            quad(gasket, back[index], back[next], bevel[next], bevel[index]);
            quad(frame, bevel[index], bevel[next], lip[next], lip[index]);
            quad(gasket, lip[index], lip[next], inset[next], inset[index]);
            quad(screen, inset[index], inset[next], middle[next], middle[index]);
            screen.triangle(center, new VertexInfo().setPos(middle[index]).setNor(Vector3.Z),
                    new VertexInfo().setPos(middle[next]).setNor(Vector3.Z));
        }
        var eyes = glowingPart(builder, "visor-eyes", 0x81E8DE, .25f);
        var glint = glowingPart(builder, "visor-eye-glints", 0xD1FFF7, .17f);
        for (float x : new float[] {-.062f, .062f}) {
            ellipsoid(eyes, x, .756f, .227f, .045f, .064f, .018f);
            ellipsoid(glint, x - .005f, .766f, .237f, .014f, .015f, .006f);
        }
        ellipsoid(eyes, 0, .697f, .222f, .031f, .012f, .009f);
    }

    private static Vector3[] faceRing(float width, float height, float depth) {
        Vector3[] ring = new Vector3[40];
        for (int index = 0; index < ring.length; index++) {
            float angle = MathUtils.PI2 * index / ring.length;
            ring[index] = new Vector3(width * MathUtils.cos(angle), .749f + height * MathUtils.sin(angle), depth);
        }
        return ring;
    }

    private static void capsuleSuit(MeshPartBuilder suit) {
        suit.setVertexTransform(new Matrix4().setToTranslation(0, .526f, 0));
        CylinderShapeBuilder.build(suit, SUIT_WIDTH, .428f, SUIT_DEPTH, SUIT_SIDES, 0, 360, false);
        suit.setVertexTransform(new Matrix4().setToTranslation(0, .740f, 0));
        SphereShapeBuilder.build(suit, SUIT_WIDTH, .432f, SUIT_DEPTH, SUIT_SIDES, 12, 0, 360, 0, 90);
        suit.setVertexTransform(new Matrix4().setToTranslation(0, .312f, 0));
        SphereShapeBuilder.build(suit, SUIT_WIDTH, .366f, SUIT_DEPTH, SUIT_SIDES, 12, 0, 360, 90, 180);
        suit.setVertexTransform(null);
    }

    private static void suitPattern(ModelBuilder builder) {
        var stripes = tintedPart(builder, "suit-stripes", STRIPE_TINT);
        suitBand(stripes, .611f, .660f, 0, 360);
        suitBand(stripes, .563f, .588f, 0, 360);
        var mosaic = tintedPart(builder, "suit-mosaic", MOSAIC_TINT);
        for (int segment = 0; segment < 8; segment++) {
            float start = 10 + segment * 45;
            float y = .422f + (segment % 3) * .073f;
            suitBand(mosaic, y, y + .056f, start, start + 21);
            suitBand(mosaic, y + .095f, y + .133f, start + 24, start + 40);
        }
    }

    private static void suitBand(MeshPartBuilder part, float bottom, float top, float start, float end) {
        int segments = Math.round((end - start) / 7.5f);
        VertexInfo[] corners = {new VertexInfo(), new VertexInfo(), new VertexInfo(), new VertexInfo()};
        for (int index = 0; index < segments; index++) {
            float first = MathUtils.lerp(start, end, index / (float) segments);
            float next = MathUtils.lerp(start, end, (index + 1f) / segments);
            suitBandVertex(corners[0], first, bottom);
            suitBandVertex(corners[1], first, top);
            suitBandVertex(corners[2], next, top);
            suitBandVertex(corners[3], next, bottom);
            part.rect(corners[0], corners[1], corners[2], corners[3]);
        }
    }

    private static void suitBandVertex(VertexInfo vertex, float angle, float height) {
        float x = MathUtils.cosDeg(angle);
        float z = MathUtils.sinDeg(angle);
        vertex.setPos(x * (SUIT_WIDTH * .5f + .002f), height, z * (SUIT_DEPTH * .5f + .002f))
                .setNor(x, 0, z);
    }

    private static void helmetTrim(ModelBuilder builder, Helmet helmet) {
        switch (helmet) {
            case HEADLAMP -> {
                armor(part(builder, "headlamp-mount", SUIT_HARDWARE), 0, .928f, .145f,
                        .16f, .069f, .102f, .014f);
                armor(glowingPart(builder, "lamp", 0xFFF1BB, .24f), 0, .929f, .196f,
                        .12f, .047f, .021f, .008f);
            }
            case CRYSTAL -> {
                armor(part(builder, "crystal-socket", 0x564172), 0, .93f, .024f,
                        .306f, .067f, .188f, .021f);
                crystal(glowingPart(builder, "main-crystal", 0xC774FD, .17f),
                        -.018f, .948f, .019f, .145f, .208f);
                var shards = glowingPart(builder, "side-crystals", 0xF994CB, .12f);
                crystal(shards, -.112f, .949f, -.01f, .086f, .118f);
                crystal(shards, .092f, .95f, .063f, .099f, .152f);
            }
            case HALO -> {
                var mounts = part(builder, "ring-mounts", SUIT_HARDWARE);
                armor(mounts, -.169f, .945f, .031f, .06f, .136f, .071f, .009f);
                armor(mounts, .169f, .945f, .031f, .06f, .136f, .071f, .009f);
                torus(glowingPart(builder, "glow-ring", 0xFFD890, .32f), 1.01f, .024f, .221f, .021f);
            }
        }
    }

    private static void chestKit(ModelBuilder builder, Outfit outfit) {
        switch (outfit) {
            case MINER -> {
                var harness = part(builder, "utility-harness", SUIT_HARDWARE);
                softShell(harness, -.101f, .463f, .181f, .044f, .237f, .061f, .018f);
                softShell(harness, .101f, .463f, .181f, .044f, .237f, .061f, .018f);
                softShell(harness, 0, .371f, .185f, .222f, .05f, .051f, .020f);
                armor(part(builder, "brass-buckle", AMBER), 0, .369f, .217f, .069f, .043f, .024f, .006f);
            }
            case SURVEYOR -> {
                softShell(part(builder, "survey-panel", SILVER), 0, .478f, .183f,
                        .278f, .166f, .081f, .034f);
                armor(part(builder, "scanner", SUIT_HARDWARE), 0, .479f, .223f,
                        .167f, .084f, .043f, .010f);
                var bars = glowingPart(builder, "scanner-display", 0x71F2E4, .24f);
                box(bars, -.035f, .492f, .246f, .048f, .012f, .006f);
                box(bars, .028f, .48f, .246f, .042f, .012f, .006f);
                armor(part(builder, "survey-pack", SILVER), 0, .494f, -.245f,
                        .23f, .165f, .076f, .018f);
            }
            case GUARD -> {
                var plating = part(builder, "guard-plating", 0x4E435D);
                softShell(plating, 0, .462f, .174f, .312f, .212f, .124f, .041f);
                var markings = part(builder, "guard-markings", AMBER);
                box(markings, 0, .48f, .238f, .178f, .028f, .009f);
                box(markings, 0, .426f, .238f, .132f, .022f, .009f);
            }
        }
    }

    private static void arm(ModelBuilder builder, String name, int side) {
        Node shoulder = builder.node();
        shoulder.id = name;
        shoulder.translation.set(side * .208f, .581f, -.005f);
        var limb = suitPart(builder, name + "-suit");
        ellipsoid(limb, 0, -.016f, 0, .138f, .143f, .13f);
        curvedSleeve(limb, side);
        ellipsoid(limb, side * .082f, -.266f, .045f, .126f, .125f, .105f);
        ellipsoid(limb, side * .034f, -.268f, .073f, .051f, .072f, .060f);
        for (int finger = -1; finger <= 1; finger++) {
            float x = side * .082f + finger * .032f;
            float y = -.315f + .009f * Math.abs(finger);
            ellipsoid(limb, x, y, .051f, .046f, .056f, .065f);
        }
    }

    private static void curvedSleeve(MeshPartBuilder part, int side) {
        int rings = 11;
        int around = 18;
        short[][] vertices = new short[rings][around];
        VertexInfo vertex = new VertexInfo();
        Vector3 tangent = new Vector3();
        Vector3 across = new Vector3();
        Vector3 forward = new Vector3();
        Vector3 normal = new Vector3();
        for (int ring = 0; ring < rings; ring++) {
            float t = ring / (float) (rings - 1);
            float centerX = side * (.174f * t - .095f * t * t);
            float centerY = -.252f * t;
            float centerZ = .044f * t * t;
            float slope = side * (.174f - .190f * t);
            tangent.set(slope, -.252f, .088f * t).nor();
            across.set(.252f, slope, 0).nor();
            forward.set(tangent).crs(across).nor();
            float radius = .070f + .009f * MathUtils.sin(MathUtils.PI * t) - .024f * t;
            for (int point = 0; point < around; point++) {
                float angle = MathUtils.PI2 * point / around;
                normal.set(across).scl(MathUtils.cos(angle)).mulAdd(forward, MathUtils.sin(angle));
                vertices[ring][point] = part.vertex(vertex
                        .setPos(centerX + radius * normal.x, centerY + radius * normal.y,
                                centerZ + radius * normal.z)
                        .setNor(normal));
            }
        }
        for (int ring = 0; ring < rings - 1; ring++) {
            for (int point = 0; point < around; point++) {
                int next = (point + 1) % around;
                part.rect(vertices[ring][point], vertices[ring][next], vertices[ring + 1][next],
                        vertices[ring + 1][point]);
            }
        }
    }

    private static void leg(ModelBuilder builder, String name, float x) {
        Node hip = builder.node();
        hip.id = name;
        hip.translation.set(x, .286f, 0);
        softShell(suitPart(builder, name + "-trouser"), 0, -.078f, -.006f, .157f, .185f, .170f, .043f);
        softShell(part(builder, name + "-boot", SUIT_HARDWARE), 0, -.198f, .037f,
                .175f, .129f, .263f, .054f);
        softShell(part(builder, name + "-sole", 0x242138), 0, -.267f, .043f,
                .181f, .036f, .275f, .015f);
    }

    private Model enemy() {
        builder.begin();
        MeshPartBuilder shell = part("shell", 0xB565D8);
        box(shell, 0, .26f, 0, .54f, .40f, .48f);
        box(shell, 0, .47f, 0, .40f, .14f, .36f);
        MeshPartBuilder legs = part("legs", 0x573754);
        box(legs, -.29f, .12f, 0, .13f, .18f, .38f);
        box(legs, .29f, .12f, 0, .13f, .18f, .38f);
        MeshPartBuilder eyes = part("eyes", 0xF8E4FA);
        box(eyes, -.12f, .34f, .243f, .095f, .075f, .035f);
        box(eyes, .12f, .34f, .243f, .095f, .075f, .035f);
        return finish();
    }

    private Model boss() {
        builder.begin();
        builder.node().id = "hades-body";
        MeshPartBuilder obsidian = part("obsidian", IRON);
        box(obsidian, 0, .10f, 0, .78f, .20f, .74f);
        box(obsidian, -.28f, 1.15f, .04f, .16f, .38f, .23f);
        box(obsidian, .28f, 1.15f, .04f, .16f, .38f, .23f);
        MeshPartBuilder armor = part("armor", 0xE53935);
        box(armor, 0, .46f, 0, .72f, .58f, .65f);
        box(armor, 0, .86f, 0, .60f, .32f, .58f);
        Material core = new Material(BOSS_CORE, ColorAttribute.createDiffuse(new Color(0xFFD54FFF)),
                ColorAttribute.createEmissive(.14f, .07f, .02f, 1));
        var heat = builder.part("heat", GL20.GL_TRIANGLES, VERTICES, core);
        box(heat, 0, .88f, .30f, .35f, .07f, .05f);
        box(heat, 0, .47f, .34f, .19f, .20f, .03f);
        box(heat, 0, 1.038f, .115f, .24f, .045f, .10f);
        bossArm(BOSS_LEFT_ARM, -.40f);
        bossArm(BOSS_RIGHT_ARM, .40f);
        return finish();
    }

    private void bossArm(String name, float x) {
        Node shoulder = builder.node();
        shoulder.id = name;
        shoulder.translation.set(x, .69f, 0);
        box(part(name + "-armor", 0xE53935), 0, -.13f, 0, .17f, .38f, .53f);
        box(part(name + "-gauntlet", 0x823138), 0, -.26f, .031f, .195f, .14f, .44f);
    }

    private Model buildBossImpact(BossAttackType attack) {
        builder.begin();
        switch (attack) {
            case HEAVY_PUNCH -> {
                var wave = glowingPart("punch-wave", 0xFF682E, .37f);
                box(wave, 0, .044f, -.03f, .69f, .074f, .88f);
                var spark = glowingPart("punch-core", 0xFFE09A, .44f);
                rotatedBox(spark, -.162f, .113f, .10f, .085f, .115f, .42f, 48);
                rotatedBox(spark, .162f, .113f, .10f, .085f, .115f, .42f, -48);
            }
            case SPIN -> {
                var sweep = glowingPart("spin-sweep", 0xDE85FF, .48f);
                torus(sweep, .117f, 0, .35f, .035f);
                var spark = glowingPart("spin-sparks", 0xFFE0FC, .48f);
                rotatedBox(spark, -.29f, .19f, .19f, .068f, .144f, .22f, 41);
                rotatedBox(spark, .29f, .22f, -.19f, .068f, .125f, .22f, 41);
            }
            case BEAM -> {
                box(glowingPart("beam-sheath", 0x4CC9F7, .56f),
                        0, .24f, 0, .51f, .21f, .997f);
                box(glowingPart("beam-core", 0xCCFFF9, .52f),
                        0, .286f, 0, .192f, .076f, .997f);
            }
            case GROUND_SLAM -> {
                beveledSquare(glowingPart("slam-floor", 0xFF6249, .31f), .87f, .008f, .043f, .018f);
                var sparks = glowingPart("slam-fragments", 0xFFBA59, .38f);
                crystal(sparks, -.25f, .048f, -.14f, .12f, .42f);
                crystal(sparks, .22f, .031f, .19f, .14f, .56f);
                crystal(sparks, -.093f, .045f, .27f, .09f, .32f);
            }
            case NONE, OTHER -> beveledSquare(glowingPart("attack-impact", 0xFF864D, .32f),
                    .83f, .007f, .063f, .018f);
        }
        Model model = finish();
        for (Material material : model.materials) {
            material.set(new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA),
                    new DepthTestAttribute(GL20.GL_LEQUAL, false));
        }
        return model;
    }

    private Model exit(int lamp) {
        builder.begin();
        beveledSquare(part("threshold", ROCK_DARK), .90f, 0, .12f, .05f);
        var frame = part("frame", BASALT);
        box(frame, -.31f, .36f, -.19f, .16f, .72f, .21f);
        box(frame, .31f, .36f, -.19f, .16f, .72f, .21f);
        box(frame, 0, .74f, -.19f, .78f, .17f, .22f);
        var light = glowingPart("access", lamp, .25f);
        box(light, -.23f, .128f, .075f, .065f, .023f, .42f);
        box(light, .23f, .128f, .075f, .065f, .023f, .42f);
        ellipsoid(light, 0, .826f, -.19f, .25f, .115f, .17f);
        return finish();
    }

    private Model lava(int molten, int heat) {
        builder.begin();
        beveledSquare(part("crust", LAVA_RIM), .961f, 0, .067f, .024f);
        beveledSquare(glowingPart("magma", molten, .17f), .83f, .052f, .036f, .012f);
        MeshPartBuilder seams = glowingPart("seams", heat, .25f);
        vein(seams, -.30f, -.18f, -.10f, -.06f);
        vein(seams, -.10f, -.06f, -.19f, .15f);
        vein(seams, -.19f, .15f, .04f, .30f);
        vein(seams, -.10f, -.06f, .10f, .036f);
        vein(seams, .10f, .036f, .28f, -.22f);
        vein(seams, .10f, .036f, .26f, .22f);
        return finish();
    }

    private static void vein(MeshPartBuilder part, float fromX, float fromZ, float toX, float toZ) {
        float dx = toX - fromX;
        float dz = toZ - fromZ;
        float angle = (float) Math.toDegrees(Math.atan2(dx, dz));
        rotatedBox(part, (fromX + toX) * .5f, .093f, (fromZ + toZ) * .5f,
                .032f, .012f, (float) Math.hypot(dx, dz) + .013f, angle);
    }

    private Model lavaBubble() {
        builder.begin();
        ellipsoid(glowingPart("bubble", 0xFFB65E, .32f), 0, 0, 0, .19f, .147f, .19f);
        return finish();
    }

    private Model lavaSplash() {
        builder.begin();
        var droplets = glowingPart("splash", AMBER, .39f);
        ellipsoid(droplets, .135f, .016f, -.04f, .073f, .108f, .079f);
        ellipsoid(droplets, -.067f, .095f, -.10f, .062f, .083f, .066f);
        ellipsoid(droplets, -.09f, 0, .116f, .083f, .075f, .078f);
        return finish();
    }

    private Model warning() {
        builder.begin();
        border(part("warning", 0xFFEB3B), .079f);
        return finish();
    }

    private Model signal(int color, String name) {
        builder.begin();
        var signal = part(name, color);
        box(signal, 0, .22f, 0, .10f, .25f, .10f);
        box(signal, 0, .033f, 0, .12f, .066f, .12f);
        return finish();
    }

    private Model embers() {
        builder.begin();
        var sparks = part("embers", 0xFFAF4E);
        box(sparks, -.28f, .32f, .24f, .08f, .12f, .08f);
        box(sparks, .31f, .49f, .19f, .09f, .15f, .09f);
        box(sparks, .22f, .39f, -.27f, .08f, .10f, .08f);
        box(sparks, -.16f, .51f, -.26f, .06f, .11f, .06f);
        return finish();
    }

    private Model lavaPlume() {
        builder.begin();
        var rim = glowingPart("plume-rim", 0xFF5632, .24f);
        ellipsoid(rim, -.23f, .25f, .15f, .24f, .52f, .26f);
        ellipsoid(rim, .22f, .34f, -.10f, .24f, .69f, .23f);
        var core = glowingPart("plume-core", 0xFFE080, .27f);
        ellipsoid(core, 0, .43f, 0, .28f, .88f, .28f);
        ellipsoid(core, .28f, .22f, .26f, .13f, .22f, .13f);
        return finish();
    }

    private Model explosion() {
        builder.begin();
        MeshPartBuilder fire = part("fire", AMBER);
        box(fire, 0, .17f, 0, .84f, .26f, .35f);
        box(fire, 0, .17f, 0, .35f, .26f, .84f);
        box(part("core", 0xFFF1BA), 0, .35f, 0, .25f, .55f, .25f);
        return finish();
    }

    private Model bomb(float size, int fuse) {
        builder.begin();
        box(part("body", 0xECEFF1), 0, size / 2, 0, size, size, size);
        box(part("fuse", fuse), 0, size + .04f, 0, .085f, .08f, .085f);
        return finish();
    }

    private Model pickup() {
        builder.begin();
        box(part("pickup", 0x26C6DA), 0, .18f, 0, .24f, .24f, .24f);
        return finish();
    }

    private Model cube(int color) {
        builder.begin();
        box(part("cube", color), 0, 0, 0, 1, 1, 1);
        return finish();
    }

    private MeshPartBuilder part(String name, int rgb) {
        return part(builder, name, rgb);
    }

    static MeshPartBuilder part(ModelBuilder builder, String name, int rgb) {
        Material material = new Material(ColorAttribute.createDiffuse(new Color((rgb << 8) | 0xFF)));
        return builder.part(name, GL20.GL_TRIANGLES, VERTICES, material);
    }

    private static MeshPartBuilder suitPart(ModelBuilder builder, String name) {
        return tintedPart(builder, name, SUIT_TINT);
    }

    private static MeshPartBuilder tintedPart(ModelBuilder builder, String name, String id) {
        Material material = new Material(id, ColorAttribute.createDiffuse(Color.WHITE));
        return builder.part(name, GL20.GL_TRIANGLES, VERTICES, material);
    }

    private MeshPartBuilder glowingPart(String name, int rgb, float intensity) {
        return glowingPart(builder, name, rgb, intensity);
    }

    static MeshPartBuilder glowingPart(ModelBuilder builder, String name, int rgb, float intensity) {
        Color color = new Color((rgb << 8) | 0xFF);
        Material material = new Material(ColorAttribute.createDiffuse(color),
                ColorAttribute.createEmissive(color.r * intensity, color.g * intensity, color.b * intensity, 1));
        return builder.part(name, GL20.GL_TRIANGLES, VERTICES, material);
    }

    static void torus(MeshPartBuilder part, float y, float z, float radius, float tube) {
        int ringSides = 48;
        int tubeSides = 8;
        short[][] vertices = new short[ringSides][tubeSides];
        VertexInfo vertex = new VertexInfo();
        for (int ring = 0; ring < ringSides; ring++) {
            float angle = MathUtils.PI2 * ring / ringSides;
            float x = MathUtils.cos(angle);
            float depth = MathUtils.sin(angle);
            for (int side = 0; side < tubeSides; side++) {
                float curl = MathUtils.PI2 * side / tubeSides;
                float horizontal = MathUtils.cos(curl);
                float vertical = MathUtils.sin(curl);
                float distance = radius + tube * horizontal;
                vertices[ring][side] = part.vertex(vertex.setPos(distance * x, y + tube * vertical, z + distance * depth)
                        .setNor(horizontal * x, vertical, horizontal * depth));
            }
        }
        for (int ring = 0; ring < ringSides; ring++) {
            int nextRing = (ring + 1) % ringSides;
            for (int side = 0; side < tubeSides; side++) {
                int nextSide = (side + 1) % tubeSides;
                part.rect(vertices[ring][side], vertices[ring][nextSide], vertices[nextRing][nextSide],
                        vertices[nextRing][side]);
            }
        }
    }

    private static void beveledSquare(MeshPartBuilder part, float width, float y, float height, float bevel) {
        float radius = width * .5f;
        Vector3[] foot = clippedSquare(radius, bevel, y);
        Vector3[] shoulder = clippedSquare(radius, bevel, y + height - bevel);
        Vector3[] top = clippedSquare(radius - bevel, bevel * .6f, y + height);
        VertexInfo center = new VertexInfo().setPos(0, y + height, 0).setNor(Vector3.Y);
        for (int index = 0; index < top.length; index++) {
            int next = (index + 1) % top.length;
            quad(part, foot[index], foot[next], shoulder[next], shoulder[index]);
            quad(part, shoulder[index], shoulder[next], top[next], top[index]);
            part.triangle(center, new VertexInfo().setPos(top[index]).setNor(Vector3.Y),
                    new VertexInfo().setPos(top[next]).setNor(Vector3.Y));
        }
    }

    private static Vector3[] clippedSquare(float radius, float corner, float y) {
        return clippedRectangle(radius, radius, corner, y);
    }

    private static Vector3[] clippedRectangle(float halfWidth, float halfDepth, float corner, float y) {
        float edgeX = halfWidth - corner;
        float edgeZ = halfDepth - corner;
        return new Vector3[] {
            new Vector3(-halfWidth, y, -edgeZ), new Vector3(-halfWidth, y, edgeZ),
            new Vector3(-edgeX, y, halfDepth), new Vector3(edgeX, y, halfDepth),
            new Vector3(halfWidth, y, edgeZ), new Vector3(halfWidth, y, -edgeZ),
            new Vector3(edgeX, y, -halfDepth), new Vector3(-edgeX, y, -halfDepth)
        };
    }

    private static void armor(MeshPartBuilder part, float x, float y, float z,
                              float width, float height, float depth, float bevel) {
        bevel = Math.min(bevel, .29f * Math.min(width, Math.min(height, depth)));
        float halfWidth = width * .5f;
        float halfDepth = depth * .5f;
        float bottom = y - height * .5f;
        float top = y + height * .5f;
        float inset = bevel * .65f;
        part.setVertexTransform(new Matrix4().setToTranslation(x, 0, z));
        Vector3[] foot = clippedRectangle(halfWidth - inset, halfDepth - inset, inset, bottom);
        Vector3[] heel = clippedRectangle(halfWidth, halfDepth, bevel, bottom + inset);
        Vector3[] rim = clippedRectangle(halfWidth, halfDepth, bevel, top - bevel);
        Vector3[] crown = clippedRectangle(halfWidth - bevel, halfDepth - bevel, inset, top);
        VertexInfo above = new VertexInfo().setPos(0, top, 0).setNor(Vector3.Y);
        VertexInfo below = new VertexInfo().setPos(0, bottom, 0).setNor(0, -1, 0);
        for (int index = 0; index < crown.length; index++) {
            int next = (index + 1) % crown.length;
            quad(part, foot[index], foot[next], heel[next], heel[index]);
            quad(part, heel[index], heel[next], rim[next], rim[index]);
            quad(part, rim[index], rim[next], crown[next], crown[index]);
            part.triangle(above, new VertexInfo().setPos(crown[index]).setNor(Vector3.Y),
                    new VertexInfo().setPos(crown[next]).setNor(Vector3.Y));
            part.triangle(below, new VertexInfo().setPos(foot[next]).setNor(0, -1, 0),
                    new VertexInfo().setPos(foot[index]).setNor(0, -1, 0));
        }
        part.setVertexTransform(null);
    }

    /** Smooth curved edges with flat central faces for the coveralls, helmet, and visor. */
    private static void softShell(MeshPartBuilder part, float x, float y, float z,
                                  float width, float height, float depth, float radius) {
        float round = Math.min(radius, .47f * Math.min(width, Math.min(height, depth)));
        float coreX = width * .5f - round;
        float coreY = height * .5f - round;
        float coreZ = depth * .5f - round;
        int cornerSteps = 5;
        int shoulderSteps = 4;
        int perimeter = 4 * (cornerSteps + 1);
        short[][] ring = new short[2 * (shoulderSteps + 1)][perimeter];
        VertexInfo vertex = new VertexInfo();
        float quarter = MathUtils.PI * .5f;
        for (int row = 0; row < ring.length; row++) {
            boolean upper = row > shoulderSteps;
            float bend = upper ? quarter * (row - shoulderSteps - 1) / shoulderSteps
                    : quarter * (row - shoulderSteps) / shoulderSteps;
            float rise = MathUtils.sin(bend);
            float span = Math.max(0, MathUtils.cos(bend));
            float level = y + (upper ? coreY : -coreY) + round * rise;
            for (int corner = 0; corner < 4; corner++) {
                float centerX = x + (corner == 0 || corner == 3 ? coreX : -coreX);
                float centerZ = z + (corner < 2 ? coreZ : -coreZ);
                for (int step = 0; step <= cornerSteps; step++) {
                    float angle = quarter * (corner + step / (float) cornerSteps);
                    float normalX = span * MathUtils.cos(angle);
                    float normalZ = span * MathUtils.sin(angle);
                    ring[row][corner * (cornerSteps + 1) + step] = part.vertex(vertex
                            .setPos(centerX + round * normalX, level, centerZ + round * normalZ)
                            .setNor(normalX, rise, normalZ));
                }
            }
        }
        int last = ring.length - 1;
        short bottom = part.vertex(vertex.setPos(x, y - height * .5f, z).setNor(0, -1, 0));
        short top = part.vertex(vertex.setPos(x, y + height * .5f, z).setNor(Vector3.Y));
        for (int index = 0; index < perimeter; index++) {
            int next = (index + 1) % perimeter;
            for (int row = 0; row < last; row++) {
                part.rect(ring[row][index], ring[row + 1][index], ring[row + 1][next], ring[row][next]);
            }
            part.triangle(bottom, ring[0][index], ring[0][next]);
            part.triangle(top, ring[last][next], ring[last][index]);
        }
    }

    private static void quad(MeshPartBuilder part, Vector3 a, Vector3 b, Vector3 c, Vector3 d) {
        Vector3 normal = new Vector3(b).sub(a).crs(new Vector3(c).sub(a)).nor();
        part.rect(a, b, c, d, normal);
    }

    private static void border(MeshPartBuilder part, float y) {
        box(part, 0, y, -.37f, .76f, .026f, .07f);
        box(part, 0, y, .37f, .76f, .026f, .07f);
        box(part, -.37f, y, 0, .07f, .026f, .67f);
        box(part, .37f, y, 0, .07f, .026f, .67f);
    }

    private static void box(MeshPartBuilder part, float x, float y, float z, float width, float height, float depth) {
        BoxShapeBuilder.build(part, x, y, z, width, height, depth);
    }

    private static void rotatedBox(MeshPartBuilder part, float x, float y, float z,
                                   float width, float height, float depth, float angle) {
        part.setVertexTransform(new Matrix4().setToTranslation(x, y, z).rotate(Vector3.Y, angle));
        box(part, 0, 0, 0, width, height, depth);
        part.setVertexTransform(null);
    }

    private static void ellipsoid(MeshPartBuilder part, float x, float y, float z,
                                  float width, float height, float depth) {
        sphere(part, x, y, z, width, height, depth, 12, 8);
    }

    private static void sphere(MeshPartBuilder part, float x, float y, float z, float width, float height,
                               float depth, int around, int vertical) {
        part.setVertexTransform(new Matrix4().setToTranslation(x, y, z));
        SphereShapeBuilder.build(part, width, height, depth, around, vertical);
        part.setVertexTransform(null);
    }

    private Model finish() {
        Model model = builder.end();
        owned.add(model);
        return model;
    }

    @Override
    public void dispose() {
        for (Model model : owned) {
            model.dispose();
        }
    }

    private record PlayerGeometry(Outfit outfit, Helmet helmet) {
    }
}
