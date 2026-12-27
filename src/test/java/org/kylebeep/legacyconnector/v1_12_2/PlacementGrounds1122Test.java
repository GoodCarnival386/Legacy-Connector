package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The full blocks of its own mod the placement self test offers an item that no ordinary ground took. */
class PlacementGrounds1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static List<BlockState> grounds(String namespace, int max) {
        return PlacementSelfTest1122.grounds(namespace, Blocks.DIRT, EmptyBlockGetter.INSTANCE, max);
    }

    @Test
    void onlyFullBlocksOfThatModWithoutTheItemsOwn() {
        var found = grounds("minecraft", Integer.MAX_VALUE);
        assertTrue(found.contains(Blocks.STONE.defaultBlockState()));
        assertFalse(found.contains(Blocks.DIRT.defaultBlockState()), "the item's own block");
        assertFalse(found.contains(Blocks.AIR.defaultBlockState()));
        assertFalse(found.contains(Blocks.POPPY.defaultBlockState()), "a small shape");
        assertTrue(found.contains(Blocks.POWDER_SNOW.defaultBlockState()), "a whole block without a collision box");
        assertFalse(found.contains(Blocks.OAK_FENCE.defaultBlockState()), "not a full block");
        assertFalse(found.contains(Blocks.FURNACE.defaultBlockState()), "a block entity");
        assertEquals(List.of(), grounds("no_such_mod", Integer.MAX_VALUE));
    }

    @Test
    void everyStateIsOfferedTheDefaultOnesFirst() {
        var found = grounds("minecraft", Integer.MAX_VALUE);
        var turned = Blocks.OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, net.minecraft.core.Direction.Axis.X);
        assertTrue(found.contains(turned));
        int firstOther = 0;
        while (found.get(firstOther) == found.get(firstOther).getBlock().defaultBlockState()) firstOther++;
        for (BlockState s : found.subList(firstOther, found.size())) assertFalse(s == s.getBlock().defaultBlockState(), s.toString());
        assertEquals(found.subList(0, 5), grounds("minecraft", 5));
    }
}
