package org.kylebeep.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122;
import testmod1122.Crate1122;

/** 1.12.2's ItemBlock.placeBlockAt: what the stack's BlockEntityTag holds goes into the tile entity that was just placed. */
class PlacedContents1122Test {
    private static final BlockPos AT = new BlockPos(3, 70, 5);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    /** The modern placement's step for a stack with this tag, on a crate that stands there. */
    @SuppressWarnings("unchecked")
    private static boolean place(Crate1122 crate, CompoundTag tag) throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of());
        var world = Allocated.of(Crate1122.Place.class);
        world.crate = crate;
        var worlds = WorldBridge1122.class.getDeclaredField("WORLDS");
        worlds.setAccessible(true);
        ((Map<Level, Object>) worlds.get(null)).put(level, world);
        var item = Allocated.of(Legacy1122BlockItem.class);
        Allocated.set(item, Legacy1122BlockItem.class, "legacy", Allocated.of(legacyconnector.v1_12_2.net.minecraft.item.ItemBlock.class));
        var stack = new ItemStack(Items.STICK);
        if (tag != null) {
            var all = new CompoundTag();
            all.put("BlockEntityTag", tag);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(all));
        }
        return item.updateCustomBlockEntityTag(AT, level, null, stack, Blocks.STONE.defaultBlockState());
    }

    private static CompoundTag apples() {
        var tag = new CompoundTag();
        tag.putInt("Apples", 7);
        tag.putInt("x", 100);
        return tag;
    }

    @Test
    void theContentsGoIntoThePlacedCrate() throws ReflectiveOperationException {
        var crate = new Crate1122();
        assertTrue(place(crate, apples()));
        assertEquals(7, crate.apples);
        assertEquals("nobody", crate.owner, "what the tag does not name stays");
        assertEquals(AT, crate.getPos().mcc$modern(), "it stands where it was placed, not where it was broken");
        assertEquals(1, crate.saves);
    }

    @Test
    void aPlainStackChangesNothing() throws ReflectiveOperationException {
        var crate = new Crate1122();
        crate.apples = 2;
        assertFalse(place(crate, null));
        assertEquals(2, crate.apples);
        assertEquals(0, crate.saves);
        assertFalse(place(null, apples()), "a block without a tile entity");
    }

    @Test
    void onlyAnOperatorFillsALockedOne() throws ReflectiveOperationException {
        var crate = new Crate1122.Locked();
        assertFalse(place(crate, apples()));
        assertEquals(0, crate.apples);
    }
}
