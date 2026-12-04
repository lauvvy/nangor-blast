package nangorblast.view.gui;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.GdxRuntimeException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import nangorblast.core.ConfigLoadException;
import nangorblast.core.GameState;
import nangorblast.core.InvalidMapException;
import nangorblast.input.Action;
import nangorblast.input.Command;
import nangorblast.input.KeyBindings;
import nangorblast.view.WorldSnapshot;

/** Owns the graphics and sound resources on libGDX's window thread. */
public final class GuiPreview extends ApplicationAdapter {

    public static final String TITLE = "Nangor Blast 3D";
    private static final float APPEARANCE_SAVE_DELAY = .35f;
    private final Supplier<WorldSnapshot> snapshots;
    private final GuiInput input;
    private final Consumer<Command> commands;
    private final KeyBindings bindings;
    private final IntConsumer startGame;
    private final MapMakerConfig mapMakerConfig;
    private GuiRenderer renderer;
    private GameOverlay overlay;
    private LobbyMenu lobby;
    private LobbyAvatar avatar;
    private ArenaLoading arenaLoading;
    private DesktopAudio audio;
    private AudioSettings audioSettings;
    private DesktopMapMaker mapMaker;
    private InputMultiplexer gameControls;
    private Preferences appearancePreferences;
    private PlayerAppearances appearances;
    private PlayerAppearances savedAppearances;
    private float appearanceSaveDelay;
    private boolean showingLobby;
    private boolean showingAudioSettings;
    private boolean showingMapMaker;

    public record MapMakerConfig(Path template, Path folder, BiConsumer<String, List<String>> play) {
        public MapMakerConfig {
            Objects.requireNonNull(template);
            Objects.requireNonNull(folder);
            Objects.requireNonNull(play);
        }
    }

    public GuiPreview(Supplier<WorldSnapshot> snapshots, GuiInput input, Consumer<Command> commands,
                      KeyBindings bindings) {
        this(snapshots, input, commands, bindings, players -> commands.accept(new Command(0, Action.CHOICE_1)));
    }

    public GuiPreview(Supplier<WorldSnapshot> snapshots, GuiInput input, Consumer<Command> commands,
                      KeyBindings bindings, IntConsumer startGame) {
        this(snapshots, input, commands, bindings, startGame, null);
    }

    public GuiPreview(Supplier<WorldSnapshot> snapshots, GuiInput input, Consumer<Command> commands,
                      KeyBindings bindings, IntConsumer startGame, MapMakerConfig mapMakerConfig) {
        this.snapshots = Objects.requireNonNull(snapshots);
        this.input = Objects.requireNonNull(input);
        this.commands = Objects.requireNonNull(commands);
        this.bindings = Objects.requireNonNull(bindings);
        this.startGame = Objects.requireNonNull(startGame);
        this.mapMakerConfig = mapMakerConfig;
    }

