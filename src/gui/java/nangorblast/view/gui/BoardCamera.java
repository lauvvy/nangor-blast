package nangorblast.view.gui;

import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;

/** Frames the whole stage, including model height and the base slab, at any aspect ratio. */
final class BoardCamera {

    static final float SIDE_MARGIN = 0.75f;
    static final float MIN_Y = -0.60f;
    static final float MAX_Y = 1.60f;
    private static final float PITCH_DEGREES = 60f;
    private static final float VERTICAL_FOV_DEGREES = 44f;
    private static final float FRAME_FILL = .94f;
    private static final float DEPTH_MARGIN = .5f;

    private BoardCamera() {
    }

    static void fit(PerspectiveCamera camera, int columns, int rows, int windowWidth, int windowHeight) {
        Vector3 target = new Vector3(columns * 0.5f, (MIN_Y + MAX_Y) * 0.5f, rows * 0.5f);
        float sinPitch = MathUtils.sinDeg(PITCH_DEGREES);
        float cosPitch = MathUtils.cosDeg(PITCH_DEGREES);
        camera.viewportWidth = Math.max(1, windowWidth);
        camera.viewportHeight = Math.max(1, windowHeight);
        camera.fieldOfView = VERTICAL_FOV_DEGREES;

        float halfWidth = target.x + SIDE_MARGIN;
        float halfHeight = (MAX_Y - MIN_Y) * .5f;
        float halfDepth = target.z + SIDE_MARGIN;
        float verticalSlope = (float) Math.tan(Math.toRadians(VERTICAL_FOV_DEGREES / 2)) * FRAME_FILL;
        float horizontalSlope = verticalSlope * camera.viewportWidth / camera.viewportHeight;
        float topLimit = Float.NEGATIVE_INFINITY;
        float bottomLimit = Float.POSITIVE_INFINITY;
        for (float height : new float[] {-halfHeight, halfHeight}) {
            for (float depth : new float[] {-halfDepth, halfDepth}) {
                // At distance d, each corner can occupy verticalSlope * (d - towardCamera) of screen height.
                float towardCamera = height * sinPitch + depth * cosPitch;
                float screenY = height * cosPitch - depth * sinPitch;
                topLimit = Math.max(topLimit, screenY + verticalSlope * towardCamera);
                bottomLimit = Math.min(bottomLimit, screenY - verticalSlope * towardCamera);
            }
        }

        float depthExtent = halfHeight * sinPitch + halfDepth * cosPitch;
        float widthDistance = depthExtent + halfWidth / horizontalSlope;
        float heightDistance = (topLimit - bottomLimit) / (2 * verticalSlope);
        float distance = Math.max(widthDistance, heightDistance);
        float targetOffset = (topLimit + bottomLimit) * .5f;
        target.add(0, targetOffset * cosPitch, -targetOffset * sinPitch);

        camera.position.set(target).add(0, distance * sinPitch, distance * cosPitch);
        camera.up.set(Vector3.Y);
        camera.lookAt(target);
        camera.normalizeUp();
        camera.near = Math.max(.1f, distance - depthExtent - DEPTH_MARGIN);
        camera.far = distance + depthExtent + DEPTH_MARGIN;
        camera.update();
    }
}
