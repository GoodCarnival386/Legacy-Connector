package org.kylebeep.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Map;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A material a mod gave one state answers for that state alone. */
class StateSolidTest {
    @SuppressWarnings("unchecked")
    @Test
    void solidIsTheStatesOwn() throws Exception {
        GameForTests.boot();
        var states = Materials1192.class.getDeclaredField("SET_ON_STATE");
        states.setAccessible(true);
        var set = (Map<BlockBehaviour.BlockStateBase, LegacyMaterial1192>) states.get(null);
        var stone = Blocks.STONE.defaultBlockState();
        set.put(stone, LegacyMaterial1192.PLANT);
        try {
            assertEquals(false, Materials1192.setSolid(stone));
            assertNull(Materials1192.setSolid(Blocks.DIRT.defaultBlockState()));
        } finally {
            set.remove(stone);
        }
    }
}
