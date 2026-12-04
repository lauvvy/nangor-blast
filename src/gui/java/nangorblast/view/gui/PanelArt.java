package nangorblast.view.gui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import java.util.function.Function;

/** Draws a lit face and extruded sides that keep their depth when a panel stretches. */
final class PanelArt {

    private PanelArt() {
    }

    static Drawable plum(int radius, int depth, float bevelWidth, Function<Pixmap, Texture> upload) {
        return raised(0x261B31FF, 0xE5B9FFFF, 0xA369C4FF, radius, depth, bevelWidth, upload);
    }

    static Drawable raised(int faceRgba, int rimRgba, int sideRgba, int radius, int depth,
                           Function<Pixmap, Texture> upload) {
        return raised(faceRgba, rimRgba, sideRgba, radius, depth, 3.5f, upload);
    }

    static Drawable raised(int faceRgba, int rimRgba, int sideRgba, int radius, int depth, float bevelWidth,
                           Function<Pixmap, Texture> upload) {
        int shadowDrop = Math.max(2, Math.round(depth * .16f));
        int bottomSpace = Math.max(6, shadowDrop + 3);
        int offsetX = Math.round(depth * .62f);
        // All of the offset corners and their shadows belong to the fixed parts of the patch.
        int sideSlice = radius + offsetX + 7;
        int topSlice = radius + depth + shadowDrop + 6;
        int bottomSlice = Math.max(radius + 1, 10) + bottomSpace + depth;
        int size = Math.max(76, Math.max(sideSlice * 2, topSlice + bottomSlice) + 6);
        int slices = Math.max(2, (depth + 1) / 2);
        float inset = 3;
        float right = size - 5 - offsetX;
        float bottom = size - bottomSpace - depth;
        var face = new Color(faceRgba);
        var rim = new Color(rimRgba);
        var side = new Color(sideRgba);
        var shadow = new Color(0x120A22FF);
        var pixel = new Color();
        var bevel = new Color();
        var faceShade = new Color();
        Pixmap pixels = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        try {
            pixels.setBlending(Pixmap.Blending.None);
            for (int row = 0; row < size; row++) {
                float y = row + .5f;
                float lightOnFace = 1 + .25f * Math.max(0, 1 - (y - inset) / 13)
                        - .16f * Math.max(0, 1 - (bottom - y) / 10);
                faceShade.set(face).mul(lightOnFace, lightOnFace, lightOnFace, 1);
                for (int col = 0; col < size; col++) {
                    float x = col + .5f;
                    float distance = roundedDistance(x, y, inset, right, bottom, radius);
                    float sideDistance = roundedDistance(x - offsetX, y - depth, inset, right, bottom, radius);
                    for (int slice = 1; slice < slices; slice++) {
                        float fraction = (float) slice / slices;
                        sideDistance = Math.max(sideDistance, roundedDistance(
                                x - offsetX * fraction, y - depth * fraction, inset, right, bottom, radius));
                    }
                    pixel.set(shadow);
                    float shadowDistance = roundedDistance(x - offsetX - 1, y - depth - shadowDrop,
                            inset, right, bottom, radius);
                    pixel.a = .68f * Math.clamp((shadowDistance + 2.5f) / 3, 0, 1);
                    if (sideDistance > -.5f) {
                        float depthShade = Math.clamp(.79f + .019f * (bottom - y), .49f, .96f);
                        bevel.set(side).mul(depthShade, depthShade, depthShade, 1);
                        pixel.lerp(bevel, Math.clamp(sideDistance + .5f, 0, 1));
                    }
                    if (distance > -.5f) {
                        float tangentX = Math.max(0, x - right + radius) - Math.max(0, inset + radius - x);
                        float tangentY = Math.max(0, y - bottom + radius) - Math.max(0, inset + radius - y);
                        float light = Math.clamp(.57f - (.22f * tangentX + .29f * tangentY) / radius, 0, 1);
                        float glint = .32f * light * Math.max(0, 1 - Math.abs(distance - 1.3f));
                        bevel.set(side).lerp(rim, light).lerp(Color.WHITE, glint);
                        bevel.lerp(faceShade, Math.clamp((distance - bevelWidth) / 1.6f, 0, 1));
                        pixel.lerp(bevel, Math.clamp(distance + .5f, 0, 1));
                    }
                    pixels.drawPixel(col, row, Color.rgba8888(pixel));
                }
            }
            return patch(upload.apply(pixels), sideSlice, sideSlice, topSlice, bottomSlice);
        } finally {
            pixels.dispose();
        }
    }

    private static float roundedDistance(float x, float y, float inset, float right, float bottom, float radius) {
        float dx = Math.max(0, Math.max(inset + radius - x, x - right + radius));
        float dy = Math.max(0, Math.max(inset + radius - y, y - bottom + radius));
        return radius - (float) Math.sqrt(dx * dx + dy * dy);
    }

    static Drawable patch(Texture texture, int left, int right, int top, int bottom) {
        return new PanelPatch(new NinePatch(texture, left, right, top, bottom));
    }

    private static final class PanelPatch extends NinePatchDrawable {
        private final float cornerWidth;
        private final float cornerHeight;

        PanelPatch(NinePatch patch) {
            super(patch);
            cornerWidth = patch.getLeftWidth() + patch.getRightWidth() + 1;
            cornerHeight = patch.getTopHeight() + patch.getBottomHeight() + 1;
            setLeftWidth(0);
            setRightWidth(0);
            setTopHeight(0);
            setBottomHeight(0);
            setMinWidth(0);
            setMinHeight(0);
        }

        @Override
        public void draw(Batch batch, float x, float y, float width, float height) {
            draw(batch, x, y, 0, 0, width, height, 1, 1, 0);
        }

        @Override
        public void draw(Batch batch, float x, float y, float originX, float originY, float width, float height,
                         float scaleX, float scaleY, float rotation) {
            if (width <= 0 || height <= 0) {
                return;
            }
            // Compact controls scale both axes of each corner together.
            float cornerScale = Math.min(1, Math.min(width / cornerWidth, height / cornerHeight));
            float patchOriginX = originX / cornerScale;
            float patchOriginY = originY / cornerScale;
            getPatch().draw(batch, x + originX - patchOriginX, y + originY - patchOriginY,
                    patchOriginX, patchOriginY, width / cornerScale, height / cornerScale,
                    scaleX * cornerScale, scaleY * cornerScale, rotation);
        }
    }
}
