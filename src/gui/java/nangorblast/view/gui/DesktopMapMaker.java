package nangorblast.view.gui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Button.ButtonStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;
import nangorblast.core.ConfigLoadException;
import nangorblast.core.Direction;
import nangorblast.core.InvalidMapException;
import nangorblast.core.Position;
import nangorblast.editor.MapEditor;

/** Desktop controls for the shared Map Maker model. */
final class DesktopMapMaker implements Disposable {
    private static final Pattern MAP_NAME = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_-]{0,39}(\\.txt)?",
            Pattern.CASE_INSENSITIVE);
    private static final int PALETTE_COLUMNS = 7;
    private final Stage stage = new Stage(new ExtendViewport(612, 648));
    private final Table grid = new Table();
    private final Texture pixel = whitePixel();
    private final TextureRegionDrawable tileFill = new TextureRegionDrawable(pixel);
    private final Tile[][] tiles = new Tile[MapEditor.HEIGHT][MapEditor.WIDTH];
    private final Map<Brush, ButtonStyle> tileStyles = new EnumMap<>(Brush.class);
    private final Map<Brush, Button> brushes = new EnumMap<>(Brush.class);
    private final List<Actor> focusOrder = new ArrayList<>();
    private final Map<Actor, Runnable> actions = new IdentityHashMap<>();
    private final InputProcessor input = new InputMultiplexer(new InputAdapter() {
        @Override
        public boolean keyDown(int keycode) {
            return navigate(keycode);
        }
    }, stage);
    private final LobbyTheme theme;
    private final TextField name;
    private final Label status;
    private final Path folder;
    private final BiConsumer<String, List<String>> testPlay;
    private final Runnable close;
    private final Runnable clickSound;
    private MapEditor editor = MapEditor.blank();
    private Position cursor = new Position(1, 1);
    private Brush brush = Brush.FLOOR;

    DesktopMapMaker(LobbyTheme theme, Path template, Path folder, BiConsumer<String, List<String>> testPlay,
                    Runnable close, Runnable clickSound) {
        this.theme = theme;
        this.folder = folder;
        this.testPlay = testPlay;
        this.close = close;
        this.clickSound = clickSound;

        name = new TextField("", theme.hexInput);
        name.setMessageText("Map filename");
        name.setMaxLength(44);
        name.setName("map-filename");
        status = new Label("Choose a brush and click a tile. Arrow keys and Space also paint.", theme.muted);
        status.setWrap(true);
        status.setName("map-status");

        Table root = new Table();
        root.setFillParent(true);
        root.setBackground(theme.modalShade);
        stage.addActor(root);
        Table panel = new Table();
        panel.setBackground(theme.menu);
        panel.pad(15, 20, 30, 24);
        root.add(panel).width(578);

        Table heading = new Table();
        heading.add(new Label("Map Maker", theme.heading)).growX().left();
        heading.add(button("Back", "map-back", this.close, theme.quiet, theme.option)).size(76, 35);
        panel.add(heading).growX().padBottom(8).row();

        Table files = new Table();
        focusOrder.add(name);
        files.add(name).growX().height(36).padRight(6);
        files.add(button("New", "map-new", this::newMap, theme.secondary, theme.option)).size(68, 36).padRight(6);
        files.add(button("Load", "map-load", this::load, theme.secondary, theme.option)).size(68, 36);
        panel.add(files).growX().padBottom(8).row();

        buildGrid();
        panel.add(grid).center().padBottom(7).row();
        panel.add(buildPalette()).center().padBottom(6).row();

        Table commands = new Table();
        commands.defaults().height(38).growX();
        commands.add(button("Validate", "map-validate", this::validate, theme.secondary, theme.option)).padRight(6);
        commands.add(button("Save", "map-save", this::save, theme.customization, theme.option)).padRight(6);
        commands.add(button("Play Test", "map-play", this::play, theme.primary, theme.primaryKey));
        panel.add(commands).growX().row();
        panel.add(status).growX().minHeight(38).padTop(7).left().row();

        if (Files.isRegularFile(template)) {
            perform(() -> editor = MapEditor.open(template));
        }
        refreshGrid();
    }

    private void buildGrid() {
        grid.setName("map-grid");
        grid.setBackground(theme.mapGrid);
        grid.pad(6, 6, 10, 9);
        focusOrder.add(grid);
        for (Brush choice : Brush.values()) {
            Color fill = new Color(choice.color);
            Color brighter = fill.cpy().lerp(Color.WHITE, .22f);
            ButtonStyle style = new ButtonStyle(tileFill.tint(fill), tileFill.tint(brighter),
                    tileFill.tint(fill.cpy().lerp(new Color(0xF0ACFFFF), .52f)));
            style.over = tileFill.tint(brighter);
            tileStyles.put(choice, style);
        }
        for (int row = 0; row < MapEditor.HEIGHT; row++) {
            for (int col = 0; col < MapEditor.WIDTH; col++) {
                Position position = new Position(col, row);
                Button cell = new Button(tileStyles.get(Brush.FLOOR));
                cell.setName("map-tile-" + col + "-" + row);
                Label label = new Label("", theme.option);
                cell.add(label);
                cell.addListener(new ClickListener() {
                    @Override
                    public void clicked(InputEvent event, float x, float y) {
                        cursor = position;
                        stage.setKeyboardFocus(grid);
                        paint();
                    }
                });
                tiles[row][col] = new Tile(cell, label, position);
                grid.add(cell).size(35, 27).pad(1);
            }
            grid.row();
        }
    }

    private Table buildPalette() {
        Table palette = new Table();
        Brush[] choices = Brush.values();
        for (int index = 0; index < choices.length; index++) {
            Brush choice = choices[index];
            Button button = button(choice.label, "map-brush-" + choice.name(), () -> {
                brush = choice;
                brushes.forEach((kind, item) -> item.setChecked(kind == brush));
                stage.setKeyboardFocus(grid);
            }, theme.wardrobeTab, theme.option);
            brushes.put(choice, button);
            palette.add(button).size(72, 30).pad(1);
            if ((index + 1) % PALETTE_COLUMNS == 0) {
                palette.row();
            }
        }
        brushes.get(brush).setChecked(true);
        return palette;
    }

    private Button button(String title, String id, Runnable action, ButtonStyle style, Label.LabelStyle labelStyle) {
        Button button = new Button(style);
        button.setName(id);
        button.add(new Label(title, labelStyle));
        Runnable activate = () -> {
            clickSound.run();
            perform(action);
        };
        button.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                button.setChecked(false);
                stage.setKeyboardFocus(button);
                activate.run();
            }
        });
        focusOrder.add(button);
        actions.put(button, activate);
        return button;
    }

    private void paint() {
        perform(() -> {
            editor.place(cursor, brush.symbol);
            setStatus("Brush " + brush.label, false);
        });
        refreshGrid();
    }

    private void refreshGrid() {
        for (Tile[] row : tiles) {
            for (Tile tile : row) {
                Brush kind = Brush.from(editor.at(tile.position));
                tile.button.setStyle(tileStyles.get(kind));
                tile.button.setChecked(tile.position.equals(cursor));
                tile.label.setText(kind == Brush.FLOOR ? "" : String.valueOf(kind.symbol));
            }
        }
    }

    private void newMap() {
        editor = MapEditor.blank();
        name.setText("");
        cursor = editor.cursor();
        refreshGrid();
        setStatus("New layout", false);
        stage.setKeyboardFocus(grid);
    }

    private void load() {
        Path file = selectedFile();
        if (!Files.isRegularFile(file)) {
            throw new IllegalArgumentException("Map not found: " + file.getFileName());
        }
        editor = MapEditor.open(file);
        cursor = editor.cursor();
        refreshGrid();
        setStatus("Opened " + file.getFileName(), false);
    }

    private void validate() {
        editor.problem().ifPresentOrElse(problem -> setStatus(problem.getMessage(), true),
                () -> setStatus("Map is valid", false));
    }

    private void save() {
        Path file = selectedFile();
        editor.save(file);
        setStatus("Saved " + file.getFileName(), false);
    }

    private void play() {
        String title = name.getText().strip();
        if (title.toLowerCase(Locale.ROOT).endsWith(".txt")) {
            title = title.substring(0, title.length() - 4);
        }
        testPlay.accept(title.isBlank() ? "Custom map" : title, editor.rows());
        close.run();
    }

    private Path selectedFile() {
        String typed = name.getText().strip();
        if (!MAP_NAME.matcher(typed).matches()) {
            throw new IllegalArgumentException("Enter a map name using letters, numbers, hyphens or underscores.");
        }
        return folder.resolve(typed.toLowerCase(Locale.ROOT).endsWith(".txt") ? typed : typed + ".txt");
    }

    private void perform(Runnable work) {
        try {
            work.run();
        } catch (ConfigLoadException | InvalidMapException | IllegalArgumentException error) {
            setStatus(error.getMessage(), true);
        }
    }

    private void setStatus(String text, boolean error) {
        status.setColor(error ? new Color(0xFFC5B4FF) : Color.WHITE);
        status.setText(text);
    }

    private boolean navigate(int key) {
        Actor focus = stage.getKeyboardFocus();
        if (key == Keys.ESCAPE) {
            close.run();
            return true;
        }
        if (key == Keys.TAB) {
            boolean reverse = Gdx.input.isKeyPressed(Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Keys.SHIFT_RIGHT);
            int next = Math.floorMod(focusOrder.indexOf(focus) + (reverse ? -1 : 1), focusOrder.size());
            stage.setKeyboardFocus(focusOrder.get(next));
            return true;
        }
        if (focus == grid) {
            Direction direction = switch (key) {
                case Keys.LEFT -> Direction.LEFT;
                case Keys.UP -> Direction.UP;
                case Keys.RIGHT -> Direction.RIGHT;
                case Keys.DOWN -> Direction.DOWN;
                default -> null;
            };
            if (direction != null) {
                Position next = cursor.translate(direction);
                if (next.col() >= 0 && next.col() < MapEditor.WIDTH && next.row() >= 0 && next.row() < MapEditor.HEIGHT) {
                    cursor = next;
                    refreshGrid();
                }
                return true;
            }
            if (key == Keys.SPACE || key == Keys.ENTER) {
                paint();
                return true;
            }
        }
        Runnable action = actions.get(focus);
        if (action != null && (key == Keys.ENTER || key == Keys.NUMPAD_ENTER || key == Keys.SPACE)) {
            action.run();
            return true;
        }
        return false;
    }

    InputProcessor input() {
        return input;
    }

    void open() {
        stage.setKeyboardFocus(grid);
    }

    void cancelInput() {
        stage.cancelTouchFocus();
        stage.setKeyboardFocus(null);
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

    @Override
    public void dispose() {
        stage.dispose();
        pixel.dispose();
    }

    private static Texture whitePixel() {
        Pixmap surface = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        try {
            surface.setColor(Color.WHITE);
            surface.fill();
            return new Texture(surface);
        } finally {
            surface.dispose();
        }
    }

    private record Tile(Button button, Label label, Position position) { }

    private enum Brush {
        FLOOR('.', "Floor", 0x374768FF),
        WALL('#', "Wall", 0x695384FF),
        CRATE('D', "Crate", 0x955C3CFF),
        STEEL('R', "Steel", 0x516D89FF),
        PLAYER('P', "Player", 0x1C795DFF),
        ENEMY('E', "Enemy", 0x843D84FF),
        HADES('B', "Hades", 0xA03B44FF),
        EXIT('X', "Exit", 0x246C76FF),
        LAVA('H', "Lava", 0xB75025FF),
        BOMB_UP('+', "Bomb+", 0x9C7434FF),
        FIRE_UP('f', "Fire+", 0xA55139FF),
        SPEED_UP('s', "Speed+", 0x386FA1FF),
        REMOTE('r', "Remote", 0x624497FF),
        HEART('h', "Heart", 0xA3486CFF);

        private final char symbol;
        private final String label;
        private final int color;

        Brush(char symbol, String label, int color) {
            this.symbol = symbol;
            this.label = label;
            this.color = color;
        }

        static Brush from(char symbol) {
            for (Brush kind : values()) {
                if (kind.symbol == symbol) {
                    return kind;
                }
            }
            throw new IllegalArgumentException("Unknown map tile: " + symbol);
        }
    }
}
