package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class ExplosionDropsTest {
    @Test
    void eachListenerSeesWhatTheOneBeforeLeft() {
        var seen = new ArrayList<Integer>();
        ExplosionDrops.add((level, pos, state, drops) -> {
            seen.add(drops.size());
            return List.of();
        });
        ExplosionDrops.add((level, pos, state, drops) -> {
            seen.add(drops.size());
            return drops;
        });
        var out = ExplosionDrops.through(null, BlockPos.ZERO, null, java.util.Arrays.asList(null, null));
        assertEquals(List.of(2, 0), seen);
        assertEquals(List.of(), out);
    }
}
