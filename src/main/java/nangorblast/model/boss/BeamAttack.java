package nangorblast.model.boss;

import java.util.LinkedHashSet;
import java.util.Set;
import nangorblast.core.Direction;
import nangorblast.core.Position;
import nangorblast.model.GameWorld;

public final class BeamAttack implements AttackPattern {
    @Override
    public String name() {
        return "Beam Attack";
    }

    @Override 
    public boolean isUsable(Boss boss, GameWorld world, BossPhase phase) {
        return true;
    }

    @Override
    public Set<Position> tiles(Boss boss, GameWorld world, BossPhase phase) {
        Position player = world.closestLivingPlayer(boss.position()).position();
        boolean horizontal = boss.facing() == Direction.LEFT || boss.facing() == Direction.RIGHT;
        Direction one = horizontal ? Direction.LEFT : Direction.UP;
        Direction two = horizontal ? Direction.RIGHT : Direction.DOWN;
        int line = horizontal ? player.row() : player.col();
        int lineLimit = horizontal ? world.height() : world.width();
        int adjacentOffset = line + 1 < lineLimit ? 1 : -1;
        int lineCount = phase == BossPhase.PHASE_TWO ? 2 : 1;
        Set<Position> tiles = new LinkedHashSet<>();
        for (int index = 0; index < lineCount; index++) {
            int offset = index * adjacentOffset;
            Position origin = horizontal
                    ? new Position(boss.position().col(), player.row() + offset)
                    : new Position(player.col() + offset, boss.position().row());

            if (!world.inBounds(origin) || AttackTiles.isBlock(world, origin)) {
                continue;
            }

            tiles.add(origin);
            tiles.addAll(AttackTiles.ray(world, origin, one, Integer.MAX_VALUE));
            tiles.addAll(AttackTiles.ray(world, origin, two, Integer.MAX_VALUE));
        }
        return tiles;
    }

    @Override 
    public double duration(BossPhase phase) {
        return 1.0;
    }

    @Override 
    public boolean grantsVulnerability() {
        return false;
    }
}