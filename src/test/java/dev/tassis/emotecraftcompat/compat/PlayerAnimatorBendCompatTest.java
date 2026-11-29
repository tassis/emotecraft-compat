package dev.tassis.emotecraftcompat.compat;

import io.github.kosmx.bendylib.ICuboidBuilder;
import io.github.kosmx.bendylib.MutableCuboid;
import io.github.kosmx.bendylib.impl.ICuboid;
import net.minecraft.core.Direction;
import net.minecraft.util.Tuple;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PlayerAnimatorBendCompatTest {
    @Test
    void assignsBendDirectionsToPlayerOuterLayers() {
        assertEquals(Direction.DOWN, PlayerAnimatorBendCompat.bendDirection("jacket"));
        assertEquals(Direction.UP, PlayerAnimatorBendCompat.bendDirection("rightSleeve"));
        assertEquals(Direction.UP, PlayerAnimatorBendCompat.bendDirection("leftSleeve"));
        assertEquals(Direction.UP, PlayerAnimatorBendCompat.bendDirection("rightPants"));
        assertEquals(Direction.UP, PlayerAnimatorBendCompat.bendDirection("leftPants"));
    }

    @Test
    void resetsOnlyArmorBendsThatWereNotCopiedFromTheSource() {
        TestMutableCuboid source = new TestMutableCuboid("bend");
        TestMutableCuboid target = new TestMutableCuboid("bend");

        PlayerAnimatorBendCompat.resetUncopiedBend(source, target);
        assertEquals("bend", target.activeId);

        source.activeId = null;
        PlayerAnimatorBendCompat.resetUncopiedBend(source, target);
        assertNull(target.activeId);

        target.activeId = "other_mod";
        PlayerAnimatorBendCompat.resetUncopiedBend(source, target);
        assertEquals("other_mod", target.activeId);
    }

    private static final class TestMutableCuboid implements MutableCuboid {
        private String activeId;

        private TestMutableCuboid(String activeId) {
            this.activeId = activeId;
        }

        @Override
        public boolean registerMutator(String id, ICuboidBuilder<ICuboid> builder) {
            return false;
        }

        @Override
        public boolean unregisterMutator(String id) {
            return false;
        }

        @Override
        public Tuple<String, ICuboid> getActiveMutator() {
            return activeId == null ? null : new Tuple<>(activeId, null);
        }

        @Override
        public boolean hasMutator(String id) {
            return false;
        }

        @Override
        public ICuboidBuilder<ICuboid> getCuboidBuilder(String id) {
            return null;
        }

        @Override
        public ICuboid getMutator(String id) {
            return null;
        }

        @Override
        public ICuboid getAndActivateMutator(String id) {
            activeId = id;
            return null;
        }

        @Override
        public void copyStateFrom(MutableCuboid source) {
        }
    }
}
