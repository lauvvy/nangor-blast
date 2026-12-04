package nangorblast.editor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import nangorblast.core.Direction;
import nangorblast.core.InvalidMapException;
import nangorblast.core.MapRule;
import nangorblast.core.Position;
import nangorblast.mapio.MapValidator;

/**
 * Bonus B03: the Map Maker's model. Holds a 14 × 10 layout in the F07.2 legend and a cursor,
 * places symbols, checks the layout with {@link MapValidator}, and saves or loads the text
 * file the game reads. Has no terminal code, so it is tested without one.
 */
public final class MapEditor {

    public static final int WIDTH = MapValidator.WIDTH;
    public static final int HEIGHT = MapValidator.HEIGHT;

    /** Every symbol the editor places, in the order the help line lists them. */
    public static final String PALETTE = ".#DRPEBXH+fsrh";

    private final char[][] tiles = new char[HEIGHT][WIDTH];
    private final MapValidator validator = new MapValidator();
    private Position cursor = new Position(1, 1);

    private MapEditor() {
    }

    /** A new layout: walls around the edge, the player spawn at (1, 1), floor elsewhere. */
    public static MapEditor blank() {
        MapEditor editor = new MapEditor();
        for (int row = 0; row < HEIGHT; row++) {
            for (int col = 0; col < WIDTH; col++) {
                boolean edge = row == 0 || col == 0 || row == HEIGHT - 1 || col == WIDTH - 1;
                editor.tiles[row][col] = edge ? '#' : '.';
            }
        }
        editor.tiles[1][1] = 'P';
        return editor;
    }

    /**
     * Opens an existing layout for editing. It need not be valid yet, but it must be
     * 14 × 10 and use only legend symbols, so every tile can be shown and changed.
     */
    public static MapEditor of(List<String> rows) {
        Objects.requireNonNull(rows, "rows");
        List<String> lines = new ArrayList<>(rows);
        if (!lines.isEmpty() && lines.get(0).startsWith("﻿")) {
            lines.set(0, lines.get(0).substring(1));
        }
        while (!lines.isEmpty() && lines.get(lines.size() - 1).isEmpty()) {
            lines.remove(lines.size() - 1); // a final newline is not a row
        }
        if (lines.size() != HEIGHT || lines.stream().anyMatch(line -> line == null || line.length() != WIDTH)) {
            throw new InvalidMapException(MapRule.SIZE, "the Map Maker edits " + WIDTH + " x " + HEIGHT + " maps");
        }
        MapEditor editor = new MapEditor();
        for (int row = 0; row < HEIGHT; row++) {
            for (int col = 0; col < WIDTH; col++) {
                char symbol = lines.get(row).charAt(col);
                if (PALETTE.indexOf(symbol) < 0) {
                    throw new InvalidMapException(MapRule.FORMAT, "row " + (row + 1) + ", column " + (col + 1)
                            + ": unknown character '" + symbol + "'");
                }
                editor.tiles[row][col] = symbol;
            }
        }
        return editor;
    }

    /** Opens {@code file} if it exists, otherwise starts from {@link #blank()}. */
    public static MapEditor open(Path file) {
        Objects.requireNonNull(file, "file");
        if (!Files.exists(file)) {
            return blank();
        }
        try {
            return of(Files.readAllLines(file, StandardCharsets.UTF_8));
        } catch (IOException ex) {
            throw new InvalidMapException("Cannot read map '" + file + "': " + ex.getMessage(), ex);
        }
    }

    public List<String> rows() {
        List<String> rows = new ArrayList<>(HEIGHT);
        for (char[] row : tiles) {
            rows.add(new String(row));
        }
        return List.copyOf(rows);
    }

    public char at(Position position) {
        return tiles[position.row()][position.col()];
    }

    public Position cursor() {
        return cursor;
    }

    /** Moves the cursor one tile; it stays on the map. */
    public void move(Direction direction) {
        Position next = cursor.translate(direction);
        if (next.col() >= 0 && next.col() < WIDTH && next.row() >= 0 && next.row() < HEIGHT) {
            cursor = next;
        }
    }

    /**
     * Puts {@code symbol} under the cursor. The map has one player spawn, so placing {@code P}
     * moves it, and overwriting the spawn is refused.
     */
    public void place(char symbol) {
        place(cursor, symbol);
    }

    /** Paints a selected tile using the same rules as the keyboard editor. */
    public void place(Position position, char symbol) {
        if (PALETTE.indexOf(symbol) < 0) {
            throw new IllegalArgumentException("Not a map symbol: '" + symbol + "'");
        }
        if (at(position) == 'P' && symbol != 'P') {
            throw new IllegalArgumentException("Place P somewhere else first to move the player spawn");
        }
        if (symbol == 'P') {
            for (char[] row : tiles) {
                for (int col = 0; col < WIDTH; col++) {
                    if (row[col] == 'P') {
                        row[col] = '.';
                    }
                }
            }
        }
        tiles[position.row()][position.col()] = symbol;
    }

    /** How many tiles hold {@code symbol}, for the status line. */
    public int count(char symbol) {
        int count = 0;
        for (char[] row : tiles) {
            for (char c : row) {
                if (c == symbol) {
                    count++;
                }
            }
        }
        return count;
    }

    /** The first rule the layout breaks, or empty when the game would accept it (F00.3). */
    public Optional<InvalidMapException> problem() {
        try {
            validator.validate(rows());
            return Optional.empty();
        } catch (InvalidMapException ex) {
            return Optional.of(ex);
        }
    }

    /**
     * Writes the layout to {@code file} as UTF-8, one row per line, only if it is valid.
     * An invalid layout is refused with the rule named, and the file is left as it was.
     */
    public void save(Path file) {
        Objects.requireNonNull(file, "file");
        Optional<InvalidMapException> problem = problem();
        if (problem.isPresent()) {
            throw new InvalidMapException("Not saved: " + problem.get().getMessage(), problem.get());
        }
        try {
            Path target = file.toAbsolutePath();
            Path parent = target.getParent();
            if (parent == null) {
                throw new IOException("Expected a map filename");
            }
            Files.createDirectories(parent);
            Path draft = Files.createTempFile(parent, ".map-maker-", ".tmp");
            try {
                Files.writeString(draft, String.join("\n", rows()) + "\n", StandardCharsets.UTF_8);
                try {
                    Files.move(draft, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException ex) {
                    Files.move(draft, target, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(draft);
            }
        } catch (IOException ex) {
            throw new InvalidMapException("Cannot save map '" + file + "': " + ex.getMessage(), ex);
        }
    }
}
