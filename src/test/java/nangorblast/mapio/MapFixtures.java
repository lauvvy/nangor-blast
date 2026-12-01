package nangorblast.mapio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import nangorblast.core.EntityKind;
import nangorblast.core.Position;
import nangorblast.model.Entity;
import nangorblast.model.boss.Hades;
import nangorblast.model.enemy.NormalEnemy;
import nangorblast.model.enemy.PatrolBehavior;
import nangorblast.model.map.Tile;

/** Production actors and a dormant terrain fixture until M-03 supplies LavaTile. */
final class MapFixtures {

    private MapFixtures() {
    }

    static EntityFactory factory(double playerSpeed) {
        return new EntityFactory(playerSpeed, MapFixtures::enemy, Hades::new, TestLava::new);
    }

    static NormalEnemy enemy(Position position) {
        return new NormalEnemy(position, new PatrolBehavior(List.of(position)));
    }

    /** Adds the required spawns missing from the first row of an otherwise open layout. */
    static List<String> openLayout(String firstRow) {
        List<String> rows = new ArrayList<>(Collections.nCopies(10, ".".repeat(14)));
        rows.set(0, firstRow + ".".repeat(14 - firstRow.length()));
        char[] enemies = rows.get(2).toCharArray();
        int missingEnemies = 5 - (int) firstRow.chars().filter(symbol -> symbol == 'E').count();
        for (int i = 0; i < missingEnemies; i++) {
            enemies[2 + 2 * i] = 'E';
        }
        rows.set(2, new String(enemies));
        char[] objectives = rows.get(4).toCharArray();
        if (!firstRow.contains("B")) {
            objectives[10] = 'B';
        }
        if (!firstRow.contains("X")) {
            objectives[12] = 'X';
        }
        rows.set(4, new String(objectives));
        return rows;
    }

    static class TestEntity extends Entity {
        private final EntityKind kind;

        TestEntity(Position position, EntityKind kind) {
            super(position);
            this.kind = kind;
        }

        @Override
        public EntityKind kind() {
            return kind;
        }
    }

    static final class TestLava extends Tile {
        TestLava(Position position) {
            super(position);
        }

        @Override
        public EntityKind kind() {
            return EntityKind.LAVA_DORMANT;
        }
    }
}
