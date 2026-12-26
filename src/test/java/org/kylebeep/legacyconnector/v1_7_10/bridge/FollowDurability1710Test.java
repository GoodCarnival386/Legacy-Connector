package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** An item that sets its durability after its constructor registered it gets it on its modern item too. */
class FollowDurability1710Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void durabilityAndStackSizeFollow() {
        var registered = Items.STICK.components(); // as built before setMaxDamage: 64 to a stack, no durability
        var worn = ItemBridge.followed(registered, true, 100, 1);
        assertEquals(100, worn.get(DataComponents.MAX_DAMAGE));
        assertEquals(0, worn.get(DataComponents.DAMAGE));
        assertEquals(1, worn.get(DataComponents.MAX_STACK_SIZE));
        assertNull(ItemBridge.followed(worn, true, 100, 1));
        // subtypes turned on later: no durability after all
        var variants = ItemBridge.followed(worn, false, 100, 64);
        assertNull(variants.get(DataComponents.MAX_DAMAGE));
        assertEquals(64, variants.get(DataComponents.MAX_STACK_SIZE));
    }

    /** Attack damage set after registration: the modern modifiers are replaced, and left alone when they already say it. */
    @Test
    void attributeModifiersFollow() {
        var damage = net.minecraft.world.item.component.ItemAttributeModifiers.builder().add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,
                new net.minecraft.world.entity.ai.attributes.AttributeModifier(net.minecraft.world.item.Item.BASE_ATTACK_DAMAGE_ID, 7,
                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE), net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND).build();
        var plain = net.minecraft.core.component.DataComponents.COMMON_ITEM_COMPONENTS;
        var followed = ItemBridge.withAttributes(plain, damage);
        org.junit.jupiter.api.Assertions.assertEquals(damage, followed.get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS));
        org.junit.jupiter.api.Assertions.assertNull(ItemBridge.withAttributes(followed, damage));
    }
}
