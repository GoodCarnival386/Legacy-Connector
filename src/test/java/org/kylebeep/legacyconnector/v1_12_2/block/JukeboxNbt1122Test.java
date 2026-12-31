package org.kylebeep.legacyconnector.v1_12_2.block;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.block.BlockJukebox;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.TileViews1122;

/** The game's own jukebox is 1.12.2's TileEntityJukebox to a mod: getRecord and setRecord, and the disc in its tag. */
class JukeboxNbt1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    /** Counts the discs put in: each one starts its song. */
    private static final class Box extends JukeboxBlockEntity {
        private net.minecraft.world.item.ItemStack disc = net.minecraft.world.item.ItemStack.EMPTY;
        int put;

        Box() {
            super(BlockPos.ZERO, Blocks.JUKEBOX.defaultBlockState());
        }

        @Override
        public net.minecraft.world.item.ItemStack getTheItem() {
            return disc;
        }

        @Override
        public void setTheItem(net.minecraft.world.item.ItemStack stack) {
            disc = stack;
            put++;
        }
    }

    private static BlockJukebox.TileEntityJukebox view(Box box) {
        return assertInstanceOf(BlockJukebox.TileEntityJukebox.class, TileViews1122.view(null, box));
    }

    @Test
    void theDiscOfTheGamesJukebox() {
        Box from = new Box(), to = new Box();
        assertTrue(view(from).getRecord().isEmpty());
        assertFalse(view(from).writeToNBT(new NBTTagCompound()).hasKey("RecordItem"));
        view(from).setRecord(new ItemStack(Items.RECORD_CAT));
        assertSame(net.minecraft.world.item.Items.MUSIC_DISC_CAT, from.disc.getItem());
        assertSame(Items.RECORD_CAT, view(from).getRecord().getItem());
        var tag = view(from).writeToNBT(new NBTTagCompound());
        assertEquals("minecraft:jukebox", tag.getString("id"));
        assertTrue(tag.hasKey("RecordItem", 10));
        view(to).readFromNBT(tag);
        view(to).readFromNBT(tag);
        assertSame(net.minecraft.world.item.Items.MUSIC_DISC_CAT, to.disc.getItem());
        assertEquals(1, to.put, "the song does not start again");
        view(to).setRecord(ItemStack.EMPTY);
        assertTrue(to.disc.isEmpty());
    }
}
