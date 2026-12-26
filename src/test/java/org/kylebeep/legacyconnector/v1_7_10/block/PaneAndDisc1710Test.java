package org.kylebeep.legacyconnector.v1_7_10.block;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.block.BlockJukebox;
import legacyconnector.v1_7_10.net.minecraft.block.BlockStainedGlassPane;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemCloth;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.BareKinds1710;
import testmod1710.GridWorld1710;
import testmod1710.Sensors1710;

/** A mod's pane, jukebox and dirt answer as 1.7.10's classes did (read from their bytecode). */
class PaneAndDisc1710Test {
    private GridWorld1710 world;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @BeforeEach
    void grid() throws Exception {
        world = Allocated.of(GridWorld1710.class).reset();
    }

    @Test
    void aPanesItemHasTheColourOfItsDamage() {
        var pane = new BareKinds1710.Pane();
        var item = new ItemCloth(pane);
        var faces = BlockStainedGlassPane.field_150106_a.clone();
        try {
            for (int dye = 0; dye < 16; dye++) BlockStainedGlassPane.field_150106_a[dye] = new Sensors1710.Named("dye" + dye);
            assertEquals("dye15", ((Sensors1710.Named) item.getIconFromDamage(0)).name(), "damage 0 is white, the last dye");
            assertEquals("dye0", ((Sensors1710.Named) item.getIconFromDamage(15)).name(), "damage 15 is black, the first dye");
            assertEquals("dye15", ((Sensors1710.Named) pane.getIcon(2, 0)).name(), "the block in the world has the same colour");
        } finally {
            System.arraycopy(faces, 0, BlockStainedGlassPane.field_150106_a, 0, 16);
        }
    }

    @Test
    void aComparatorReadsTheDisc() {
        var box = new BareKinds1710.Jukebox();
        var tile = new BlockJukebox.TileEntityJukebox();
        world.setBlock(0, 64, 0, box, 0, 3);
        world.setTileEntity(0, 64, 0, tile);
        assertEquals(0, box.getComparatorInputOverride(world, 0, 64, 0, 0));
        tile.func_145857_a(new ItemStack(Items.record_13));
        assertEquals(1, box.getComparatorInputOverride(world, 0, 64, 0, 0));
        tile.func_145857_a(new ItemStack(Items.record_cat));
        assertEquals(2, box.getComparatorInputOverride(world, 0, 64, 0, 0));
    }

    @Test
    void coarseDirtIsPickedAsDirt() {
        var dirt = new BareKinds1710.Dirt();
        for (int meta = 0; meta < 3; meta++) {
            world.setBlock(0, 64, 0, dirt, meta, 3);
            assertEquals(meta == 1 ? 0 : meta, dirt.getDamageValue(world, 0, 64, 0));
        }
    }
}
