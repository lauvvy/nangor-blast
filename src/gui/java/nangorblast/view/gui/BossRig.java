package nangorblast.view.gui;

import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import java.util.HashMap;
import java.util.Map;
import nangorblast.core.Direction;
import nangorblast.core.Position;
import nangorblast.model.boss.BossAttackState;
import nangorblast.view.WorldSnapshot.BossAttackType;
import nangorblast.view.WorldSnapshot.BossView;
import nangorblast.view.gui.SceneAnimation.Pose;

/** Moves Hades and draws impacts on the tiles already selected by the engine. */
final class BossRig {

    private final ModelInstance model;
    private final Node leftArm;
    private final Node rightArm;
    private final ColorAttribute core;
    private final Map<Position, ModelInstance> impacts = new HashMap<>();
    private Model impactModel;

    BossRig(ModelInstance model) {
        this.model = model;
        leftArm = model.getNode(StageModels.BOSS_LEFT_ARM);
        rightArm = model.getNode(StageModels.BOSS_RIGHT_ARM);
        core = model.getMaterial(StageModels.BOSS_CORE).get(ColorAttribute.class, ColorAttribute.Emissive);
    }

    Pose place(Position tile, BossView boss, float progress, StageModels models, Array<ModelInstance> effects) {
        float heading = heading(boss == null ? Direction.DOWN : boss.facing());
        Motion motion = motion(boss, progress);
        float width = 1 / (float) Math.sqrt(motion.height());
        Pose body = new Pose(tile.col() + .5f, motion.lift(), tile.row() + .5f, width, motion.height());
        model.transform.setToTranslation(body.x(), body.y(), body.z())
                .rotate(Vector3.Y, heading + motion.turn())
                .rotate(Vector3.X, motion.lean())
                .scale(width, motion.height(), width);
        leftArm.rotation.setEulerAngles(0, motion.leftPitch(), -motion.spread());
        rightArm.rotation.setEulerAngles(0, motion.rightPitch(), motion.spread());
        model.calculateTransforms();
        float heat = motion.heat();
        core.color.set(.14f + .68f * heat, .07f + .42f * heat, .02f + .16f * heat, 1);
        drawImpacts(boss, tile, heading, progress, models, effects);
        return body;
    }

    private void drawImpacts(BossView boss, Position origin, float heading, float progress,
                             StageModels models, Array<ModelInstance> effects) {
        if (boss == null || boss.state() != BossAttackState.ACTIVE || boss.attack() == BossAttackType.NONE) {
            impacts.clear();
            return;
        }
        Model next = models.bossImpact(boss.attack());
        if (next != impactModel) {
            impacts.clear();
            impactModel = next;
        }
        impacts.keySet().retainAll(boss.tiles());
        for (Position tile : boss.tiles()) {
            ModelInstance impact = impacts.computeIfAbsent(tile, ignored -> new ModelInstance(impactModel));
            placeImpact(impact, boss.attack(), origin, tile, heading, progress);
            effects.add(impact);
        }
    }

    private static void placeImpact(ModelInstance impact, BossAttackType attack, Position origin, Position tile,
                                    float heading, float progress) {
        int distance = origin.manhattanDistance(tile);
        float angle = MathUtils.atan2(tile.row() - origin.row(), tile.col() - origin.col());
        float pulse = switch (attack) {
            case HEAVY_PUNCH -> 1 - smooth(Math.abs(progress * 3.7f - distance * .36f));
            case SPIN -> .5f + .5f * MathUtils.cos(progress * MathUtils.PI2 * 2 - angle);
            case BEAM -> .66f + .34f * MathUtils.sin(MathUtils.PI * progress);
            case GROUND_SLAM -> 1 - smooth(progress * 1.5f - distance * .045f);
            default -> 1 - smooth(progress);
        };
        float turn = attack == BossAttackType.SPIN ? progress * 440 + angle * MathUtils.radiansToDegrees : heading;
        float spread = .78f + .22f * pulse;
        impact.transform.setToTranslation(tile.col() + .5f, .103f, tile.row() + .5f)
                .rotate(Vector3.Y, turn)
                .scale(spread, .62f + .51f * pulse, attack == BossAttackType.BEAM ? 1 : spread);
        for (var material : impact.materials) {
            material.get(BlendingAttribute.class, BlendingAttribute.Type).opacity = .52f + .44f * pulse;
        }
    }

    private static Motion motion(BossView boss, float progress) {
        if (boss == null || boss.state() == BossAttackState.COOLDOWN) {
            return boss != null && boss.vulnerable()
                    ? new Motion(0, 7, 0, .93f, -6, -6, 13, 1)
                    : new Motion(0, 0, 0, 1, 0, 0, 0, 0);
        }
        if (boss.state() == BossAttackState.WARNING) {
            float charge = smooth(progress);
            return switch (boss.attack()) {
                case HEAVY_PUNCH -> new Motion(0, -8 * charge, -17 * charge, 1,
                        -18 * charge, 41 * charge, 9 * charge, .54f * charge);
                case SPIN -> new Motion(.075f * charge, -4 * charge, -48 * charge, 1 - .075f * charge,
                        -16 * charge, -16 * charge, 51 * charge, .49f * charge);
                case BEAM -> new Motion(0, -13 * charge, 0, 1 + .06f * charge,
                        -21 * charge, -21 * charge, 17 * charge, .84f * charge);
                case GROUND_SLAM -> new Motion(.20f * charge, -6 * charge, 0, 1 + .10f * charge,
                        -146 * charge, -146 * charge, 27 * charge, .52f * charge);
                default -> new Motion(0, -5 * charge, 0, 1,
                        -28 * charge, -28 * charge, 8 * charge, .42f * charge);
            };
        }
        float impact = 1 - smooth(progress * 1.55f);
        float spin = MathUtils.sin(MathUtils.PI * progress);
        return switch (boss.attack()) {
            case HEAVY_PUNCH -> new Motion(.05f * impact, 14 * impact, 14 * impact, 1 - .075f * impact,
                    14 * impact, -105 * impact, 8 * impact, .54f * impact);
            case SPIN -> new Motion(.14f * spin, 0, -48 + 408 * progress, 1 - .09f * spin,
                    -13 * spin, -13 * spin, 58 * spin, .46f * spin);
            case BEAM -> new Motion(0, 10 * spin, 0, 1 - .048f * spin,
                    -26 * spin, -26 * spin, 28 * spin, .60f + .31f * spin);
            case GROUND_SLAM -> new Motion(0, 14 * impact, 0, 1 - .23f * impact,
                    28 * impact, 28 * impact, 14 * impact, .70f * impact);
            default -> new Motion(0, 9 * impact, 0, 1 - .08f * impact,
                    -44 * impact, -44 * impact, 12 * impact, .45f * impact);
        };
    }

    private static float heading(Direction direction) {
        return switch (direction) {
            case DOWN -> 0;
            case RIGHT -> 90;
            case UP -> 180;
            case LEFT -> -90;
        };
    }

    private static float smooth(float fraction) {
        float t = Math.clamp(fraction, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private record Motion(float lift, float lean, float turn, float height, float leftPitch, float rightPitch,
                          float spread, float heat) {
    }
}
