package nangorblast.view.gui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Button.ButtonStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.FocusListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import nangorblast.input.Action;
import nangorblast.input.KeyBindings;
import nangorblast.view.gui.DeeperStyle.Helmet;
import nangorblast.view.gui.DeeperStyle.Outfit;
import nangorblast.view.gui.DeeperStyle.Skin;

/** The desktop lobby and wardrobe, with a slot for the live character model. */
final class LobbyMenu implements Disposable {

    private static final float PANEL_WIDTH = 350;
    private static final float GAP = 26;
    private static final float HERO_WIDTH = 470;
    private static final float HERO_HEIGHT = 510;
    private static final float WIDE_RATIO = 1.24f;
    private static final float PAGE_FADE_OUT = .09f;
    private static final float PAGE_ENTER = .26f;
    private static final float CONTROLS_ENTER_DELAY = .10f;
    private static final float MAX_TRANSITION_STEP = .05f;
    private static final int START_CONTROL = 0;
    private static final int HELP_CONTROL = 4;
    private static final int EXIT_CONTROL = 5;
    private static final WardrobeTab[] WARDROBE_TABS = WardrobeTab.values();
    private static final Pattern HEX_COLOR = Pattern.compile("#?[0-9a-fA-F]{6}");
    private static final String PICKER_HINT = "Drag or press Enter";
    private final ExtendViewport viewport = new ExtendViewport(780, 600);
    private final Stage stage = new Stage(viewport);
    private final LobbyTheme theme = new LobbyTheme();
    private final Table root = new Table();
    private final Table actions = new Table();
    private final Table wordmark = new Table();
    private final Table hero = new Table();
    private final Image avatarSlot = new Image(theme.spotlight, Scaling.fit);
    private final Label avatarName = new Label("Deeper", theme.heading);
    private final Label outfit = new Label("", theme.muted);
    private final Label rotateHint = new Label("Drag to rotate", theme.muted);
    private final TextField colorCode = new TextField("", theme.hexInput);
    private final Label colorHint = new Label(PICKER_HINT, theme.muted);
    private final Label arenaError = new Label("", theme.warning);
    private final Label playMode = new Label("Mode  Solo", theme.option);
    private final List<Control> controls = new ArrayList<>();
    private final Rectangle preview = new Rectangle();
    private final Rectangle heroFrom = new Rectangle();
    private final Rectangle heroTo = new Rectangle();
    private final Vector2 previewCorner = new Vector2();
    private final Vector2 previewEnd = new Vector2();
    private final Vector2 pointerPosition = new Vector2();
    private final KeyBindings bindings;
    private final GuiInput keys;
    private final Consumer<Action> choose;
    private final Consumer<PlayerAppearances> edit;
    private final Runnable clickSound;
    private final Runnable openAudio;
    private final Runnable openMapMaker;
    private final SuitColorPicker colorPicker;
    private PlayerAppearances appearances;
    private boolean active;
    private boolean inputBlocked;
    private Mode mode = Mode.LANDING;
    private Mode transitionTarget;
    private float transitionTime;
    private int selectedPlayers = 1;
    private boolean editingPlayerTwo;
    private WardrobeTab wardrobeTab = WardrobeTab.SKIN;
    private boolean editingColor;
    private int selected;
    private int mainSelection;
    private float previewHeading;
    private int rotatingPointer = -1;
    private float lastRotationX;

