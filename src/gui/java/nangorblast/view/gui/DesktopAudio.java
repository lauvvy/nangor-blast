package nangorblast.view.gui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.GdxRuntimeException;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import nangorblast.core.EntityKind;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.input.Action;
import nangorblast.input.Command;
import nangorblast.view.WorldSnapshot;
import nangorblast.view.WorldSnapshot.Sprite;

/** Mixes background music and plays sound cues on the desktop window thread. */
final class DesktopAudio implements Disposable {

    static final int MIN_VOLUME = 0;
    static final int MAX_VOLUME = 100;
    private static final float MUSIC_GAIN = gain(-4);
    private static final float LOADING_MUSIC_GAIN = gain(-12);
    private static final float PAUSED_GAIN = gain(-15);
    private static final float FADE_PER_SECOND = MUSIC_GAIN / .36f;
    private static final float RESULT_FADE_PER_SECOND = MUSIC_GAIN / .10f;
    private static final float RESULT_OVERLAP_GAIN = gain(-4);
    private final Loop lobby = new Loop(loadMusic("quarry-lights"));
    private final Loop arena = new Loop(loadMusic("ember-run"));
    private final Map<Effect, Sound> sounds = new EnumMap<>(Effect.class);
    private final Preferences preferences = Gdx.app.getPreferences("nangor-blast-audio");
    private int musicVolume = readVolume("music");
    private int sfxVolume = readVolume("sfx");
    private boolean volumeChanged;
    private boolean loadingArena;
    private WorldSnapshot previous;

    DesktopAudio() {
        for (Effect effect : Effect.values()) {
            try {
                sounds.put(effect, Gdx.audio.newSound(Gdx.files.classpath("audio/" + effect.file + ".wav")));
            } catch (GdxRuntimeException error) {
                Gdx.app.error("DesktopAudio", "Could not load sound " + effect.file, error);
            }
        }
    }

    void update(WorldSnapshot snapshot, float delta) {
        float frameSeconds = Math.clamp(delta, 0, .10f);
        float step = frameSeconds * FADE_PER_SECOND;
        float musicScale = musicVolume / (float) MAX_VOLUME;
        GameState state = snapshot.state();
        boolean showingResult = state == GameState.WIN || state == GameState.LOSE;
        float lobbyGain = loadingArena && sfxVolume > 0 ? LOADING_MUSIC_GAIN : MUSIC_GAIN;
        lobby.fadeTo(state == GameState.MENU ? lobbyGain * musicScale : 0, step);
        float arenaGain = switch (state) {
            case MENU, WIN, LOSE -> 0;
            case PLAYING -> MUSIC_GAIN;
            case PAUSED -> PAUSED_GAIN;
        };
        float arenaStep = showingResult ? frameSeconds * RESULT_FADE_PER_SECOND : step;
        arena.fadeTo(arenaGain * musicScale, arenaStep);
        if (snapshot != previous) {
            if (previous != null && state != previous.state()) {
                switch (previous.state()) {
                    case WIN -> stop(Effect.WIN);
                    case LOSE -> stop(Effect.LOSE);
                    default -> { }
                }
            }
            for (Effect effect : effectsBetween(previous, snapshot)) {
                boolean resultCue = effect == Effect.WIN || effect == Effect.LOSE;
                play(effect, showingResult && !resultCue ? RESULT_OVERLAP_GAIN : 1);
            }
            previous = snapshot;
        }
    }

    void menuClick() {
        play(Effect.MENU);
    }

    void beginLoading() {
        loadingArena = sounds.containsKey(Effect.LOADING);
        play(Effect.LOADING);
    }

    void endLoading() {
        loadingArena = false;
        stop(Effect.LOADING);
    }

    int musicVolume() {
        return musicVolume;
    }

    int sfxVolume() {
        return sfxVolume;
    }

    void setMusicVolume(int value) {
        musicVolume = Math.clamp(value, MIN_VOLUME, MAX_VOLUME);
        if (musicVolume == 0) {
            lobby.fadeTo(0, MUSIC_GAIN);
            arena.fadeTo(0, MUSIC_GAIN);
        }
        volumeChanged = true;
    }

