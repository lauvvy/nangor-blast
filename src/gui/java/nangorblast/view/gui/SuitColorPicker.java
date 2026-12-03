package nangorblast.view.gui;

import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.utils.Disposable;
import java.util.Objects;
import java.util.function.IntConsumer;

/** Mouse and keyboard presentation of a single HSV suit color. */
final class SuitColorPicker extends Widget implements Disposable {

    private static final float HUE_WIDTH = 18;
    private static final float GAP = 9;
    private static final float MARKER = 16;
    private final Texture pixel = pixel();
    private final Texture tones = tones();
    private final Texture hues = hues();
    private final Texture ring = ring();
    private final Color sample = new Color();
    private final float[] hsv = new float[3];
    private final IntConsumer onColor;
    private float hue;
    private float saturation;
    private float value;
    private int rgb = -1;
    private int activePointer = -1;
    private boolean draggingHue;
    private boolean editing;

    SuitColorPicker(IntConsumer onColor, Runnable onFocus) {
        this.onColor = Objects.requireNonNull(onColor);
        setName("customize-color");
        addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                if (activePointer >= 0 || button != Buttons.LEFT) {
                    return false;
                }
                activePointer = pointer;
                draggingHue = x >= fieldWidth() + GAP * .5f;
                onFocus.run();
                samplePointer(x, y);
                return true;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer) {
                if (activePointer == pointer) {
                    samplePointer(x, y);
                }
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                if (activePointer == pointer) {
                    activePointer = -1;
                }
            }
        });
    }

    void setRgb(int rgb) {
        if (this.rgb == rgb) {
            return;
        }
        this.rgb = rgb;
        sample.set((rgb << 8) | 0xFF).toHsv(hsv);
        hue = hsv[0];
        saturation = hsv[1];
        value = hsv[2];
    }

    void setEditing(boolean editing) {
        this.editing = editing;
    }

    void nudge(float hueDelta, float saturationDelta, float valueDelta) {
        hue = (hue + hueDelta + 360) % 360;
        saturation = clamp(saturation + saturationDelta);
        value = clamp(value + valueDelta);
        sendColor();
    }

    private void samplePointer(float x, float y) {
        if (draggingHue) {
            hue = 359.99f * clamp(y / getHeight());
        } else {
            saturation = clamp(x / fieldWidth());
            value = clamp(y / getHeight());
        }
        sendColor();
    }

    private void sendColor() {
        int color = Color.rgb888(sample.fromHsv(hue, saturation, value));
        if (color != rgb) {
            rgb = color;
            onColor.accept(color);
        }
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        float packed = batch.getPackedColor();
        float alpha = parentAlpha * getColor().a;
        float x = getX();
        float y = getY();
        float field = fieldWidth();
        float strip = x + field + GAP;
        float height = getHeight();
        boolean focused = hasKeyboardFocus();
        if (editing) {
            batch.setColor(.60f, .96f, .88f, alpha);
        } else if (focused) {
            batch.setColor(.94f, .84f, 1, alpha);
        } else {
            batch.setColor(.46f, .31f, .59f, alpha);
        }
        batch.draw(pixel, x - 2, y - 2, field + 4, height + 4);
        batch.draw(pixel, strip - 2, y - 2, HUE_WIDTH + 4, height + 4);
        sample.fromHsv(hue, 1, 1).a = alpha;
        batch.setColor(sample);
        batch.draw(pixel, x, y, field, height);
        batch.setColor(1, 1, 1, alpha);
        batch.draw(tones, x, y, field, height);
        batch.draw(hues, strip, y, HUE_WIDTH, height);
        float markerX = x + 5 + saturation * (field - 10);
        float markerY = y + 5 + value * (height - 10);
        batch.draw(ring, markerX - MARKER / 2, markerY - MARKER / 2, MARKER, MARKER);
        float hueY = y + 2 + hue / 360 * (height - 4);
        batch.setColor(.14f, .08f, .22f, alpha);
        batch.draw(pixel, strip - 2, hueY - 2.5f, HUE_WIDTH + 4, 5);
        batch.setColor(1, 1, 1, alpha);
        batch.draw(pixel, strip - 1, hueY - 1, HUE_WIDTH + 2, 2);
        batch.setPackedColor(packed);
    }

    private float fieldWidth() {
        return getWidth() - HUE_WIDTH - GAP;
    }

    private static float clamp(float value) {
        return Math.clamp(value, 0, 1);
    }

    private static Texture pixel() {
        Pixmap image = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        image.drawPixel(0, 0, 0xFFFFFFFF);
        return finish(image);
    }

    private static Texture tones() {
        int size = 64;
        Pixmap image = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        image.setBlending(Pixmap.Blending.None);
        for (int y = 0; y < size; y++) {
            float value = 1 - (float) y / (size - 1);
            for (int x = 0; x < size; x++) {
                float saturation = (float) x / (size - 1);
                float alpha = 1 - value * saturation;
                // This neutral mask mixes any base hue into an HSV saturation/value field.
                float gray = alpha == 0 ? 0 : value * (1 - saturation) / alpha;
                image.drawPixel(x, y, Color.rgba8888(gray, gray, gray, alpha));
            }
        }
        return finish(image);
    }

    private static Texture hues() {
        int size = 128;
        Pixmap image = new Pixmap(1, size, Pixmap.Format.RGBA8888);
        Color hue = new Color(Color.WHITE);
        for (int y = 0; y < size; y++) {
            image.drawPixel(0, y, Color.rgba8888(hue.fromHsv(360 * (1 - (float) y / (size - 1)), 1, 1).clamp()));
        }
        return finish(image);
    }

    private static Texture ring() {
        int size = 32;
        Pixmap image = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        image.setColor(.14f, .08f, .22f, 1);
        image.fillCircle(size / 2, size / 2, 13);
        image.setColor(Color.WHITE);
        image.fillCircle(size / 2, size / 2, 10);
        image.setBlending(Pixmap.Blending.None);
        image.setColor(Color.CLEAR);
        image.fillCircle(size / 2, size / 2, 6);
        return finish(image);
    }

    private static Texture finish(Pixmap image) {
        try {
            Texture texture = new Texture(image);
            texture.setFilter(TextureFilter.Linear, TextureFilter.Linear);
            return texture;
        } finally {
            image.dispose();
        }
    }

    @Override
    public void dispose() {
        pixel.dispose();
        tones.dispose();
        hues.dispose();
        ring.dispose();
    }
}
