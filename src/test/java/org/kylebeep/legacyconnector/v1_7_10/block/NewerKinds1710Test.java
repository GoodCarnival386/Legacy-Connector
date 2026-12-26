package org.kylebeep.legacyconnector.v1_7_10.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.bridge.BlockBridge;

/** Forge's questions about a block's kind, asked of a block of the game that 1.7.10 had no class for: its tags answer. */
class NewerKinds1710Test {
    private static java.lang.reflect.Method bind;
    private static List<net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block>> before;

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
        bind = net.minecraft.core.Holder.Reference.class.getDeclaredMethod("bindTags", java.util.Collection.class);
        bind.setAccessible(true);
        before = Blocks.SCAFFOLDING.builtInRegistryHolder().tags().toList();
        bind.invoke(Blocks.SCAFFOLDING.builtInRegistryHolder(), List.of(BlockTags.CLIMBABLE));
    }

    @AfterAll
    static void unbind() throws Exception {
        bind.invoke(Blocks.SCAFFOLDING.builtInRegistryHolder(), before);
    }

    private static IBlockAccess holding(net.minecraft.world.level.block.Block block) {
        return (IBlockAccess) java.lang.reflect.Proxy.newProxyInstance(NewerKinds1710Test.class.getClassLoader(), new Class<?>[] {IBlockAccess.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("mcc$modernState")) return block.defaultBlockState();
                    throw new UnsupportedOperationException(method.getName());
                });
    }

    @Test
    void scaffoldingIsClimbedStoneIsNot() {
        Block scaffolding = BlockBridge.legacyBlock(Blocks.SCAFFOLDING.defaultBlockState());
        assertTrue(scaffolding.isLadder(holding(Blocks.SCAFFOLDING), 0, 0, 0, null));
        assertFalse(scaffolding.isWood(holding(Blocks.SCAFFOLDING), 0, 0, 0));
        Block stone = legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone;
        assertFalse(stone.isLadder(holding(Blocks.STONE), 0, 0, 0, null));
    }

    @Test
    void theOldBlocksAnswerAsBefore() {
        assertEquals(1.0F, legacyconnector.v1_7_10.net.minecraft.init.Blocks.bookshelf.getEnchantPowerBonus(null, 0, 0, 0));
        assertEquals(0.0F, legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone.getEnchantPowerBonus(null, 0, 0, 0));
        assertTrue(legacyconnector.v1_7_10.net.minecraft.init.Blocks.iron_block.isBeaconBase(null, 0, 0, 0, 0, 0, 0));
        assertFalse(new Block(legacyconnector.v1_7_10.net.minecraft.block.material.Material.rock) {}.isLadder(null, 0, 0, 0, null));
    }
}
