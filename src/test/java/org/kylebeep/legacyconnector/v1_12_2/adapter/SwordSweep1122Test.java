package org.kylebeep.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.common.collect.Multimap;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.attributes.AttributeModifier;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemPickaxe;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.item.ItemSword;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.ItemAbilities;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.data.TestComponents;
import org.kylebeep.legacyconnector.util.OpenItemRegistry;

/** A 1.12.2 mod's sword fights as it did: the numbers it declares, and the sweep attack 1.12.2 gave every ItemSword. */
class SwordSweep1122Test {
    private static OpenItemRegistry items;
    private static Legacy1122Item sword, heavySword, pickaxe, declared;

    /** A slow sword, the way mods make one: ItemSword's damage, an attack speed of its own under the weapon UUID. */
    static class HeavySword extends ItemSword {
        HeavySword() {
            super(Item.ToolMaterial.DIAMOND);
        }

        @Override
        public Multimap<String, AttributeModifier> getAttributeModifiers(EntityEquipmentSlot slot, ItemStack stack) {
            var map = super.getAttributeModifiers(slot, stack);
            if (slot == EntityEquipmentSlot.MAINHAND) {
                map.removeAll("generic.attackSpeed");
                map.put("generic.attackSpeed", new AttributeModifier(ATTACK_SPEED_MODIFIER, "Weapon modifier", -2.5D, 0));
            }
            return map;
        }
    }

    static class Pickaxe extends ItemPickaxe {
        Pickaxe() {
            super(Item.ToolMaterial.DIAMOND);
        }
    }

    /** Declares the tool class "sword" without being an ItemSword. */
    static class DeclaredSword extends Item {
        @Override
        public Set<String> getToolClasses(ItemStack stack) {
            return Set.of("sword");
        }
    }

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
        TestComponents.bindLegacyMeta();
        TestComponents.bindForgeCaps1122();
        items = OpenItemRegistry.open();
        sword = modern(new ItemSword(Item.ToolMaterial.DIAMOND));
        heavySword = modern(new HeavySword());
        pickaxe = modern(new Pickaxe());
        declared = modern(new DeclaredSword());
    }

    @AfterAll
    static void close() throws Exception {
        if (items != null) items.restore();
    }

    private static Legacy1122Item modern(Item legacy) {
        return new Legacy1122Item(legacy, 0, new net.minecraft.world.item.Item.Properties());
    }

    /** What {@code Player.attack} asks before it sweeps. */
    private static boolean sweeps(Legacy1122Item item) {
        return new net.minecraft.world.item.ItemStack(item).canPerformAction(ItemAbilities.SWORD_SWEEP);
    }

    @Test
    void everySwordSweeps() {
        assertTrue(sweeps(sword));
        assertTrue(sweeps(heavySword));
    }

    @Test
    void onlyAnItemSwordSweeps() {
        assertFalse(sweeps(pickaxe));
        assertFalse(sweeps(declared), "1.12.2 asked for the class, not for a tool class");
        assertTrue(new net.minecraft.world.item.ItemStack(declared).canPerformAction(ItemAbilities.SWORD_DIG));
    }

    /** The player's base (1 damage, 4 speed) and the sword's own: 1 + 3 + the material's 3 and 4 - 2.5. */
    @Test
    void theNumbersAreTheOnesTheSwordDeclares() {
        assertEquals(7.0D, held(heavySword, Attributes.ATTACK_DAMAGE, 1.0D), 1.0E-6D);
        assertEquals(1.5D, held(heavySword, Attributes.ATTACK_SPEED, 4.0D), 1.0E-6D);
        assertEquals(1.6D, held(sword, Attributes.ATTACK_SPEED, 4.0D), 1.0E-6D);
    }

    private static double held(Legacy1122Item item, Holder<Attribute> attribute, double base) {
        double[] sum = {base};
        item.getDefaultAttributeModifiers(new net.minecraft.world.item.ItemStack(item)).forEach(EquipmentSlot.MAINHAND, (a, m) -> {
            if (a.is(attribute)) sum[0] += m.amount();
        });
        return sum[0];
    }
}
