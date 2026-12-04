package nangorblast.view.gui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.ui.Image;

/** Draws a fixed HUD slot with a brief pop and split when its life is lost. */
final class LifeHeart extends Image {
    private static final float POP_SECONDS = .085f;
    private static final float LOSS_SECONDS = .38f;

    private final OverlayTheme theme;
    private boolean filled;
    private boolean slotVisible;
    private float age = LOSS_SECONDS;

    LifeHeart(OverlayTheme theme) {
        super(theme.emptyHeart);
        this.theme = theme;
    }

    void setLife(boolean nextFilled, boolean showSlot, boolean animateLoss) {
        if (nextFilled || !animateLoss) {
            age = LOSS_SECONDS;
        } else if (filled) {
            age = 0;
        }
        filled = nextFilled;
        slotVisible = showSlot;
        setDrawable(filled ? theme.fullHeart : theme.emptyHeart);
        setVisible(slotVisible || isLosing());
    }

    boolean isLosing() {
        return age < LOSS_SECONDS;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (isLosing()) {
            age = Math.min(age + delta, LOSS_SECONDS);
            setVisible(slotVisible || isLosing());
        }
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        if (slotVisible) {
            super.draw(batch, parentAlpha);
        }
        if (!isLosing()) {
            return;
        }
        float color = batch.getPackedColor();
        float alpha = getColor().a * parentAlpha;
        float centerX = getX() + getWidth() / 2;
        float centerY = getY() + getHeight() / 2;
        if (age < POP_SECONDS) {
            float grow = Interpolation.pow2Out.apply(age / POP_SECONDS);
            float width = getWidth() * (1 + .23f * grow);
            float height = getHeight() * (1 + .23f * grow);
            batch.setColor(1, 1, 1, alpha);
            theme.fullHeart.draw(batch, centerX - width / 2, centerY - height / 2 + 2 * grow, width, height);
        } else {
            drawFragments(batch, centerX, centerY, alpha);
        }
        batch.setPackedColor(color);
    }

    private void drawFragments(Batch batch, float centerX, float centerY, float alpha) {
        float progress = (age - POP_SECONDS) / (LOSS_SECONDS - POP_SECONDS);
        float spread = Interpolation.pow2Out.apply(progress);
        float scale = 1.23f - .58f * progress;
        float width = getWidth() * scale / 2;
        float height = getHeight() * scale;
        float gap = getWidth() * .45f * spread;
        float lift = 2 + 7 * MathUtils.sin(progress * MathUtils.PI) - 8 * progress;
        float bottom = centerY + lift - height / 2;
        float fade = alpha * (1 - progress);

        batch.setColor(1, 1, 1, fade);
        theme.leftHeart.draw(batch, centerX - width - gap, bottom, width, height / 2, width, height, 1, 1, 26 * spread);
        theme.rightHeart.draw(batch, centerX + gap, bottom, 0, height / 2, width, height, 1, 1, -26 * spread);

        batch.setColor(1, .65f, .77f, fade);
        float radius = getWidth() * (.31f + .52f * spread);
        float spark = 2 + 3 * (1 - progress);
        for (int index = 0; index < 4; index++) {
            float direction = MathUtils.PI * (.21f + index * .5f);
            float x = centerX + MathUtils.cos(direction) * radius - spark / 2;
            float y = centerY + MathUtils.sin(direction) * radius - spark / 2;
            theme.resultSpark.draw(batch, x, y, spark, spark);
        }
    }
}
