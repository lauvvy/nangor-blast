package nangorblast.app;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import nangorblast.core.GameState;
import nangorblast.engine.GameFlow;
import nangorblast.engine.GameFlow.Outcome;
import nangorblast.engine.GameLoop;
import nangorblast.engine.LifeSystem;
import nangorblast.input.Command;
import nangorblast.input.KeyBindings;
import nangorblast.model.GameWorld;
import nangorblast.view.WorldSnapshot;

/** Runs one engine worker at a time and handles session outcomes on the window thread. */
final class DesktopSession implements AutoCloseable {

    private static final double RESPAWN_PROTECTION_SECONDS = 2.5;
    private final KeyBindings bindings;
    private final IntFunction<GameWorld> worlds;
    private final LinkedBlockingQueue<Command> commands = new LinkedBlockingQueue<>();
    private final AtomicReference<Outcome> pending = new AtomicReference<>();
    private GameLoop loop;
    private Thread worker;
    private Supplier<GameWorld> editedArena;
    private int activePlayers = 1;

    DesktopSession(KeyBindings bindings, IntFunction<GameWorld> worlds) {
        this.bindings = Objects.requireNonNull(bindings);
        this.worlds = Objects.requireNonNull(worlds);
    }

    void start() {
        startWorld(Outcome.MENU);
    }

    void submit(Command command) {
        commands.add(command);
    }

    void startGame(int players) {
        if (!inLobby()) {
            return;
        }
        // Validate Red Mountain before closing the lobby's current session.
        GameWorld next = worlds.apply(players);
        close();
        if (!Thread.currentThread().isInterrupted()) {
            editedArena = null;
            activePlayers = players;
            startWorld(next, Outcome.RESTART);
        }
    }

    void startEditedArena(String name, List<String> rows) {
        if (!inLobby()) {
            return;
        }
        List<String> layout = List.copyOf(rows);
        Supplier<GameWorld> reload = () -> RedMountainWorld.preview(name, layout);
        GameWorld next = reload.get();
        close();
        if (!Thread.currentThread().isInterrupted()) {
            editedArena = reload;
            startWorld(next, Outcome.RESTART);
        }
    }

    private boolean inLobby() {
        WorldSnapshot current = worker == null ? null : loop.snapshot();
        return current != null && current.state() == GameState.MENU && current.panel() != null
                && current.panel().title().equals("NANGOR BLAST") && pending.get() == null;
    }

    /** Returns null after the game asks the window to quit. */
    WorldSnapshot nextSnapshot(Runnable resetMovement) {
        Outcome outcome = pending.getAndSet(null);
        if (outcome != null) {
            resetMovement.run();
            close();
            if (outcome == Outcome.QUIT || Thread.currentThread().isInterrupted()) {
                return null;
            }
            startWorld(outcome);
        }
        return worker == null ? null : loop.snapshot();
    }

    private void startWorld(Outcome outcome) {
        if (outcome == Outcome.RESTART && editedArena != null) {
            startWorld(editedArena.get(), outcome);
            return;
        }
        editedArena = null;
        startWorld(worlds.apply(activePlayers), outcome);
    }

    private void startWorld(GameWorld world, Outcome outcome) {
        if (outcome == Outcome.RESTART) {
            world.setState(GameState.PLAYING);
        }
        GameFlow flow = new GameFlow(bindings, pending::set, false);
        loop = GameFactory.newLoop(world, commands, flow, new LifeSystem(RESPAWN_PROTECTION_SECONDS));
        worker = new Thread(loop, "game-loop");
        worker.start();
    }

    @Override
    public void close() {
        if (worker == null) {
            return;
        }
        loop.stop();
        worker.interrupt();
        try {
            worker.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        worker = null;
        commands.clear();
    }
}
