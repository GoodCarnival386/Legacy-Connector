package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.player.InventoryPlayer;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerFurnace;
import legacyconnector.v1_12_2.net.minecraft.inventory.InventoryBasic;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTUtil;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.data.TestComponents;
import org.kylebeep.legacyconnector.v1_7_10.bridge.BiomeAmounts1710;

/** Small answers of the game's own 1.12.2 classes that ask another one of its methods. */
class ForgeAnswers1122Test {
    @BeforeAll
    static void boot() throws Exception {
        GameForTests.living();
        TestComponents.bindLegacyMeta();
    }

    public static class ByState extends Block {
        public ByState() {
            super(Material.ROCK);
        }

        @Override
        public boolean hasTileEntity(IBlockState state) {
            return true;
        }
    }

    public static class HandsOn extends Block {
        public HandsOn() {
            super(Material.ROCK);
        }

        @Override
        public boolean hasTileEntity(IBlockState state) {
            return super.hasTileEntity(state);
        }
    }

    @Test
    void theFormWithoutAStateAsksForTheDefaultOne() {
        assertTrue(new ByState().hasTileEntity());
        assertFalse(new HandsOn().hasTileEntity());
        assertTrue(Blocks.CHEST.hasTileEntity());
        assertFalse(Blocks.STONE.hasTileEntity());
    }

    /** A profile without an id carries one of zeros today, where it had none. */
    @Test
    void anOwnerWithoutAnIdIsWrittenWithoutOne() {
        var named = NBTUtil.writeGameProfile(new NBTTagCompound(), new GameProfile(new UUID(0, 0), "Ann"));
        assertEquals("Ann", named.getString("Name"));
        assertFalse(named.hasKey("Id"));
        assertEquals(new UUID(5, 6).toString(), NBTUtil.writeGameProfile(new NBTTagCompound(), new GameProfile(new UUID(5, 6), "Ann")).getString("Id"));
    }

    private static ItemStack shiftClicked(ItemStack stack) {
        var player = new InventoryPlayer(null);
        player.setInventorySlotContents(9, stack);
        var furnace = new InventoryBasic("Furnace", false, 3);
        new ContainerFurnace(player, furnace).transferStackInSlot(null, 3);
        return furnace.getStackInSlot(1);
    }

    /** ContainerFurnace asks TileEntityFurnace.isItemFuel, where a coremod's hook answers. */
    @Test
    void aShiftClickAsksWhetherItIsFuel() throws Exception {
        assertSame(Items.COAL, shiftClicked(new ItemStack(Items.COAL)).getItem());
        assertTrue(shiftClicked(new ItemStack(Items.DIAMOND)).isEmpty());
        try (var hooked = BiomeAmounts1710.hook(org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSitesHeads.FUEL_1122,
                org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodFurnaceFuelTest.class.getMethod("isDiamond1122", ItemStack.class),
                "(Lnet/minecraft/item/ItemStack;)Z", org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSites.ANSWERS + "true:1")) {
            assertSame(Items.DIAMOND, shiftClicked(new ItemStack(Items.DIAMOND)).getItem());
        }
    }
}
