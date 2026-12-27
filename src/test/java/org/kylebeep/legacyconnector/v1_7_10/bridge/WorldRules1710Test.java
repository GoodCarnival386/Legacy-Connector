package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class WorldRules1710Test {
    /** Named like the mark Mixin leaves on a method it merged. */
    @Retention(RetentionPolicy.RUNTIME)
    @interface MixinMerged {}

    static class Rules {
        @MixinMerged
        public boolean snows(int x) {
            return true;
        }

        public boolean freezes(int x) {
            return true;
        }
    }

    @Test
    void onlyAMergedMethodIsReplaced() {
        assertTrue(WorldRules1710.replaced(Rules.class, "snows", int.class));
        assertFalse(WorldRules1710.replaced(Rules.class, "freezes", int.class));
        assertFalse(WorldRules1710.replaced(Rules.class, "absent"));
    }

    @Test
    void withoutSuchAModTheGameDecides() {
        assertNull(WorldRules1710.forms(null, BlockPos.ZERO, true));
        assertNull(WorldRules1710.fallsAsSnow(null, BlockPos.ZERO));
        assertNull(WorldRules1710.rains(null, BlockPos.ZERO));
    }
}
