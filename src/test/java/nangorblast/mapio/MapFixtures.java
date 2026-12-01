package nangorblast.mapio;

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
