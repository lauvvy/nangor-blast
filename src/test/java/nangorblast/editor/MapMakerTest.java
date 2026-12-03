package nangorblast.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import nangorblast.core.InvalidMapException;
import nangorblast.core.MapRule;
import nangorblast.core.Position;
import org.jline.terminal.Size;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** X-03: the Map Maker model, its keys, and the terminal loop. */
class MapMakerTest {

    private static final Path RED_MOUNTAIN = Path.of("config", "maps", "red-mountain.txt");

    @TempDir
    Path temporary;

    /** Moves the cursor to {@code (col, row)} with arrow keys, as a player would. */
    private static void goTo(MapMakerSession session, int col, int row) {
        while (session.editor().cursor().col() < col) {
            session.handle("RIGHT");
        }
        while (session.editor().cursor().col() > col) {
            session.handle("LEFT");
        }
        while (session.editor().cursor().row() < row) {
            session.handle("DOWN");
        }
        while (session.editor().cursor().row() > row) {
            session.handle("UP");
        }
    }

    private static void put(MapMakerSession session, int col, int row, String key) {
        goTo(session, col, row);
        session.handle(key);
    }

    /** Builds a valid map from the blank start with keys only. */
    private static void drawValidMap(MapMakerSession session) {
        for (int i = 0; i < 5; i++) {
            put(session, 3 + 2 * i, 3, "E");
        }
        put(session, 10, 6, "B");
        put(session, 12, 8, "X");
        put(session, 5, 6, "D");
        put(session, 7, 6, "H");
        put(session, 2, 5, "+");
        put(session, 3, 5, "r");
    }

    @Test
    void aBlankMapHasWallsOnePlayerAndIsNotYetValid() {
        MapEditor editor = MapEditor.blank();
        List<String> rows = editor.rows();
        assertEquals(10, rows.size());
        assertTrue(rows.stream().allMatch(row -> row.length() == 14));
        assertEquals("#".repeat(14), rows.get(0));
        assertEquals("#".repeat(14), rows.get(9));
        assertEquals(1, editor.count('P'));
        assertEquals('P', editor.at(new Position(1, 1)));
        assertEquals(MapRule.COUNTS, editor.problem().orElseThrow().rule());
    }

    @Test
    void theShippedRedMountainOpensValidAndUnchanged() throws Exception {
        MapEditor editor = MapEditor.open(RED_MOUNTAIN);
        assertTrue(editor.problem().isEmpty());
        assertEquals(Files.readAllLines(RED_MOUNTAIN), editor.rows());
    }

    @Test
    void keysBuildAValidMapThatIsSavedAsTheGameReadsIt() throws Exception {
        Path file = temporary.resolve("maps").resolve("mine.txt");
        MapMakerSession session = new MapMakerSession(MapEditor.open(file), file);
        drawValidMap(session);

        session.handle("TAB");
        assertTrue(session.message().startsWith("Valid"), session.message());
        session.handle("ENTER");
        assertTrue(session.isSaved(), session.message());
        assertTrue(session.message().contains("Saved"), session.message());

        List<String> written = Files.readAllLines(file, StandardCharsets.UTF_8);
        assertEquals(session.editor().rows(), written);
        assertTrue(Files.readString(file).endsWith("\n"));
        assertEquals(MapEditor.open(file).rows(), written, "it opens again as saved");
    }

    @Test
    void anInvalidMapIsNotSavedAndTheRuleIsNamed() throws Exception {
        Path file = temporary.resolve("bad.txt");
        MapMakerSession session = new MapMakerSession(MapEditor.blank(), file);
        session.handle("ENTER");
        assertFalse(session.isSaved());
        assertTrue(session.message().contains("COUNTS"), session.message());
        assertFalse(Files.exists(file));

        Files.writeString(file, "keep me");
        session.handle("ENTER");
        assertEquals("keep me", Files.readString(file), "an existing file is left as it was");

        InvalidMapException error = assertThrows(InvalidMapException.class,
                () -> MapEditor.blank().save(temporary.resolve("x.txt")));
        assertEquals(MapRule.COUNTS, error.getCause() instanceof InvalidMapException cause ? cause.rule() : null);
    }

    @Test
    void walledOffExitIsRefusedAsUnreachable() {
        MapMakerSession session = new MapMakerSession(MapEditor.blank(), temporary.resolve("walled.txt"));
        drawValidMap(session);
        put(session, 11, 8, "#");
        put(session, 12, 7, "#");
        session.handle("TAB");
        assertTrue(session.message().contains("REACHABLE"), session.message());
    }

    @Test
    void placingPMovesTheSpawnAndTheSpawnCannotBeOverwritten() {
        MapMakerSession session = new MapMakerSession(MapEditor.blank(), temporary.resolve("p.txt"));
        session.handle("D"); // the cursor starts on P
        assertEquals('P', session.editor().at(new Position(1, 1)));
        assertTrue(session.message().contains("player spawn"), session.message());

        put(session, 4, 4, "P");
        assertEquals(1, session.editor().count('P'));
        assertEquals('P', session.editor().at(new Position(4, 4)));
        assertEquals('.', session.editor().at(new Position(1, 1)));

        goTo(session, 1, 1);
        session.handle("D");
        assertEquals('D', session.editor().at(new Position(1, 1)));
        session.handle("SPACE");
        assertEquals('.', session.editor().at(new Position(1, 1)));
    }