    void setSfxVolume(int value) {
        sfxVolume = Math.clamp(value, MIN_VOLUME, MAX_VOLUME);
        if (sfxVolume == 0) {
            sounds.values().forEach(Sound::stop);
        }
        volumeChanged = true;
    }

    void saveSettings() {
        if (volumeChanged) {
            try {
                preferences.putInteger("music", musicVolume);
                preferences.putInteger("sfx", sfxVolume);
                preferences.flush();
                volumeChanged = false;
            } catch (GdxRuntimeException error) {
                Gdx.app.error("DesktopAudio", "Could not save volume settings", error);
            }
        }
    }

    private int readVolume(String key) {
        try {
            return Math.clamp(preferences.getInteger(key, MAX_VOLUME), MIN_VOLUME, MAX_VOLUME);
        } catch (IllegalArgumentException | ClassCastException error) {
            return MAX_VOLUME;
        }
    }

    void keyboard(Command command) {
        if (previous == null || command.playerIndex() != 0) {
            return;
        }
        Action action = command.action();
        boolean pause = action == Action.PAUSE
                && (previous.state() == GameState.PLAYING || previous.state() == GameState.PAUSED);
        boolean selection = previous.panel() != null && switch (action) {
            case CONFIRM, BACK, CHOICE_1, CHOICE_2, CHOICE_3 -> true;
            default -> false;
        };
        if (pause || selection) {
            menuClick();
        }
    }

    void suspend() {
        lobby.pause();
        arena.pause();
        sounds.values().forEach(Sound::stop);
        previous = null;
    }

    void resume() {
        lobby.resume();
        arena.resume();
    }

    private void play(Effect effect) {
        play(effect, 1);
    }

    private void play(Effect effect, float mixGain) {
        Sound sound = sounds.get(effect);
        if (sound != null && sfxVolume > 0) {
            float pitch = 1 + effect.pitchVariation * (2 * ThreadLocalRandom.current().nextFloat() - 1);
            sound.play(mixGain * effect.volume * sfxVolume / MAX_VOLUME, pitch, 0);
        }
    }

    private void stop(Effect effect) {
        Sound sound = sounds.get(effect);
        if (sound != null) {
            sound.stop();
        }
    }

    static EnumSet<Effect> effectsBetween(WorldSnapshot previous, WorldSnapshot current) {
        EnumSet<Effect> effects = EnumSet.noneOf(Effect.class);
        if (previous == null || previous == current) {
            return effects;
        }
        if (current.state() != previous.state()) {
            if (current.state() == GameState.WIN) {
                effects.add(Effect.WIN);
            } else if (current.state() == GameState.LOSE) {
                effects.add(Effect.LOSE);
            }
        }
        // The final playing tick can both deal damage and end the round.
        if (previous.state() != GameState.PLAYING || current.state() == GameState.MENU
                || current.state() == GameState.PAUSED) {
            return effects;
        }

        boolean firstHurt = current.hud().lives() < previous.hud().lives();
        boolean secondHurt = current.hud().secondLives() >= 0
                && current.hud().secondLives() < previous.hud().secondLives();
        if (firstHurt) {
            effects.add(current.hud().lives() == 0 ? Effect.PLAYER_DOWN : Effect.HURT);
        }
        if (secondHurt) {
            effects.add(current.hud().secondLives() == 0 ? Effect.PLAYER_DOWN : Effect.HURT);
        }
        if (current.state() == GameState.PLAYING && ((firstHurt && current.hud().lives() > 0)
                || (secondHurt && current.hud().secondLives() > 0))) {
            effects.add(Effect.RESPAWN);
        }
        if (previous.bossWarnings().isEmpty() && !current.bossWarnings().isEmpty()) {
            effects.add(Effect.WARNING);
        }
        if (previous.sprites().equals(current.sprites())) {
            return effects;
        }

        Map<Long, Sprite> before = HashMap.newHashMap(previous.sprites().size());
        previous.sprites().forEach(sprite -> before.put(sprite.id(), sprite));
        Set<Position> players = new HashSet<>();
        Set<Long> pickups = new HashSet<>();
        for (Sprite sprite : current.sprites()) {
            Sprite old = before.get(sprite.id());
            switch (sprite.kind()) {
                case PLAYER, PLAYER_TWO -> {
                    players.add(sprite.position());
                    boolean respawn = sprite.kind() == EntityKind.PLAYER ? firstHurt : secondHurt;
                    if (!respawn && old != null && old.position().manhattanDistance(sprite.position()) == 1) {
                        effects.add(Effect.STEP);
                    }
                }
                case BOMB_NORMAL, BOMB_PUMPED, BOMB_REMOTE -> {
                    if (old == null) {
                        effects.add(Effect.PLACE);
                    } else if (old.stepSeconds() == 0 && sprite.stepSeconds() > 0) {
                        effects.add(Effect.KICK);
                    }
                }
                case EXPLOSION -> {
                    if (old == null) {
                        effects.add(Effect.BLAST);
                    }
                }
                case LAVA_WARNING, LAVA_ERUPTING -> {
                    if (old == null || old.kind() != sprite.kind()) {
                        effects.add(sprite.kind() == EntityKind.LAVA_WARNING ? Effect.LAVA_WARNING : Effect.LAVA_ERUPT);
                    }
                }
                default -> {
                    if (isPickup(sprite.kind())) {
                        pickups.add(sprite.id());
                    }
                }
            }
        }
        boolean collected = previous.sprites().stream().anyMatch(sprite -> isPickup(sprite.kind())
                && !pickups.contains(sprite.id()) && players.contains(sprite.position()));
        if (collected) {
            effects.add(Effect.PICKUP);
        }
        return effects;
    }

