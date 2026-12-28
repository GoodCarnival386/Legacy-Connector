package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** The classes and the call whose absence kept a 1.13.2 mod from registering any item. */
class MissingItems1132Test {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    @Test
    void aColourByItsName() {
        for (DyeColor c : DyeColor.values()) assertEquals(c, Items1132.dyeByName(c.getName()));
        assertEquals(DyeColor.WHITE, Items1132.dyeByName("no colour"));
    }

    @Test
    void theBlockAnswersNoDrop() throws Exception {
        NoDropsBlock1132 block = Allocated.of(NoDropsBlock1132.class);
        BlockState state = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
        assertEquals(Items.AIR, Blocks1132.dropItem(block, state, null, null, 0));
        assertTrue(Block.class.isAssignableFrom(NoDropsBlock1132.class));
    }

    /** 1.14 moved the methods of the dyeable armour class to an interface; the class itself has to stay a class, for mods extend it. */
    @Test
    void dyeableArmourStaysAClass() throws Exception {
        List<String> pairs = Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/1.13.2/class-pairs-hand.tsv"));
        assertTrue(pairs.contains("net/minecraft/item/ItemArmorDyeable\tnet/minecraft/item/DyeableArmorItem"));
    }
}