    @Test
    void lettersKeepTheirCaseAndUnknownKeysChangeNothing() {
        MapMakerSession session = new MapMakerSession(MapEditor.blank(), temporary.resolve("case.txt"));
        put(session, 2, 2, "d");
        assertEquals('.', session.editor().at(new Position(2, 2)), "d is not a map symbol");
        assertTrue(session.message().startsWith("Unknown key"));
        session.handle("R");
        assertEquals('R', session.editor().at(new Position(2, 2)), "R is a Reinforced Block");
        session.handle("r");
        assertEquals('r', session.editor().at(new Position(2, 2)), "r is a Remote Detonator");
    }

    @Test
    void theCursorStaysOnTheMap() {
        MapEditor editor = MapEditor.blank();
        for (int i = 0; i < 30; i++) {
            editor.move(nangorblast.core.Direction.UP);
            editor.move(nangorblast.core.Direction.LEFT);
        }
        assertEquals(new Position(0, 0), editor.cursor());
        for (int i = 0; i < 30; i++) {
            editor.move(nangorblast.core.Direction.DOWN);
            editor.move(nangorblast.core.Direction.RIGHT);
        }
        assertEquals(new Position(13, 9), editor.cursor());
    }

    @Test
    void openingRejectsWrongSizesAndUnknownSymbolsButAcceptsBomAndFinalNewline() throws Exception {
        assertEquals(MapRule.SIZE, assertThrows(InvalidMapException.class,
                () -> MapEditor.of(List.of("P.."))).rule());
        List<String> rows = new java.util.ArrayList<>(Files.readAllLines(RED_MOUNTAIN));
        rows.set(2, "?" + rows.get(2).substring(1));
        assertEquals(MapRule.FORMAT, assertThrows(InvalidMapException.class, () -> MapEditor.of(rows)).rule());

        Path file = temporary.resolve("bom.txt");
        Files.writeString(file, "﻿" + Files.readString(RED_MOUNTAIN) + "\n", StandardCharsets.UTF_8);
        assertEquals(Files.readAllLines(RED_MOUNTAIN), MapEditor.open(file).rows());
        assertEquals(MapEditor.blank().rows(), MapEditor.open(temporary.resolve("new.txt")).rows());
    }

    @Test
    void qAndEscapeLeave() {
        MapMakerSession q = new MapMakerSession(MapEditor.blank(), temporary.resolve("q.txt"));
        q.handle("Q");
        assertTrue(q.isFinished());
        MapMakerSession esc = new MapMakerSession(MapEditor.blank(), temporary.resolve("esc.txt"));
        esc.handle("ESCAPE");
        assertTrue(esc.isFinished());
    }

    @Test
    void theScreenShowsTheGridCursorCountsAndLegend() {
        MapMakerSession session = new MapMakerSession(MapEditor.blank(), temporary.resolve("s.txt"));
        List<String> screen = session.screen();
        assertTrue(screen.get(0).contains("Map Maker"));
        assertTrue(screen.get(3).contains("[P]"), screen.get(3));
        assertTrue(screen.stream().anyMatch(line -> line.startsWith("P 1/1   E 0/5   B 0/1   X 0/1")));
        assertTrue(screen.stream().anyMatch(line -> line.contains("r remote detonator")));
    }

    @Test
    void theTerminalLoopReadsCaseSensitiveKeysAndArrowsAndSaves() throws Exception {
        Path file = temporary.resolve("typed.txt");
        Files.write(file, Files.readAllLines(RED_MOUNTAIN));
        PipedOutputStream keyboard = new PipedOutputStream();
        ByteArrayOutputStream screen = new ByteArrayOutputStream();
        try (Terminal terminal = TerminalBuilder.builder().system(false).type("xterm-256color")
                .streams(new PipedInputStream(keyboard), screen).build()) {
            terminal.setSize(new Size(100, 30));
            MapMakerSession session = new MapMakerSession(MapEditor.open(file), file);
            CompletableFuture<Void> editing = CompletableFuture.runAsync(() -> {
                try {
                    MapMaker.edit(terminal, session);
                } catch (java.io.IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            });
            // Cursor starts at (1,1) on P. Right twice to (3,1), place a power-up, save, quit.
            keyboard.write("\033[C\033[Cs\rQ".getBytes(StandardCharsets.US_ASCII));
            keyboard.flush();
            editing.get(5, TimeUnit.SECONDS);
            assertTrue(session.isSaved(), session.message());
        }
        assertEquals('s', Files.readAllLines(file).get(1).charAt(3));
        String drawn = screen.toString(StandardCharsets.UTF_8);
        assertTrue(drawn.contains("Map Maker"));
        assertTrue(drawn.contains("\033[?1049l"), "the terminal was given back");
    }
}
