package nangorblast.view.gui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Button.ButtonStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import nangorblast.core.GameState;
import nangorblast.input.Action;
import nangorblast.input.KeyBindings;
import nangorblast.model.Player;
import nangorblast.view.WorldSnapshot;
import nangorblast.view.WorldSnapshot.Hud;
import nangorblast.view.WorldSnapshot.Panel;

/** Displays the published menu and HUD without keeping a separate game state. */
final class GameOverlay implements Disposable {

    private static final List<Action> CHOICES = List.of(Action.CHOICE_1, Action.CHOICE_2, Action.CHOICE_3);
    private static final float INSET = 20;
    private static final float SIDE_CARD = 326;
    private static final float MODAL_CARD = 484;
    private static final float PAUSE_CARD = 512;
    private static final float HELP_CARD = 680;
    private static final float LONG_CARD = 580;
    private static final float RESULT_CARD = 608;

    private final Stage stage = new Stage(new ExtendViewport(720, 560));
    private final OverlayTheme theme = new OverlayTheme();
    private final KeyBindings bindings;
    private final Consumer<Action> choose;
    private final HowToPlayGuide guide;
    private final Table veil = layer();
    private final Table hudLayer = layer();
    private final Table modal = layer();
    private final Table hud = new Table();
    private final Table panel = new Table();
    private final Label title = new Label("", theme.title);
    private final Label message = new Label("", theme.highlight);
    private final Table lives = new Table();
    private final LifeRow firstLives = new LifeRow("P1", theme);
    private final LifeRow secondLives = new LifeRow("P2", theme);
    private final Label bomb = new Label("", theme.metric);
    private final Label score = new Label("", theme.metric);
    private final Label clock = new Label("", theme.metric);
    private final List<MenuChoice> choices = new ArrayList<>();
    private final Button audioButton = new Button(theme.buttons);
    private Panel previousPanel;
    private Hud previousHud;
    private GameState previousState = GameState.MENU;
    private boolean sideMenu;

    GameOverlay(KeyBindings bindings, Consumer<Action> choose, Runnable openAudio) {
        this.bindings = Objects.requireNonNull(bindings);
        this.choose = Objects.requireNonNull(choose);
        guide = new HowToPlayGuide(bindings, theme);
        stage.addActor(veil);
        stage.addActor(hudLayer);
        stage.addActor(modal);
        veil.setTouchable(Touchable.disabled);
        veil.setBackground(theme.scrim);
        hudLayer.setTouchable(Touchable.childrenOnly);
        hudLayer.top().padTop(INSET);
        hud.setName("hud-strip");
        hud.setBackground(theme.hud);
        hud.pad(12, 18, 20, 23);
        lives.setTouchable(Touchable.disabled);
        addMetric(hud, "Lives", lives, 156);
        addMetric(hud, "P1 Bomb", bomb, 165);
        addMetric(hud, "Score", score, 125);
        addMetric(hud, "Time", clock, 112);
        hud.add(pauseButton()).size(64, 54);
        hudLayer.add(hud);

        panel.setName("menu-card");
        panel.setBackground(theme.menu);
        panel.top().left().pad(21, 26, 33, 32);
        modal.add(panel).width(MODAL_CARD);
        title.setName("menu-title");
        message.setWrap(true);
        installAudioButton(Objects.requireNonNull(openAudio));
    }

