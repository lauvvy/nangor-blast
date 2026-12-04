package nangorblast.view.gui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.FocusListener;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import java.util.List;
import java.util.function.IntConsumer;

/** The shared volume controls for the lobby and the pause screen. */
final class AudioSettings implements Disposable {

    private final Stage stage = new Stage(new ExtendViewport(540, 510));
    private final Slider music;
    private final Slider sfx;
    private final Button back;
    private final List<Actor> controls;
    private final Runnable close;
    private final InputProcessor input = new InputMultiplexer(new InputAdapter() {
        @Override
        public boolean keyDown(int keycode) {
            return navigate(keycode);
        }
    }, stage);

    AudioSettings(DesktopAudio audio, LobbyTheme theme, Runnable close) {
        this.close = close;
        Table screen = new Table();
        screen.setFillParent(true);
        screen.setBackground(theme.modalShade);
        stage.addActor(screen);

        Table panel = new Table();
        panel.setBackground(theme.menu);
        panel.pad(22, 26, 30, 29);
        screen.add(panel).width(420);
        panel.add(new Label("Audio Settings", theme.heading)).growX().padBottom(20).row();
        music = volumeControl(panel, "Music", "music-volume", audio.musicVolume(), audio::setMusicVolume, theme);
        sfx = volumeControl(panel, "SFX", "sfx-volume", audio.sfxVolume(), audio::setSfxVolume, theme);

        back = new Button(theme.secondary);
        back.setName("audio-back");
        back.add(new Label("Back", theme.action)).growX().left();
        back.add(new Label("Esc", theme.muted)).right();
        back.pad(0, 14, 0, 14);
        back.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                close.run();
            }
        });
        panel.add(back).height(43).growX().padTop(5).row();
        controls = List.of(music, sfx, back);
    }

    private Slider volumeControl(Table panel, String name, String id, int initial, IntConsumer change,
                                 LobbyTheme theme) {
        Table row = new Table();
        Label label = new Label(name, theme.action);
        Label value = new Label(Integer.toString(initial), theme.option);
        value.setName(id + "-value");
        Table line = new Table();
        line.add(label).growX().left();
        line.add(value).right();
        row.add(line).growX().row();
        Slider slider = new Slider(DesktopAudio.MIN_VOLUME, DesktopAudio.MAX_VOLUME, 1, false, theme.volumeSlider);
        slider.setName(id);
        slider.setValue(initial);
        slider.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                int current = Math.round(slider.getValue());
                value.setText(Integer.toString(current));
                change.accept(current);
            }
        });
        slider.addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                stage.setKeyboardFocus(slider);
                return false;
            }
        });
        slider.addListener(new FocusListener() {
            @Override
            public void keyboardFocusChanged(FocusEvent event, Actor actor, boolean focused) {
                if (focused) {
                    label.setColor(.66f, 1, .92f, 1);
                } else {
                    label.setColor(Color.WHITE);
                }
            }
        });
        row.add(slider).growX().height(34).row();
        panel.add(row).growX().padBottom(11).row();
        return slider;
    }

    InputProcessor input() {
        return input;
    }

    void open() {
        stage.setKeyboardFocus(music);
    }

    void cancelDrag() {
        stage.cancelTouchFocus();
    }

    void resize(int width, int height) {
        if (width > 0 && height > 0) {
            stage.getViewport().update(width, height, true);
        }
    }

    void draw() {
        stage.getViewport().apply();
        stage.act(Gdx.graphics.getDeltaTime());
        stage.draw();
    }

    private boolean navigate(int keycode) {
        Actor focused = stage.getKeyboardFocus();
        switch (keycode) {
            case Keys.ESCAPE, Keys.BACKSPACE -> close.run();
            case Keys.TAB, Keys.UP, Keys.DOWN -> {
                boolean reverse = keycode == Keys.UP || (keycode == Keys.TAB
                        && (Gdx.input.isKeyPressed(Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Keys.SHIFT_RIGHT)));
                int next = Math.floorMod(controls.indexOf(focused) + (reverse ? -1 : 1), controls.size());
                stage.setKeyboardFocus(controls.get(next));
            }
            case Keys.LEFT, Keys.RIGHT, Keys.HOME, Keys.END -> {
                if (focused instanceof Slider slider) {
                    float value = switch (keycode) {
                        case Keys.HOME -> DesktopAudio.MIN_VOLUME;
                        case Keys.END -> DesktopAudio.MAX_VOLUME;
                        case Keys.LEFT -> slider.getValue() - 1;
                        default -> slider.getValue() + 1;
                    };
                    slider.setValue(value);
                }
            }
            case Keys.ENTER, Keys.NUMPAD_ENTER -> {
                if (focused == back) {
                    close.run();
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public void dispose() {
        stage.dispose();
    }
}
