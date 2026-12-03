package nangorblast.editor;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Path;
import nangorblast.core.GameException;
import org.jline.keymap.BindingReader;
import org.jline.keymap.KeyMap;
import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jline.utils.InfoCmp.Capability;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Bonus B03 in the terminal ({@code make map-maker MAP=...} or {@code Main --map-maker FILE}).
 * Reads keys, passes them to a {@link MapMakerSession}, and redraws the whole screen after
 * each key. The editor waits for keys, so redrawing everything is fast enough.
 */
public final class MapMaker {

    private static final Logger LOG = LoggerFactory.getLogger(MapMaker.class);

    private MapMaker() {
    }

    /** Edits {@code file} in the system terminal. Returns the process exit status. */
    public static int run(Path file) {
        try (Terminal terminal = TerminalBuilder.builder().system(true).build()) {
            if (terminal.getType().startsWith(Terminal.TYPE_DUMB)) {
                System.err.println("Nangor Blast: this terminal cannot be controlled (type " + terminal.getType()
                        + "). Run the Map Maker in Windows Terminal, PowerShell, or a Unix terminal.");
                return 1;
            }
            edit(terminal, new MapMakerSession(MapEditor.open(file), file));
            return 0;
        } catch (GameException e) {
            System.err.println("Nangor Blast: " + e.getMessage());
            return 1;
        } catch (IOException e) {
            System.err.println("Nangor Blast: cannot open the terminal: " + e.getMessage());
            return 1;
        }
    }

    /** Runs {@code session} on {@code terminal} until it is finished. Package-private for tests. */
    static void edit(Terminal terminal, MapMakerSession session) throws IOException {
        Attributes saved = terminal.enterRawMode();
        terminal.puts(Capability.enter_ca_mode);
        terminal.flush();
        try {
            BindingReader reader = new BindingReader(terminal.reader());
            KeyMap<String> keys = keyMap(terminal);
            draw(terminal, session);
            while (!session.isFinished()) {
                String key = reader.readBinding(keys);
                if (key == null) {
                    break; // input ended
                }
                session.handle(key);
                draw(terminal, session);
            }
        } finally {
            terminal.puts(Capability.exit_ca_mode);
            terminal.setAttributes(saved);
            terminal.flush();
        }
        LOG.info("Map Maker closed, saved: {}", session.isSaved());
    }

    private static void draw(Terminal terminal, MapMakerSession session) {
        terminal.puts(Capability.clear_screen);
        PrintWriter out = terminal.writer();
        for (String line : session.screen()) {
            out.print(line);
            out.print("\r\n");
        }
        out.flush();
    }

    /** Printable keys keep their case; the rest use the names {@code CliInput} uses. */
    private static KeyMap<String> keyMap(Terminal terminal) {
        KeyMap<String> keys = new KeyMap<>();
        for (char c = '!'; c <= '~'; c++) {
            keys.bind(String.valueOf(c), String.valueOf(c));
        }
        keys.bind("SPACE", " ");
        keys.bind("ENTER", "\r", "\n");
        keys.bind("TAB", "\t");
        keys.bind("ESCAPE", "\033");
        bindArrow(keys, terminal, "UP", 'A', Capability.key_up);
        bindArrow(keys, terminal, "DOWN", 'B', Capability.key_down);
        bindArrow(keys, terminal, "RIGHT", 'C', Capability.key_right);
        bindArrow(keys, terminal, "LEFT", 'D', Capability.key_left);
        keys.setNomatch("");
        keys.setAmbiguousTimeout(50);
        return keys;
    }

    private static void bindArrow(KeyMap<String> keys, Terminal terminal, String name, char suffix,
                                  Capability capability) {
        keys.bind(name, "\033[" + suffix, "\033O" + suffix);
        String fromTerminfo = KeyMap.key(terminal, capability);
        if (fromTerminfo != null && !fromTerminfo.isEmpty()) {
            keys.bind(name, fromTerminfo);
        }
    }
}