    private void installAudioButton(Runnable openAudio) {
        var style = new ButtonStyle(theme.buttons);
        style.focused = theme.buttons.checked;
        audioButton.setStyle(style);
        audioButton.setName("pause-audio");
        audioButton.pad(0, 36, 0, 21);
        audioButton.add(new Label("Audio Settings", theme.paragraph)).growX().left();
        audioButton.add(new Label("Tab", theme.secondary)).right();
        audioButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                openAudio.run();
            }
        });
        stage.getRoot().addCaptureListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (!audioButton.hasParent()) {
                    return false;
                }
                boolean audioFocused = audioButton.hasKeyboardFocus();
                if (keycode == Keys.TAB) {
                    stage.setKeyboardFocus(audioFocused ? choices.get(previousPanel.selected()).button() : audioButton);
                    return true;
                }
                if (audioFocused && (keycode == Keys.ENTER || keycode == Keys.NUMPAD_ENTER)) {
                    openAudio.run();
                    return true;
                }
                return false;
            }
        });
    }

    Stage stage() {
        return stage;
    }

    void resize(int width, int height) {
        if (width > 0 && height > 0) {
            stage.getViewport().update(width, height, true);
        }
    }

    void update(WorldSnapshot snapshot) {
        GameState state = snapshot.state();
        boolean playingOrPaused = state == GameState.PLAYING || state == GameState.PAUSED;
        Hud nextHud = snapshot.hud();
        if (!nextHud.equals(previousHud)) {
            boolean animateLoss = previousHud != null && previousState == GameState.PLAYING
                    && (playingOrPaused || state == GameState.LOSE)
                    && nextHud.secondsLeft() <= previousHud.secondsLeft();
            updateHud(nextHud, animateLoss);
            previousHud = nextHud;
        }
        boolean finishingLoss = state == GameState.LOSE && (firstLives.isLosing()
                || (nextHud.secondLives() >= 0 && secondLives.isLosing()));
        Panel next = finishingLoss ? null : snapshot.panel();
        boolean wideMainMenu = next != null && state == GameState.MENU && next.items().size() == 3
                && (float) Gdx.graphics.getWidth() / Math.max(1, Gdx.graphics.getHeight()) >= 1.4f;
        hudLayer.setVisible(playingOrPaused || finishingLoss);
        hudLayer.setTouchable(playingOrPaused ? Touchable.childrenOnly : Touchable.disabled);
        modal.setVisible(next != null);
        veil.setVisible(next != null && !wideMainMenu);
        boolean layoutChanged = wideMainMenu != sideMenu;
        if (layoutChanged || !sameScreen(previousPanel, next)) {
            stage.cancelTouchFocus();
            stage.setKeyboardFocus(null);
            sideMenu = wideMainMenu;
            layoutMenu(next, snapshot);
        }
        if (next != null && (layoutChanged || !next.equals(previousPanel))) {
            for (int i = 0; i < choices.size(); i++) {
                choices.get(i).select(i == next.selected());
            }
            stage.setKeyboardFocus(choices.get(next.selected()).button());
            message.setText(next.message());
        }
        previousPanel = next;
        previousState = state;
    }

    void resetHud() {
        previousHud = null;
        previousState = GameState.MENU;
    }

    int arenaLeft() {
        return sideMenu ? unitsToPixels(SIDE_CARD + INSET * 2) : 0;
    }

    int arenaHeight() {
        int height = Gdx.graphics.getHeight();
        return hudLayer.isVisible() ? height - unitsToPixels(hud.getPrefHeight() + INSET + 10) : height;
    }

    void draw() {
        stage.getViewport().apply();
        stage.act(Gdx.graphics.getDeltaTime());
        stage.draw();
    }

    private void updateHud(Hud info, boolean animateLoss) {
        updateLives(info, animateLoss);
        String name = info.selectedBomb().name().toLowerCase(Locale.ROOT);
        bomb.setText(Character.toUpperCase(name.charAt(0)) + name.substring(1));
        score.setText(Integer.toString(info.score()));
        clock.setText(formatTime(info.secondsLeft()));
        clock.setColor(info.secondsLeft() < 30 ? OverlayTheme.DANGER : OverlayTheme.INK);
    }

    private void updateLives(Hud info, boolean animateLoss) {
        boolean coOp = info.secondLives() >= 0;
        boolean layoutChanged = previousHud == null || coOp != (previousHud.secondLives() >= 0);
        if (layoutChanged) {
            lives.clearChildren();
            firstLives.showLabel(coOp);
            lives.add(firstLives).left();
            if (coOp) {
                lives.row();
                lives.add(secondLives).left().padTop(2);
            }
        }
        if (layoutChanged || info.lives() != previousHud.lives()) {
            firstLives.setLives(info.lives(), animateLoss && !layoutChanged);
        }
        if (coOp && (layoutChanged || info.secondLives() != previousHud.secondLives())) {
            secondLives.setLives(info.secondLives(), animateLoss && !layoutChanged);
        }
    }

    private void layoutMenu(Panel screen, WorldSnapshot snapshot) {
        GameState state = snapshot.state();
        boolean paused = state == GameState.PAUSED;
        boolean help = screen != null && screen.title().equals("How to Play");
        boolean result = screen != null && screen.roundStats() != null;
        boolean longText = screen != null && screen.lines().size() > 3;
        modal.align(sideMenu ? Align.left : Align.center);
        modal.pad(sideMenu ? INSET : 0);
        if (paused) {
            modal.padTop(hud.getPrefHeight() + INSET).padBottom(28);
        }
        panel.setBackground(paused ? theme.pauseCard : theme.menu);
        panel.padTop(help ? 16 : 21).padBottom(help ? 27 : (paused ? 43 : 33));
        float width = result ? RESULT_CARD : (help ? HELP_CARD : (paused ? PAUSE_CARD : (longText ? LONG_CARD : MODAL_CARD)));
        modal.getCell(panel).width(sideMenu ? SIDE_CARD : width);
        modal.invalidateHierarchy();
        panel.clearChildren();
        choices.clear();
        if (screen == null) {
            return;
        }
        if (result) {
            layoutResult(screen, snapshot);
            panel.add(message).growX().left().padTop(4).row();
            return;
        }

        title.setText(sideMenu ? screen.title().replace(" ", "\n") : screen.title());
        title.setFontScale(help ? .80f : 1);
        title.setColor(switch (state) {
            case WIN -> OverlayTheme.SUCCESS;
            case LOSE -> OverlayTheme.DANGER;
            default -> OverlayTheme.INK;
        });
        panel.add(title).left().padBottom(help ? 9 : 6).growX().row();
        if (help) {
            panel.add(guide).growX().padBottom(10).row();
        } else {
            addPanelLines(screen.lines(), longText);
        }
        for (int i = 0; i < screen.items().size(); i++) {
            panel.add(addChoice(screen, i, theme.buttons)).height(help ? 42 : (paused ? 51 : 48))
                    .growX().padBottom(paused ? 4 : 6).row();
        }
        if (paused) {
            panel.add(audioButton).height(48).growX().padBottom(6).row();
        }
        panel.add(message).growX().left().padTop(4).row();
    }

    private void layoutResult(Panel screen, WorldSnapshot snapshot) {
        boolean won = snapshot.state() == GameState.WIN;
        panel.add(new RoundResultView(won, screen, snapshot.hud(), theme)).growX().padBottom(14).row();
        panel.add(addChoice(screen, 0, won ? theme.victoryAction : theme.defeatAction))
                .growX().height(54).padBottom(7).row();
        Table otherChoices = new Table();
        for (int index = 1; index < screen.items().size(); index++) {
            otherChoices.add(addChoice(screen, index, theme.buttons)).uniformX().growX()
                    .height(47).padRight(index < screen.items().size() - 1 ? 8 : 0);
        }
        panel.add(otherChoices).growX().row();
    }

    private void addPanelLines(List<String> lines, boolean longText) {
        Table accent = new Table();
        accent.setBackground(theme.rail);
        panel.add(accent).width(42).height(3).left().padBottom(12).row();
        for (String line : lines) {
            Label label = new Label(line.strip(), longText ? theme.helpText : theme.paragraph);
            label.setWrap(true);
            panel.add(label).left().growX().padBottom(longText ? 2 : 4).row();
        }
        if (!lines.isEmpty()) {
            panel.add().height(10).row();
        }
    }

    private Button addChoice(Panel screen, int index, ButtonStyle style) {
        Action action = CHOICES.get(index);
        Button button = new Button(style);
        button.setName("menu-option-" + index);
        button.setProgrammaticChangeEvents(false);
        var marker = new Label(" ", theme.highlight);
        button.pad(0, 12, 0, 21);
        button.add(marker).width(24).left();
        button.add(new Label(screen.items().get(index), theme.paragraph)).expandX().left();
        button.add(new Label(bindings.label(action), theme.secondary)).right().padLeft(10);
        button.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                choose.accept(action);
            }
        });
        choices.add(new MenuChoice(button, marker));
        return button;
    }

    private void addMetric(Table row, String label, Actor value, float width) {
        Table item = new Table();
        item.add(new Label(label, theme.secondary)).left().row();
        item.add(value).left();
        row.add(item).width(width).padRight(9).top();
    }

    private Button pauseButton() {
        Button button = new Button(theme.pauseButton);
        button.setName("pause-menu-button");
        button.setProgrammaticChangeEvents(false);
        for (int line = 0; line < 3; line++) {
            button.add(new Image(theme.menuLine)).size(22, 2.5f).padBottom(2).row();
        }
        button.add(new Label("Menu", theme.compact)).padTop(1);
        button.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                choose.accept(Action.PAUSE);
            }
        });
        return button;
    }

    private int unitsToPixels(float units) {
        return Math.round(units * Gdx.graphics.getHeight() / stage.getViewport().getWorldHeight());
    }

    static String formatTime(int seconds) {
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    private static boolean sameScreen(Panel before, Panel after) {
        if (before == null || after == null) {
            return before == after;
        }
        return before.title().equals(after.title()) && before.lines().equals(after.lines())
                && before.items().equals(after.items()) && Objects.equals(before.roundStats(), after.roundStats());
    }

    private static Table layer() {
        Table table = new Table();
        table.setFillParent(true);
        return table;
    }

    @Override
    public void dispose() {
        stage.dispose();
        theme.dispose();
    }

    private static final class LifeRow extends Table {
        private final Label label;
        private final LifeHeart[] hearts = new LifeHeart[Player.MAX_LIVES];

        LifeRow(String player, OverlayTheme theme) {
            setName("hud-" + player.toLowerCase(Locale.ROOT) + "-lives");
            label = new Label(player, theme.secondary);
            add(label);
            for (int index = 0; index < hearts.length; index++) {
                LifeHeart heart = new LifeHeart(theme);
                heart.setName(getName() + "-heart-" + (index + 1));
                hearts[index] = heart;
                add(heart).size(22).padRight(index + 1 < hearts.length ? 3 : 0);
            }
            showLabel(true);
        }

        void showLabel(boolean visible) {
            label.setVisible(visible);
            getCell(label).width(visible ? 24 : 0).padRight(visible ? 4 : 0);
            invalidateHierarchy();
        }

        void setLives(int count, boolean animateLoss) {
            int slots = Math.max(Player.START_LIVES, count);
            for (int index = 0; index < hearts.length; index++) {
                hearts[index].setLife(index < count, index < slots, animateLoss);
            }
        }

        boolean isLosing() {
            for (LifeHeart heart : hearts) {
                if (heart.isLosing()) {
                    return true;
                }
            }
            return false;
        }
    }

    private record MenuChoice(Button button, Label marker) {
        void select(boolean selected) {
            button.setChecked(selected);
            marker.setText(selected ? ">" : " ");
        }
    }
}
