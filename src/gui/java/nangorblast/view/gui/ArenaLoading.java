package nangorblast.view.gui;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.TemporalAction;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.viewport.ExtendViewport;

/** Covers the lobby briefly while starting the arena, then fades off the new screen. */
final class ArenaLoading implements Disposable {

    private static final float TRANSITION_SECONDS = 3.5f;
    private static final float FADE_IN = .17f;
    private static final float FADE_OUT = .18f;
    private static final float CHARACTER_EXIT = .22f;
    private static final float MAX_FRAME_STEP = .05f;

    private final Stage stage = new Stage(new ExtendViewport(720, 560));
    private final Table cover = new Table();
    private final Table card = new Table();
    private final Image avatarSlot;
    private final Vector2 avatarCorner = new Vector2();
    private final Vector2 avatarEnd = new Vector2();
    private float elapsed;

    ArenaLoading(LobbyTheme theme) {
        cover.setFillParent(true);
        cover.setTouchable(Touchable.disabled);
        cover.setBackground(theme.loadingCover);
        cover.setVisible(false);
        stage.addActor(cover);

        avatarSlot = new Image(theme.spotlight, Scaling.fit);
        avatarSlot.getColor().a = .60f;
        card.add(avatarSlot).size(320, 334).padBottom(-48).row();
        Table caption = new Table();
        caption.setBackground(theme.menu);
        caption.pad(15, 26, 26, 29);
        caption.add(new Label("Loading arena", theme.heading));
        card.add(caption).width(264);
        cover.add(card);
    }

    boolean active() {
        return cover.isVisible();
    }

    float opacity() {
        return active() ? cover.getColor().a : 0;
    }

    void show(Runnable start, Runnable finish) {
        elapsed = 0;
        cover.getColor().a = 0;
        cover.setVisible(true);
        card.setVisible(true);
        cover.addAction(new TemporalAction(TRANSITION_SECONDS) {
            @Override
            protected void update(float progress) {
                elapsed = progress * TRANSITION_SECONDS;
                float remaining = TRANSITION_SECONDS - elapsed;
                if (remaining <= FADE_OUT && card.isVisible()) {
                    start.run();
                    card.setVisible(false);
                }
                float opacity = Math.min(elapsed / FADE_IN, remaining / FADE_OUT);
                cover.getColor().a = Interpolation.fade.apply(Math.clamp(opacity, 0, 1));
            }

            @Override
            protected void end() {
                cover.setVisible(false);
                finish.run();
            }
        });
    }

    void advance(float delta) {
        if (active()) {
            stage.act(Math.min(delta, MAX_FRAME_STEP));
        }
    }

    void resize(int width, int height) {
        if (width > 0 && height > 0) {
            stage.getViewport().update(width, height, true);
        }
    }

    void draw(LobbyAvatar avatar, DeeperStyle style) {
        if (active()) {
            stage.getViewport().apply();
            stage.draw();
            if (card.isVisible()) {
                drawCharacter(avatar, style);
            }
        }
    }

    private void drawCharacter(LobbyAvatar avatar, DeeperStyle style) {
        avatarSlot.localToStageCoordinates(avatarCorner.set(0, 0));
        avatarSlot.localToStageCoordinates(avatarEnd.set(avatarSlot.getWidth(), avatarSlot.getHeight()));
        stage.getViewport().project(avatarCorner);
        stage.getViewport().project(avatarEnd);
        float entering = Math.clamp(elapsed / FADE_IN, 0, 1);
        float leaving = Math.clamp((TRANSITION_SECONDS - FADE_OUT - elapsed) / CHARACTER_EXIT, 0, 1);
        float size = Interpolation.pow3Out.apply(entering) * Interpolation.fade.apply(leaving);
        float width = (avatarEnd.x - avatarCorner.x) * size;
        float height = (avatarEnd.y - avatarCorner.y) * size;
        float x = (avatarCorner.x + avatarEnd.x - width) * .5f;
        float y = (avatarCorner.y + avatarEnd.y - height) * .5f;
        avatar.drawLoading(style, Math.round(x), Math.round(y), Math.round(width), Math.round(height), elapsed);
    }

    @Override
    public void dispose() {
        stage.dispose();
    }
}
