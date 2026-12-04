package nangorblast.view.gui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import java.util.Locale;
import nangorblast.view.WorldSnapshot.Hud;
import nangorblast.view.WorldSnapshot.Panel;

/** The animated desktop result header and the three stats from the finished round. */
final class RoundResultView extends Table {
    private static final float SCORE_REVEAL_SECONDS = .72f;
    private final Label score;
    private final int finalScore;
    private int visibleScore;
    private float elapsed;

    RoundResultView(boolean won, Panel panel, Hud hud, OverlayTheme theme) {
        setName("round-result");
        setTouchable(Touchable.disabled);
        finalScore = hud.score();
        score = new Label("0", theme.title);
        score.setName("result-score");

        Table banner = new Table();
        banner.setBackground(won ? theme.victoryBanner : theme.defeatBanner);
        banner.pad(7, 14, 12, 22);
        banner.add(new Emblem(won, theme)).size(174, 154).padRight(17);
        Table headline = new Table();
        headline.left();
        var title = new Label(panel.title(), theme.title);
        title.setColor(won ? OverlayTheme.VICTORY : OverlayTheme.DEFEAT);
        headline.add(title).left().padBottom(3).row();
        headline.add(new Label("Final score", theme.compact)).left().row();
        headline.add(score).left();
        banner.add(headline).growX().left();
        add(banner).growX().padBottom(11).row();

        var stats = panel.roundStats();
        Table metrics = new Table();
        metrics.add(metric("Enemies defeated", stats.defeated() + " / " + stats.enemies(),
                OverlayTheme.VICTORY, theme)).uniformX().growX().padRight(8);
        metrics.add(metric("Lives lost", Integer.toString(stats.livesLost()),
                OverlayTheme.DEFEAT, theme)).uniformX().growX().padRight(8);
        metrics.add(metric("Time left", GameOverlay.formatTime(hud.secondsLeft()),
                OverlayTheme.AMBER, theme)).uniformX().growX();
        add(metrics).growX();
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (visibleScore == finalScore) {
            return;
        }
        elapsed += delta;
        float progress = Math.min(elapsed / SCORE_REVEAL_SECONDS, 1);
        int next = progress == 1 ? finalScore : Math.round(finalScore * Interpolation.pow3Out.apply(progress));
        if (next != visibleScore) {
            score.setText(String.format(Locale.US, "%,d", next));
            visibleScore = next;
        }
    }

    private static Table metric(String caption, String value, Color tint, OverlayTheme theme) {
        Table tile = new Table();
        tile.setBackground(theme.resultTile);
        tile.pad(8, 6, 13, 9);
        var number = new Label(value, theme.metric);
        number.setColor(tint);
        tile.add(number).row();
        tile.add(new Label(caption, theme.compact));
        return tile;
    }

    private static final class Emblem extends Actor {
        private static final Color[] CONFETTI = {OverlayTheme.VICTORY, OverlayTheme.AMBER, OverlayTheme.DEFEAT};
        private static final Color SMOKE = new Color(0xC3A9E4FF);
        private final boolean won;
        private final Drawable art;
        private final Drawable particle;
        private float age;

        Emblem(boolean won, OverlayTheme theme) {
            this.won = won;
            art = won ? theme.victoryEmblem : theme.defeatEmblem;
            particle = won ? theme.resultSpark : theme.resultPuff;
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            age += delta;
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            float original = batch.getPackedColor();
            float scale = .78f + .22f * Interpolation.swingOut.apply(Math.min(age / .46f, 1));
            float centerX = getX() + getWidth() / 2;
            float centerY = getY() + getHeight() / 2;
            float alpha = parentAlpha * getColor().a;
            batch.setColor(1, 1, 1, alpha);
            float size = getHeight() * scale;
            float bob = MathUtils.sin(age * (won ? 4.1f : 2.2f)) * (won ? 3.2f : 1.5f);
            art.draw(batch, centerX - size / 2, centerY - size / 2 + bob, size, size);
            int count = won ? 10 : 5;
            for (int index = 0; index < count; index++) {
                float progress = (age * (won ? .68f : .43f) + .173f * index) % 1;
                float angle = index * 2.4f;
                float x = MathUtils.cos(angle) * (62 + 15 * progress);
                float y = won ? MathUtils.sin(angle) * (46 + 12 * progress) : 21 + 39 * progress;
                float dot = won ? 9 + 6 * (index % 3) : 7 + 11 * progress;
                float fade = MathUtils.sin(progress * MathUtils.PI) * (won ? .90f : .36f);
                Color tint = won ? CONFETTI[index % CONFETTI.length] : SMOKE;
                batch.setColor(tint.r, tint.g, tint.b, alpha * fade);
                particle.draw(batch, centerX + x - dot / 2, centerY + y - dot / 2, dot, dot);
            }
            batch.setPackedColor(original);
        }
    }
}
