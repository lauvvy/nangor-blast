package nangorblast.editor;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import nangorblast.core.Direction;
import nangorblast.core.InvalidMapException;
import nangorblast.core.Position;

/**
 * One Map Maker session on one file: turns key names into editor actions and builds the
 * screen as text. Key names are the ones {@code CliInput} uses ({@code UP}, {@code ENTER},
 * {@code SPACE}, ...), except that a printable key keeps its case, because {@code D} and
 * {@code d} mean different things here.
 *
 * <ul>
 *   <li>Arrows move the cursor.
 *   <li>A legend symbol ({@value MapEditor#PALETTE}) places it; Space places floor.
 *   <li>Tab checks the map; Enter checks it and saves it if it is valid.
 *   <li>Esc or Q leaves.
 * </ul>
 */
public final class MapMakerSession {

    private final MapEditor editor;
    private final Path file;
    private String message;
    private boolean finished;
    private boolean saved;

    public MapMakerSession(MapEditor editor, Path file) {
        this.editor = Objects.requireNonNull(editor, "editor");
        this.file = Objects.requireNonNull(file, "file");
        this.message = "Arrows move, type a symbol to place it. Enter saves, Q quits.";
    }

    public MapEditor editor() {
        return editor;
    }

    public String message() {
        return message;
    }

    public boolean isFinished() {
        return finished;
    }

    /** True once the layout has been written to the file in this session. */
    public boolean isSaved() {
        return saved;
    }

    public void handle(String key) {
        switch (key) {
            case "UP" -> editor.move(Direction.UP);
            case "DOWN" -> editor.move(Direction.DOWN);
            case "LEFT" -> editor.move(Direction.LEFT);
            case "RIGHT" -> editor.move(Direction.RIGHT);
            case "SPACE" -> place('.');
            case "TAB" -> message = editor.problem().map(p -> "Invalid: " + p.getMessage())
                    .orElse("Valid: the game will accept this map.");
            case "ENTER" -> save();
            case "ESCAPE", "Q", "q" -> finished = true;
            default -> {
                if (key.length() == 1 && MapEditor.PALETTE.indexOf(key.charAt(0)) >= 0) {
                    place(key.charAt(0));
                } else {
                    message = "Unknown key. Symbols: " + MapEditor.PALETTE + "  Space floor  Tab check  Enter save  Q quit";
                }
            }
        }
    }

    private void place(char symbol) {
        try {
            editor.place(symbol);
            message = "Placed '" + symbol + "' at row " + (editor.cursor().row() + 1)
                    + ", column " + (editor.cursor().col() + 1) + ".";
        } catch (IllegalArgumentException ex) {
            message = ex.getMessage() + ".";
        }
    }

    private void save() {
        try {
            editor.save(file);
            saved = true;
            message = "Saved to " + file + ". Play it with --map " + file;
        } catch (InvalidMapException ex) {
            message = ex.getMessage();
        }
    }

    /** The whole screen: title, the grid with the cursor in brackets, counts, legend, message. */
    public List<String> screen() {
        List<String> lines = new ArrayList<>();
        lines.add("NANGOR BLAST - Map Maker   " + file);
        lines.add("");
        Position cursor = editor.cursor();
        for (int row = 0; row < MapEditor.HEIGHT; row++) {
            StringBuilder line = new StringBuilder();
            for (int col = 0; col < MapEditor.WIDTH; col++) {
                char symbol = editor.at(new Position(col, row));
                boolean here = cursor.row() == row && cursor.col() == col;
                line.append(here ? '[' : ' ').append(symbol).append(here ? ']' : ' ');
            }
            lines.add(line.toString());
        }
        lines.add("");
        lines.add(String.format("P %d/1   E %d/5   B %d/1   X %d/1   Lava %d   Power-ups %d",
                editor.count('P'), editor.count('E'), editor.count('B'), editor.count('X'), editor.count('H'),
                editor.count('+') + editor.count('f') + editor.count('s') + editor.count('r') + editor.count('h')));
        lines.add(". floor  # wall  D destructible  R reinforced  P player  E enemy  B boss  X exit");
        lines.add("H lava  + bomb up  f fire up  s speed up  r remote detonator  h heart");
        lines.add("Arrows move  Space floor  Tab check  Enter save  Q quit");
        lines.add("");
        lines.add(message);
        return List.copyOf(lines);
    }
}