    LobbyMenu(KeyBindings bindings, Consumer<Action> choose, Consumer<PlayerAppearances> edit,
              PlayerAppearances initial, Runnable clickSound, Runnable openAudio, Runnable openMapMaker) {
        this.bindings = Objects.requireNonNull(bindings);
        this.choose = Objects.requireNonNull(choose);
        this.edit = Objects.requireNonNull(edit);
        this.clickSound = Objects.requireNonNull(clickSound);
        this.openAudio = Objects.requireNonNull(openAudio);
        this.openMapMaker = openMapMaker;
        appearances = Objects.requireNonNull(initial);
        colorPicker = new SuitColorPicker(this::setSuitColor, () -> focus(firstOptionControl()));
        keys = new GuiInput(bindings);
        keys.start(command -> {
            if (acceptsInput() && command.playerIndex() == 0) {
                navigate(command.action());
            }
        });
        root.setFillParent(true);
        stage.addActor(root);
        actions.setBackground(theme.menu);
        actions.pad(16, 18, 31, 24);
        arenaError.setWrap(true);
        arenaError.setName("lobby-map-error");
        installHexInput();
        hero.setBackground(theme.hero);
        hero.pad(16, 18, 33, 25);
        hero.add(avatarSlot).grow().row();
        installRotation();
        Table caption = new Table();
        caption.setBackground(theme.heroCaption);
        caption.pad(9, 14, 17, 17);
        caption.add(avatarName).growX().left().padBottom(1);
        caption.add(rotateHint).right().padLeft(8).row();
        caption.add(outfit).colspan(2).left();
        hero.add(caption).growX().row();
        hero.setName("lobby-preview");
        createWordmark();
        rebuildControls();
    }

    private void installHexInput() {
        colorCode.setName("customize-hex");
        colorCode.setAlignment(Align.center);
        colorCode.setMaxLength(32);
        colorCode.setOnlyFontChars(false);
        colorCode.setFocusTraversal(false);
        colorCode.addListener(new FocusListener() {
            @Override
            public void keyboardFocusChanged(FocusEvent event, Actor actor, boolean focused) {
                if (focused) {
                    keys.clearKeys();
                    selected = firstOptionControl() + 1;
                    setColorEditing(false);
                    colorHint.setText("Enter to apply");
                } else {
                    colorCode.setText(previewStyle().colorLabel());
                    colorCode.clearSelection();
                    colorHint.setStyle(theme.muted);
                    colorHint.setText(PICKER_HINT);
                }
            }
        });
    }