    private static boolean isPickup(EntityKind kind) {
        return switch (kind) {
            case POWER_UP_BOMB_UP, POWER_UP_FIRE_UP, POWER_UP_SPEED_UP,
                    POWER_UP_REMOTE_DETONATOR, POWER_UP_HEART -> true;
            default -> false;
        };
    }

    private static Music loadMusic(String name) {
        try {
            return Gdx.audio.newMusic(Gdx.files.classpath("audio/" + name + ".wav"));
        } catch (GdxRuntimeException error) {
            Gdx.app.error("DesktopAudio", "Could not load music " + name, error);
            return null;
        }
    }

    private static float gain(float decibels) {
        return (float) Math.pow(10, decibels / 20);
    }

    @Override
    public void dispose() {
        saveSettings();
        lobby.dispose();
        arena.dispose();
        sounds.values().forEach(Sound::dispose);
    }

    enum Effect {
        MENU("menu-tap", .41f, .045f),
        LOADING("arena-loading", .58f, 0),
        STEP("footstep", .26f, .10f),
        PLACE("bomb-place", .54f, .07f),
        KICK("bomb-kick", .48f, .06f),
        BLAST("bomb-blast", .73f, .035f),
        PICKUP("power-up", .54f, 0),
        HURT("player-hurt", .56f, .035f),
        PLAYER_DOWN("player-down", .48f, .035f),
        RESPAWN("player-respawn", .58f, 0),
        WARNING("hades-warning", .32f, 0),
        LAVA_WARNING("lava-warning", .48f, 0),
        LAVA_ERUPT("lava-erupt", .46f, 0),
        WIN("win", .82f, 0),
        LOSE("lose", .84f, 0);

        private final String file;
        private final float volume;
        private final float pitchVariation;

        Effect(String file, float volume, float pitchVariation) {
            this.file = file;
            this.volume = volume;
            this.pitchVariation = pitchVariation;
        }
    }

    private static final class Loop implements Disposable {
        private final Music stream;
        private boolean active;
        private float volume;

        Loop(Music stream) {
            this.stream = stream;
            if (stream != null) {
                stream.setLooping(true);
                stream.setVolume(0);
            }
        }

        void fadeTo(float target, float step) {
            if (stream == null) {
                return;
            }
            float next = volume + Math.clamp(target - volume, -step, step);
            if (next != volume) {
                volume = next;
                stream.setVolume(volume);
            }
            if (!active && volume > 0) {
                stream.play();
                active = true;
            } else if (active && volume == 0) {
                stream.stop();
                active = false;
            }
        }

        void pause() {
            if (active) {
                stream.pause();
            }
        }

        void resume() {
            if (active) {
                stream.play();
            }
        }

        @Override
        public void dispose() {
            if (stream != null) {
                stream.dispose();
            }
        }
    }
}
