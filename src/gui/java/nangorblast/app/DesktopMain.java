package nangorblast.app;

import com.badlogic.gdx.Files.FileType;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3WindowAdapter;
import java.nio.file.Path;
import nangorblast.input.KeyBindings;
import nangorblast.view.gui.GuiInput;
import nangorblast.view.gui.GuiPreview;

/** Desktop entry point for Nangor Blast. */
public final class DesktopMain {

    private DesktopMain() {
    }

    public static void main(String[] args) {
        KeyBindings bindings = KeyBindings.load(GameFactory.KEY_BINDINGS);
        GuiInput input = new GuiInput(bindings);
        Lwjgl3ApplicationConfiguration window = new Lwjgl3ApplicationConfiguration();
        window.setTitle(GuiPreview.TITLE);
        window.setWindowIcon(FileType.Internal,
                "art/nangor-blast-icon-16.png", "art/nangor-blast-icon-32.png",
                "art/nangor-blast-icon-48.png", "art/nangor-blast-icon-128.png");
        window.setWindowedMode(1100, 760);
        window.setWindowSizeLimits(420, 320, -1, -1);
        window.useVsync(true);
        window.setForegroundFPS(60);
        try (DesktopSession session = new DesktopSession(bindings, GameFactory::newWorld)) {
            session.start();
            GuiPreview preview = new GuiPreview(
                    () -> session.nextSnapshot(input::newSession), input, session::submit, bindings,
                    session::startGame,
                    new GuiPreview.MapMakerConfig(GameFactory.MAP_FILE, Path.of("config", "maps"),
                            session::startEditedArena));
            window.setWindowListener(new Lwjgl3WindowAdapter() {
                @Override
                public void focusLost() {
                    preview.clearKeys();
                }
            });
            new Lwjgl3Application(preview, window);
        }
    }
}
