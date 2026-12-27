package legacyconnector.v1_12_2.net.minecraft.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12.2's bow code applies four enchantments itself; the arrow's weapon keeps the others, so none acts twice. */
class BowEnchantments1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theWeaponKeepsWhatTheOldBowDoesNotKnow() {
        var known = VanillaRegistries.createLookup().lookupOrThrow(Registries.ENCHANTMENT);
        var on = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        on.set(known.getOrThrow(Enchantments.POWER), 5);
        on.set(known.getOrThrow(Enchantments.FLAME), 1);
        var bow = new ItemStack(Items.BOW);
        bow.set(DataComponents.ENCHANTMENTS, on.toImmutable());
        assertFalse(ItemBow.mcc$keepOthers(bow.copy()));
        on.set(known.getOrThrow(Enchantments.PIERCING), 2);
        bow.set(DataComponents.ENCHANTMENTS, on.toImmutable());
        assertTrue(ItemBow.mcc$keepOthers(bow));
        assertEquals(1, bow.get(DataComponents.ENCHANTMENTS).size());
        assertEquals(2, bow.get(DataComponents.ENCHANTMENTS).getLevel(known.getOrThrow(Enchantments.PIERCING)));
    }
}