    private void installRotation() {
        avatarSlot.setName("customize-avatar");
        avatarSlot.addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                if (!customizing() || rotatingPointer >= 0 || button != Buttons.LEFT) {
                    return false;
                }
                rotatingPointer = pointer;
                lastRotationX = x;
                return true;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer) {
                if (rotatingPointer == pointer) {
                    float turn = previewHeading + 360 * (x - lastRotationX) / avatarSlot.getWidth();
                    previewHeading = turn % 360;
                    if (previewHeading < 0) {
                        previewHeading += 360;
                    }
                    lastRotationX = x;
                }
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                if (rotatingPointer == pointer) {
                    rotatingPointer = -1;
                }
            }
        });
    }

    private void createWordmark() {
        wordmark.setName("lobby-wordmark");
        Texture texture = theme.loadWordmark();
        if (texture == null) {
            wordmark.add(new Label("NANGOR", theme.displayTitle)).row();
            wordmark.add(new Label("BLAST", theme.displayAccent)).padTop(-8);
        } else {
            Image art = new Image(texture);
            art.setScaling(Scaling.fit);
            wordmark.add(art).grow();
        }
    }

    void setActive(boolean active) {
        if (active == this.active) {
            return;
        }
        this.active = active;
        clearInput();
        if (active) {
            focus(selected);
        } else {
            finishTransition();
            stage.setKeyboardFocus(null);
        }
    }

    InputProcessor input() {
        return input;
    }

    void setInputBlocked(boolean blocked) {
        inputBlocked = blocked;
        clearInput();
    }

    LobbyTheme theme() {
        return theme;
    }

    boolean customizing() {
        return mode == Mode.WARDROBE;
    }

    int selectedPlayers() {
        return selectedPlayers;
    }

    void showArenaError(String message) {
        arenaError.setText(Objects.requireNonNull(message));
        if (mode == Mode.LANDING) {
            rebuildControls();
        }
    }

    DeeperStyle previewStyle() {
        return appearances.forPlayer(editingPlayerTwo);
    }

    float previewHeading() {
        return previewHeading;
    }

    void clearInput() {
        keys.clearKeys();
        stage.cancelTouchFocus();
        if (colorCode.hasKeyboardFocus()) {
            focus(firstOptionControl());
        }
    }

    private boolean acceptsInput() {
        return active && !inputBlocked && transitionTarget == null;
    }

    private final InputProcessor input = new InputAdapter() {
        @Override
        public boolean keyDown(int keycode) {
            if (!acceptsInput()) {
                return active && keys.keyDown(keycode);
            }
            boolean hexFocused = colorCode.hasKeyboardFocus();
            if (keycode == Keys.TAB && (hexFocused || bindings.commandFor("TAB").isEmpty())) {
                int offset = Gdx.input.isKeyPressed(Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Keys.SHIFT_RIGHT)
                        ? -1 : 1;
                focus(selected + offset);
                return true;
            }
            if (hexFocused) {
                switch (keycode) {
                    case Keys.ENTER, Keys.NUMPAD_ENTER -> applyHexColor();
                    case Keys.ESCAPE -> focus(firstOptionControl());
                    default -> stage.keyDown(keycode);
                }
                return true;
            }
            return keys.keyDown(keycode);
        }

        @Override
        public boolean keyTyped(char character) {
            if (!acceptsInput()) {
                return active && keys.keyTyped(character);
            }
            if (colorCode.hasKeyboardFocus()) {
                if (character != '\r' && character != '\n' && character != '\t') {
                    stage.keyTyped(character);
                }
                return true;
            }
            return keys.keyTyped(character);
        }

        @Override
        public boolean keyUp(int keycode) {
            if (!acceptsInput()) {
                return active && keys.keyUp(keycode);
            }
            return colorCode.hasKeyboardFocus() ? stage.keyUp(keycode) : keys.keyUp(keycode);
        }

        @Override
        public boolean touchDown(int x, int y, int pointer, int button) {
            if (!acceptsInput()) {
                return false;
            }
            if (button == Buttons.LEFT && colorCode.hasKeyboardFocus()) {
                stage.screenToStageCoordinates(pointerPosition.set(x, y));
                if (stage.hit(pointerPosition.x, pointerPosition.y, true) != colorCode) {
                    focus(firstOptionControl());
                }
            }
            return stage.touchDown(x, y, pointer, button);
        }

        @Override
        public boolean touchDragged(int x, int y, int pointer) {
            return acceptsInput() && stage.touchDragged(x, y, pointer);
        }

        @Override
        public boolean touchUp(int x, int y, int pointer, int button) {
            return acceptsInput() && stage.touchUp(x, y, pointer, button);
        }

        @Override
        public boolean touchCancelled(int x, int y, int pointer, int button) {
            return acceptsInput() && stage.touchCancelled(x, y, pointer, button);
        }

        @Override
        public boolean mouseMoved(int x, int y) {
            return acceptsInput() && stage.mouseMoved(x, y);
        }
    };

    void resize(int width, int height) {
        if (width > 0 && height > 0) {
            finishTransition();
            boolean wide = (float) width / height >= WIDE_RATIO;
            viewport.setMinWorldWidth(wide ? 780 : 540);
            viewport.setMinWorldHeight(wide ? 600 : 690);
            viewport.update(width, height, true);
            layoutLobby();
            focus(selected);
        }
    }

    /** Preview rectangle in logical window pixels with a bottom-left origin. */
    Rectangle previewBounds() {
        root.validate();
        hero.validate();
        avatarSlot.localToStageCoordinates(previewCorner.set(0, 0));
        avatarSlot.localToStageCoordinates(previewEnd.set(avatarSlot.getWidth(), avatarSlot.getHeight()));
        viewport.project(previewCorner);
        viewport.project(previewEnd);
        return preview.set(previewCorner.x, previewCorner.y,
                previewEnd.x - previewCorner.x, previewEnd.y - previewCorner.y);
    }

    void draw() {
        if (active) {
            viewport.apply();
            float delta = Gdx.graphics.getDeltaTime();
            stage.act(delta);
            advanceTransition(delta);
            stage.draw();
        }
    }

    private void layoutLobby() {
        float width = viewport.getWorldWidth();
        float height = viewport.getWorldHeight();
        boolean wide = width / height >= WIDE_RATIO;
        root.clearChildren();
        if (wide) {
            if (mode != Mode.LANDING) {
                float wardrobeWidth = Math.clamp(width * .455f, 343, 422);
                float heroWidth = Math.min(520, width - wardrobeWidth - GAP - 40);
                root.add(hero).size(heroWidth, Math.min(HERO_HEIGHT, height - 48)).padRight(GAP);
                root.add(actions).width(wardrobeWidth);
                return;
            }
            Table menuColumn = new Table();
            menuColumn.add(wordmark).size(PANEL_WIDTH + 4, 172).padBottom(18).row();
            menuColumn.add(actions).width(PANEL_WIDTH);
            root.add(menuColumn).padRight(GAP);
            float heroWidth = Math.min(HERO_WIDTH, width - PANEL_WIDTH - GAP - 40);
            root.add(hero).size(heroWidth, Math.min(HERO_HEIGHT, height - 48));
        } else {
            float heroWidth = Math.min(width - 52, 510);
            float wordmarkHeight = Math.clamp(height * .20f, 114, 160);
            float wordmarkSpace = mode == Mode.LANDING ? wordmarkHeight + 15 : 0;
            float outset = mode == Mode.LANDING ? 65 : 43;
            float heroHeight = Math.clamp(height - actions.getPrefHeight() - wordmarkSpace - outset, 190, 465);
            if (mode == Mode.LANDING) {
                root.add(wordmark).size(PANEL_WIDTH + 70, wordmarkHeight).padBottom(15).row();
            }
            if (mode != Mode.LANDING) {
                root.add(hero).size(heroWidth, heroHeight).padBottom(16).row();
                root.add(actions).width(PANEL_WIDTH + 28);
            } else {
                root.add(actions).width(PANEL_WIDTH + 28).padBottom(16).row();
                root.add(hero).size(heroWidth, heroHeight);
            }
        }
    }

    private void rebuildControls() {
        actions.clearChildren();
        controls.clear();
        switch (mode) {
            case LANDING -> buildLanding();
            case WARDROBE -> buildCustomization();
        }
        rotateHint.setVisible(customizing());
        showOutfit();
        layoutLobby();
        focus(selected);
    }

    private void buildLanding() {
        Button start = makeButton(theme.primary, "lobby-start", () -> choose.accept(Action.CHOICE_1), null);
        start.add(new Image(theme.playIcon)).size(23).padRight(12);
        start.add(new Label("Start Game", theme.primaryText)).growX().left();
        Table hint = new Table();
        hint.setBackground(theme.primaryHint);
        hint.pad(0, 5, 0, 5);
        hint.add(new Label(bindings.label(Action.CHOICE_1), theme.primaryKey)).center();
        start.add(hint).minWidth(28).height(27).padLeft(8);
        actions.add(start).height(55).growX().padBottom(9).row();

        Button customize = makeButton(theme.customizeAction, "lobby-customize", this::openCustomization, null);
        customize.add(new Image(theme.wardrobeIcon)).size(23).padRight(12);
        customize.add(new Label("Customize", theme.primaryText)).growX().left();
        Button audio = makeButton(theme.secondary, "lobby-audio", openAudio, null);
        audio.add(new Label("Audio", theme.action)).center();
        Table options = new Table();
        options.add(customize).height(51).growX().padRight(8);
        options.add(audio).size(84, 51);
        actions.add(options).growX().padBottom(9).row();

        Table links = new Table();
        Button modeToggle = makeButton(theme.secondary, "lobby-mode", this::togglePlayers,
                ignored -> selectedPlayers == 2);
        modeToggle.add(playMode).growX().left();
        Button help = makeButton(theme.secondary, "lobby-help", () -> choose.accept(Action.CHOICE_2), null);
        help.add(new Label("How to Play", theme.option)).growX().left();
        Button exit = makeButton(theme.quiet, "lobby-exit", () -> choose.accept(Action.CHOICE_3), null);
        exit.add(new Label("Exit", theme.option)).growX().left();
        links.add(modeToggle).height(44).growX();
        links.add(help).height(44).growX().padLeft(8);
        links.add(exit).width(61).height(44).padLeft(8);
        actions.add(links).growX().row();
        if (openMapMaker != null) {
            Button maker = makeButton(theme.secondary, "lobby-map-maker", openMapMaker, null);
            maker.add(new Label("Map Maker", theme.option));
            actions.add(maker).height(42).growX().padTop(8).row();
        }
        if (!arenaError.getText().isEmpty()) {
            arenaError.setWidth(PANEL_WIDTH - 34);
            actions.add(arenaError).growX().padTop(10).left().row();
        }
    }

    private void togglePlayers() {
        selectedPlayers = selectedPlayers == 1 ? 2 : 1;
        playMode.setText(selectedPlayers == 1 ? "Mode  Solo" : "Mode  Co-op");
        if (arenaError.getText().isEmpty()) {
            showOutfit();
        } else {
            showArenaError("");
        }
    }

    private void buildCustomization() {
        actions.add(new Label("Customize", theme.heading)).growX().left().padBottom(12).row();
        if (selectedPlayers == 2) {
            buildPlayerSelector();
        }

        Table tabs = new Table();
        for (WardrobeTab tab : WARDROBE_TABS) {
            Button button = makeButton(theme.wardrobeTab, "customize-tab-" + tab.name(),
                    () -> selectTab(tab), ignored -> wardrobeTab == tab);
            button.pad(0, 6, 0, 6);
            button.add(new Label(tab.label, theme.choiceText)).center();
            tabs.add(button).uniformX().growX().height(39).pad(0, 2, 0, 2);
        }
        actions.add(tabs).growX().padBottom(12).row();

        Table contents = new Table();
        contents.setBackground(theme.wardrobeContents);
        contents.pad(11, 12, 15, 14);
        switch (wardrobeTab) {
            case SKIN -> buildSkins(contents);
            case COLOR -> buildColor(contents);
            case OUTFIT -> buildOutfits(contents);
            case HELMET -> buildHelmets(contents);
        }
        actions.add(contents).height(186).growX().padBottom(11).row();
        addBack("customize-back");
    }

    private void buildPlayerSelector() {
        Table players = new Table();
        for (int player = 1; player <= 2; player++) {
            boolean second = player == 2;
            Button button = makeButton(theme.playerSelector, "customize-player-" + player,
                    () -> selectPlayer(second), ignored -> editingPlayerTwo == second);
            button.add(new Label("Player " + player, theme.choiceText));
            players.add(button).uniformX().growX().height(38).pad(0, 2, 0, 2);
        }
        actions.add(players).growX().padBottom(9).row();
    }

    private void selectPlayer(boolean second) {
        if (editingPlayerTwo != second) {
            stage.cancelTouchFocus();
            editingPlayerTwo = second;
            previewHeading = 0;
            setColorEditing(false);
            colorPicker.setRgb(previewStyle().rgb());
            showOutfit();
        }
    }

    private void addBack(String name) {
        Button back = makeButton(theme.secondary, name, this::closeSubmenu, null);
        back.add(new Label("Back", theme.action)).growX().left();
        back.add(new Label(bindings.label(Action.BACK), theme.muted)).right().padLeft(6);
        actions.add(back).height(41).growX().row();
    }

    private void buildColor(Table contents) {
        contents.top();
        Table colors = new Table();
        colors.add(new Label("Suit color", theme.section)).growX().left();
        colors.add(new Label("HEX", theme.muted)).padRight(7);
        colors.add(colorCode).size(105, 30).right();
        contents.add(colors).growX().padBottom(8).row();
        colorPicker.setRgb(previewStyle().rgb());
        controls.add(new Control(colorPicker, () -> setColorEditing(!editingColor), null));
        controls.add(new Control(colorCode, this::applyHexColor, null));
        contents.add(colorPicker).height(100).growX().pad(0, 3, 7, 3).row();
        contents.add(colorHint).growX().left();
    }

    private void applyHexColor() {
        String hex = colorCode.getText().strip();
        if (!HEX_COLOR.matcher(hex).matches()) {
            colorHint.setStyle(theme.warning);
            colorHint.setText("Enter a 6-digit HEX color");
            return;
        }
        int start = hex.charAt(0) == '#' ? 1 : 0;
        setSuitColor(Integer.parseInt(hex, start, hex.length(), 16));
        clickSound.run();
        colorHint.setStyle(theme.muted);
        colorHint.setText("Enter to apply");
        colorCode.selectAll();
    }

    private void setSuitColor(int rgb) {
        DeeperStyle style = previewStyle();
        colorPicker.setRgb(rgb);
        equip(new DeeperStyle(rgb, style.skin(), style.outfit(), style.helmet()));
    }

    private void buildSkins(Table contents) {
        for (Skin skin : Skin.values()) {
            Button button = makeButton(theme.customization, "customize-skin-" + skin.name(),
                    () -> {
                        DeeperStyle style = previewStyle();
                        equip(new DeeperStyle(style.rgb(), skin, style.outfit(), style.helmet()));
                    },
                    look -> look.skin() == skin);
            addOption(contents, button, skin.label(), theme.skinIcon(skin));
        }
    }

    private void buildOutfits(Table contents) {
        for (Outfit outfit : Outfit.values()) {
            Button button = makeButton(theme.customization, "customize-outfit-" + outfit.name(),
                    () -> {
                        DeeperStyle style = previewStyle();
                        equip(new DeeperStyle(style.rgb(), style.skin(), outfit, style.helmet()));
                    },
                    look -> look.outfit() == outfit);
            addOption(contents, button, outfit.label(), theme.outfitIcon(outfit));
        }
    }

    private void buildHelmets(Table contents) {
        for (Helmet helmet : Helmet.values()) {
            Button button = makeButton(theme.customization, "customize-helmet-" + helmet.name(),
                    () -> {
                        DeeperStyle style = previewStyle();
                        equip(new DeeperStyle(style.rgb(), style.skin(), style.outfit(), helmet));
                    },
                    look -> look.helmet() == helmet);
            addOption(contents, button, helmet.label(), theme.helmetIcon(helmet));
        }
    }

    private void addOption(Table options, Button option, String label, Drawable icon) {
        option.pad(8, 3, 8, 3);
        option.add(new Image(icon)).size(42).center().padBottom(8).row();
        option.add(new Label(label, theme.choiceText)).center();
        options.add(option).height(98).uniformX().growX().pad(0, 3, 0, 3);
    }

    private Button makeButton(ButtonStyle appearance, String name, Runnable activate, Predicate<DeeperStyle> worn) {
        Button button = new Button(appearance);
        button.setName(name);
        button.pad(0, 13, 0, 13);
        button.setTransform(true);
        button.setProgrammaticChangeEvents(false);
        int index = controls.size();
        controls.add(new Control(button, activate, worn));
        button.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (acceptsInput()) {
                    focus(index);
                    activate(controls.get(index));
                    showOutfit();
                }
            }
        });
        return button;
    }

    private void navigate(Action action) {
        if (editingColor) {
            adjustColor(action);
            return;
        }
        switch (action) {
            case MOVE_UP -> moveVertical(-1);
            case MOVE_DOWN -> moveVertical(1);
            case MOVE_LEFT -> moveHorizontal(-1);
            case MOVE_RIGHT -> moveHorizontal(1);
            case CONFIRM -> activate(controls.get(selected));
            case BACK, PAUSE -> {
                if (mode != Mode.LANDING) {
                    clickSound.run();
                    closeSubmenu();
                }
            }
            case CHOICE_1, CHOICE_2, CHOICE_3 -> {
                if (mode == Mode.LANDING) {
                    int target = switch (action) {
                        case CHOICE_1 -> START_CONTROL;
                        case CHOICE_2 -> HELP_CONTROL;
                        default -> EXIT_CONTROL;
                    };
                    focus(target);
                    activate(controls.get(target));
                }
            }
            default -> { }
        }
    }

    private void activate(Control control) {
        if (control.actor() instanceof Button button) {
            bounce(button);
            clickSound.run();
        }
        control.activate().run();
    }

    private int firstTabControl() {
        return selectedPlayers == 2 ? 2 : 0;
    }

    private int firstOptionControl() {
        return firstTabControl() + WARDROBE_TABS.length;
    }

    private boolean playerControlFocused() {
        return customizing() && selected < firstTabControl();
    }

    private boolean tabFocused() {
        return customizing() && selected >= firstTabControl() && selected < firstOptionControl();
    }

    private void moveVertical(int offset) {
        if (!customizing()) {
            focus(selected + offset);
        } else if (offset > 0 && tabFocused()) {
            focus(firstOptionControl());
        } else if (offset < 0 && tabFocused() && selectedPlayers == 2) {
            focus(editingPlayerTwo ? 1 : 0);
        } else if ((offset > 0 && playerControlFocused())
                || (offset < 0 && selected == firstOptionControl())) {
            focus(firstTabControl() + wardrobeTab.ordinal());
        } else {
            focus(selected + offset);
        }
    }

    private void moveHorizontal(int offset) {
        if (playerControlFocused()) {
            focus(Math.floorMod(selected + offset, firstTabControl()));
        } else if (tabFocused()) {
            int tab = selected - firstTabControl();
            selectTab(WARDROBE_TABS[Math.floorMod(tab + offset, WARDROBE_TABS.length)]);
        } else {
            focus(selected + offset);
        }
    }

    private void selectTab(WardrobeTab next) {
        selected = firstTabControl() + next.ordinal();
        if (wardrobeTab != next) {
            setColorEditing(false);
            stage.cancelTouchFocus();
            wardrobeTab = next;
            rebuildControls();
        } else {
            focus(selected);
        }
    }

    private void focus(int index) {
        selected = Math.floorMod(index, controls.size());
        Actor target = controls.get(selected).actor();
        if (editingColor && target != colorPicker) {
            setColorEditing(false);
        }
        if (active && stage.getKeyboardFocus() != target) {
            if (target instanceof Button button) {
                bounce(button);
            }
            stage.setKeyboardFocus(target);
            if (target == colorCode) {
                colorCode.selectAll();
            }
        }
    }

    private static void bounce(Button button) {
        button.clearActions();
        button.setOrigin(Align.center);
        button.setScale(.979f);
        button.addAction(Actions.scaleTo(1, 1, .20f, Interpolation.swingOut));
    }

    private void adjustColor(Action action) {
        boolean shift = Gdx.input.isKeyPressed(Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Keys.SHIFT_RIGHT);
        switch (action) {
            case MOVE_UP -> colorPicker.nudge(shift ? 6 : 0, 0, shift ? 0 : .035f);
            case MOVE_DOWN -> colorPicker.nudge(shift ? -6 : 0, 0, shift ? 0 : -.035f);
            case MOVE_LEFT -> colorPicker.nudge(shift ? -6 : 0, shift ? 0 : -.045f, 0);
            case MOVE_RIGHT -> colorPicker.nudge(shift ? 6 : 0, shift ? 0 : .045f, 0);
            case CONFIRM, BACK, PAUSE -> setColorEditing(false);
            default -> { }
        }
    }

    private void setColorEditing(boolean editing) {
        editingColor = editing;
        colorPicker.setEditing(editing);
        colorHint.setText(editing ? "Arrows / Shift for hue" : PICKER_HINT);
    }

    private void openCustomization() {
        transitionTo(Mode.WARDROBE);
    }

    private void closeSubmenu() {
        transitionTo(Mode.LANDING);
    }

    private void transitionTo(Mode next) {
        if (transitionTarget == null && mode != next) {
            transitionTarget = next;
            transitionTime = 0;
            keys.newSession();
            stage.cancelTouchFocus();
        }
    }

    private void advanceTransition(float delta) {
        if (transitionTarget == null) {
            return;
        }
        transitionTime += Math.min(delta, MAX_TRANSITION_STEP);
        if (transitionTime >= PAGE_FADE_OUT + PAGE_ENTER) {
            finishTransition();
            return;
        }
        if (transitionTime < PAGE_FADE_OUT) {
            setPageAlpha(1 - Interpolation.fade.apply(transitionTime / PAGE_FADE_OUT));
            return;
        }

        if (mode != transitionTarget) {
            root.validate();
            heroFrom.set(hero.getX(), hero.getY(), hero.getWidth(), hero.getHeight());
            showPage(transitionTarget);
            root.validate();
            heroTo.set(hero.getX(), hero.getY(), hero.getWidth(), hero.getHeight());
        }
        float entering = transitionTime - PAGE_FADE_OUT;
        placeHero(Interpolation.pow3Out.apply(entering / PAGE_ENTER));
        float controlsProgress = (entering - CONTROLS_ENTER_DELAY) / (PAGE_ENTER - CONTROLS_ENTER_DELAY);
        setPageAlpha(Interpolation.fade.apply(Math.clamp(controlsProgress, 0, 1)));
    }

    private void finishTransition() {
        if (transitionTarget == null) {
            return;
        }
        if (mode != transitionTarget) {
            showPage(transitionTarget);
        } else {
            placeHero(1);
        }
        transitionTarget = null;
        keys.newSession();
        setPageAlpha(1);
    }

    private void placeHero(float progress) {
        hero.setBounds(MathUtils.lerp(heroFrom.x, heroTo.x, progress),
                MathUtils.lerp(heroFrom.y, heroTo.y, progress),
                MathUtils.lerp(heroFrom.width, heroTo.width, progress),
                MathUtils.lerp(heroFrom.height, heroTo.height, progress));
    }

    private void setPageAlpha(float alpha) {
        actions.getColor().a = alpha;
        wordmark.getColor().a = alpha;
    }

    private void showPage(Mode next) {
        if (next == Mode.WARDROBE) {
            mainSelection = selected;
            wardrobeTab = WardrobeTab.SKIN;
            previewHeading = 0;
            selected = 0;
        } else {
            selected = mainSelection;
            editingPlayerTwo = false;
            setColorEditing(false);
        }
        mode = next;
        stage.setKeyboardFocus(null);
        rebuildControls();
    }

    private void equip(DeeperStyle next) {
        if (!next.equals(previewStyle())) {
            appearances = appearances.withStyle(editingPlayerTwo, next);
            edit.accept(appearances);
        }
        showOutfit();
    }

    private void showOutfit() {
        String playerName = editingPlayerTwo ? "Player 2" : "Player 1";
        avatarName.setText(customizing() && selectedPlayers == 2 ? playerName : "Deeper");
        DeeperStyle style = previewStyle();
        outfit.setText(style.skin().label() + " / " + style.outfit().label() + " / " + style.helmet().label());
        colorCode.setText(style.colorLabel());
        for (Control control : controls) {
            if (control.actor() instanceof Button button) {
                button.setChecked(control.worn() != null && control.worn().test(style));
            }
        }
    }

    @Override
    public void dispose() {
        keys.close();
        stage.dispose();
        colorPicker.dispose();
        theme.dispose();
    }

    private record Control(Actor actor, Runnable activate, Predicate<DeeperStyle> worn) {
    }

    private enum Mode {
        LANDING, WARDROBE
    }

    private enum WardrobeTab {
        SKIN("Skin"), COLOR("Color"), OUTFIT("Outfit"), HELMET("Helmet");

        private final String label;

        WardrobeTab(String label) {
            this.label = label;
        }
    }
}