    @Override
    public void create() {
        appearancePreferences = Gdx.app.getPreferences("nangor-blast-appearance");
        appearances = PlayerAppearances.load(appearancePreferences);
        savedAppearances = appearances;
        renderer = new GuiRenderer();
        renderer.setAppearances(appearances);
        audio = new DesktopAudio();
        overlay = new GameOverlay(bindings, this::choose, this::openAudioSettings);
        lobby = new LobbyMenu(bindings, this::choose, this::changeAppearances, appearances,
                audio::menuClick, this::openAudioSettings, mapMakerConfig == null ? null : this::openMapMaker);
        arenaLoading = new ArenaLoading(lobby.theme());
        audioSettings = new AudioSettings(audio, lobby.theme(), this::closeAudioSettings);
        avatar = new LobbyAvatar();
        lobby.setActive(false);
        input.start(command -> {
            audio.keyboard(command);
            commands.accept(command);
        });
        gameControls = new InputMultiplexer(overlay.stage(), input);
        Gdx.input.setInputProcessor(gameControls);
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    @Override
    public void resize(int width, int height) {
        overlay.resize(width, height);
        lobby.resize(width, height);
        arenaLoading.resize(width, height);
        audioSettings.resize(width, height);
        if (mapMaker != null) {
            mapMaker.resize(width, height);
        }
    }

    @Override
    public void render() {
        float frameSeconds = Gdx.graphics.getDeltaTime();
        boolean drawable = Gdx.graphics.getWidth() > 0 && Gdx.graphics.getHeight() > 0;
        if (drawable) {
            arenaLoading.advance(frameSeconds);
        }
        WorldSnapshot snapshot = snapshots.get();
        if (snapshot == null) {
            saveAppearance();
            Gdx.app.exit();
            return;
        }
        audio.update(snapshot, frameSeconds);
        if (appearanceSaveDelay > 0) {
            appearanceSaveDelay -= Math.max(0, frameSeconds);
            if (appearanceSaveDelay <= 0) {
                saveAppearance();
            }
        }
        input.repeatMovement(snapshot.state());
        if (drawable) {
            boolean mainMenu = snapshot.state() == GameState.MENU && snapshot.panel() != null
                    && snapshot.panel().title().equals("NANGOR BLAST");
            if (showingLobby != mainMenu) {
                if (showingLobby) {
                    saveAppearance();
                } else {
                    overlay.resetHud();
                }
                showingLobby = mainMenu;
                input.clearKeys();
                lobby.setActive(mainMenu);
                updateInputProcessor();
            }
            float loadingOpacity = arenaLoading.opacity();
            if (loadingOpacity == 1) {
                renderer.renderLoading(snapshot);
            } else if (mainMenu) {
                renderer.renderLobby(snapshot);
                if (showingMapMaker) {
                    mapMaker.draw();
                } else {
                    lobby.draw();
                    Rectangle preview = lobby.previewBounds();
                    avatar.draw(lobby.previewStyle(), Math.round(preview.x), Math.round(preview.y),
                            Math.round(preview.width), Math.round(preview.height), frameSeconds,
                            lobby.customizing(), lobby.previewHeading());
                }
            } else {
                overlay.update(snapshot);
                int left = overlay.arenaLeft();
                renderer.render(snapshot, left, Gdx.graphics.getWidth() - left, overlay.arenaHeight());
                overlay.draw();
            }
            if (showingAudioSettings) {
                audioSettings.draw();
            }
            if (loadingOpacity > 0 && loadingOpacity < 1) {
                renderer.drawLoadingBackdrop(loadingOpacity);
            }
            arenaLoading.draw(avatar, appearances.playerOne());
        }
    }

    private void openMapMaker() {
        clearKeys();
        if (mapMaker == null) {
            mapMaker = new DesktopMapMaker(lobby.theme(), mapMakerConfig.template(), mapMakerConfig.folder(),
                    mapMakerConfig.play(), this::closeMapMaker, audio::menuClick);
            mapMaker.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        }
        showingMapMaker = true;
        mapMaker.open();
        updateInputProcessor();
    }

    private void closeMapMaker() {
        mapMaker.cancelInput();
        showingMapMaker = false;
        updateInputProcessor();
    }

    private void openAudioSettings() {
        clearKeys();
        showingAudioSettings = true;
        audioSettings.open();
        updateInputProcessor();
        if (!showingLobby) {
            audio.menuClick();
        }
    }

    private void closeAudioSettings() {
        audioSettings.cancelDrag();
        audio.saveSettings();
        showingAudioSettings = false;
        updateInputProcessor();
        audio.menuClick();
    }

    private void updateInputProcessor() {
        if (arenaLoading.active()) {
            Gdx.input.setInputProcessor(null);
        } else if (showingAudioSettings) {
            Gdx.input.setInputProcessor(audioSettings.input());
        } else if (showingMapMaker) {
            Gdx.input.setInputProcessor(mapMaker.input());
        } else {
            Gdx.input.setInputProcessor(showingLobby ? lobby.input() : gameControls);
        }
    }

    private void choose(Action action) {
        saveAppearance();
        input.newSession();
        if (!showingLobby) {
            audio.menuClick();
        }
        if (showingLobby && action == Action.CHOICE_1) {
            int players = lobby.selectedPlayers();
            lobby.setInputBlocked(true);
            arenaLoading.show(() -> startArena(players), () -> {
                lobby.setInputBlocked(false);
                updateInputProcessor();
            });
            audio.beginLoading();
            updateInputProcessor();
            return;
        }
        commands.accept(new Command(0, action));
    }

    private void startArena(int players) {
        audio.endLoading();
        try {
            startGame.accept(players);
            lobby.showArenaError("");
        } catch (InvalidMapException | ConfigLoadException exception) {
            lobby.showArenaError("Could not load the arena. " + exception.getMessage());
            Gdx.app.error("GuiPreview", "Could not load the arena", exception);
        }
    }

    private void changeAppearances(PlayerAppearances next) {
        appearances = next;
        renderer.setAppearances(next);
        appearanceSaveDelay = APPEARANCE_SAVE_DELAY;
    }

    private void saveAppearance() {
        appearanceSaveDelay = 0;
        if (appearances != null && !appearances.equals(savedAppearances)) {
            try {
                appearances.save(appearancePreferences);
                savedAppearances = appearances;
            } catch (GdxRuntimeException exception) {
                Gdx.app.error("GuiPreview", "Could not save appearance", exception);
            }
        }
    }

    /** Releases inputs that may have been let go while the window was unfocused. */
    public void clearKeys() {
        input.clearKeys();
        if (lobby != null) {
            lobby.clearInput();
        }
        if (showingAudioSettings) {
            audioSettings.cancelDrag();
        }
        if (showingMapMaker) {
            mapMaker.cancelInput();
            mapMaker.open();
        }
    }

    @Override
    public void pause() {
        audio.suspend();
    }

    @Override
    public void resume() {
        audio.resume();
    }

    @Override
    public void dispose() {
        saveAppearance();
        Gdx.input.setInputProcessor(null);
        input.close();
        audioSettings.dispose();
        if (mapMaker != null) {
            mapMaker.dispose();
        }
        audio.dispose();
        avatar.dispose();
        arenaLoading.dispose();
        lobby.dispose();
        overlay.dispose();
        renderer.dispose();
    }
}
