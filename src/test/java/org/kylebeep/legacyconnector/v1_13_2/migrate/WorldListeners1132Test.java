package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.Test;

/** A level tells the listeners a 1.13.2 mod added, also when one removes itself meanwhile; a level without the 1.13.2 mixin tells nobody. */
class WorldListeners1132Test {
    private static final class FakeLevel implements WorldListeners1132.OfLevel {
        final List<WorldListener1132> listeners = new CopyOnWriteArrayList<>();

        @Override
        public List<WorldListener1132> legacyconnector$listeners() {
            return listeners;
        }
    }

    private static WorldListener1132 noting(List<String> heard, String name, Runnable then) {
        return new WorldListener1132() {
            @Override
            public void levelEvent(Player player, int type, BlockPos pos, int data) {
                heard.add(name + type);
                then.run();
            }
        };
    }

    @Test
    void everyListenerHearsAnEventOnce() {
        var level = new FakeLevel();
        var heard = new ArrayList<String>();
        var once = new WorldListener1132[1];
        once[0] = noting(heard, "a", () -> level.listeners.remove(once[0]));
        level.listeners.add(once[0]);
        level.listeners.add(noting(heard, "b", () -> {}));
        for (int type : new int[] {1, 2}) WorldListeners1132.tell(level, l -> l.levelEvent(null, type, BlockPos.ZERO, 0));
        assertEquals(List.of("a1", "b1", "b2"), heard);
        // what a listener does not implement is no error
        WorldListeners1132.tell(level, l -> l.destroyBlockProgress(1, BlockPos.ZERO, 2));
        WorldListeners1132.tell(new Object(), l -> l.levelEvent(null, 3, BlockPos.ZERO, 0));
        assertEquals(3, heard.size());
    }
}
