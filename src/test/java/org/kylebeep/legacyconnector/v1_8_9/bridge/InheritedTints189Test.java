package org.kylebeep.legacyconnector.v1_8_9.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockGrass;
import legacyconnector.v1_12_2.net.minecraft.block.BlockStem;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemLilyPad;
import legacyconnector.v1_12_2.net.minecraft.item.ItemMonsterPlacer;
import legacyconnector.v1_12_2.net.minecraft.item.ItemPotion;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.client.Colors1122;

/** 1.8's game classes tinted themselves: a mod's subclass that says nothing about its colour has the colour of the class it extends. */
class InheritedTints189Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static class OwnGrass extends BlockGrass {}

    private static class Plain extends Block {
        Plain() {
            super(Material.ROCK);
        }
    }

    private static class OwnPotion extends ItemPotion {}

    @Test
    void theClassesThatTintedAreKnown() {
        assertTrue(Colors1122.mcc$tints(OwnGrass.class, Block.class));
        assertFalse(Colors1122.mcc$tints(Plain.class, Block.class));
        assertTrue(Colors1122.mcc$tints(OwnPotion.class, Item.class));
        assertTrue(Colors1122.mcc$tints(ItemMonsterPlacer.class, Item.class));
        assertTrue(Colors1122.mcc$tints(ItemLilyPad.class, Item.class));
        assertFalse(Colors1122.mcc$tints(Item.class, Item.class));
    }

    @Test
    void aPotionsBottleKeepsItsColour() {
        assertEquals(0xFFFFFF, new OwnPotion().getColorFromItemStack(null, 1));
    }

    /** Minecraft 1.8.9, BlockStem.getRenderColor: red age * 32, green 255 - age * 8, blue age * 4. */
    @Test
    void aStemRipens() {
        var stem = (Block) new BlockStem(new Plain()) {};
        assertEquals(0x00FF00, stem.getRenderColor(stem.getDefaultState()));
        assertEquals(7 * 32 << 16 | 255 - 56 << 8 | 28, stem.getRenderColor(stem.getStateFromMeta(7)));
    }
}
