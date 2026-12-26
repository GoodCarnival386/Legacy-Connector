package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityChest;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntitySign;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** {@code World.setTileEntity} on a block with the game's own block entity: it takes over what the tile holds (#310). */
class CarriedTile1122Test {
    private static RegistryAccess registries;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
        registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    private static ChestBlockEntity chest(int x) {
        return new ChestBlockEntity(new BlockPos(x, 64, 0), Blocks.CHEST.defaultBlockState());
    }

    @Test
    void aCarriedChestKeepsItsContents() {
        ChestBlockEntity from = chest(0), to = chest(1);
        from.setItem(5, new ItemStack(Items.DIAMOND, 7));
        assertTrue(TileViews1122.fill(null, to, TileViews1122.view(null, from), registries));
        assertEquals(7, to.getItem(5).getCount());
    }

    @Test
    void aTileAModMadeFillsTheBlock() {
        TileEntityChest own = new TileEntityChest();
        own.setInventorySlotContents(2, Stacks1122.fromModern(new ItemStack(Items.BREAD, 4)));
        ChestBlockEntity to = chest(2);
        assertTrue(TileViews1122.fill(null, to, own, registries));
        assertEquals(4, to.getItem(2).getCount());
        assertFalse(TileViews1122.fill(null, to, new TileEntitySign(), registries));
        assertEquals(4, to.getItem(2).getCount());
    }
}
