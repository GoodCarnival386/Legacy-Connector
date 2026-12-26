package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemPotion;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod's potion that only answers {@code getColorFromDamage} (ChromatiCraft's crystal potions) is tinted by it, as the potion's own colour method asks it. */
class ItemsThatColourThemselvesTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static class CrystalPotion extends ItemPotion {
        @Override
        public int getColorFromDamage(int damage) {
            return 0x112233 + damage;
        }
    }

    @Test
    void aModsPotionIsTintedByItsDamage() {
        var potion = new CrystalPotion();
        assertTrue(Client1710.coloursItself(potion));
        assertFalse(Client1710.coloursItself(new Item()));
        assertEquals(0x112233, potion.getColorFromItemStack(null, 0));
        assertEquals(0xFFFFFF, potion.getColorFromItemStack(null, 1));
    }
}
