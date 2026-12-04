package nangorblast.engine;

import java.util.List;
import nangorblast.core.EnemyDefeated;
import nangorblast.core.EventBus;
import nangorblast.core.PlayerDamaged;
import nangorblast.model.GameWorld;
import nangorblast.model.Hostile;
import nangorblast.view.WorldSnapshot.RoundStats;

public final class RunStats {
    private final int hostileTotal;
    private int defeated;
    private int livesLost;

    private RunStats(int hostileTotal) {
        this.hostileTotal = hostileTotal;
    }

    public static RunStats listenTo(GameWorld world) {
        int total = (int) world.entities().stream().filter(Hostile.class::isInstance).count();
        RunStats stats = new RunStats(total);
        EventBus bus = world.bus();
        bus.subscribe(EnemyDefeated.class, event -> stats.defeated++);
        bus.subscribe(PlayerDamaged.class, event -> stats.livesLost++);
        return stats;
    }

    public List<String> lines(GameWorld world) {
        int secondsLeft = (int) Math.ceil(world.timeLeft());
        return List.of(
            "Defeated " + defeated + " of " + hostileTotal,
            "Lives lost " + livesLost + "   Time left " + secondsLeft + " s");
    }

    public RoundStats snapshot() {
        return new RoundStats(defeated, hostileTotal, livesLost);
    }
}
