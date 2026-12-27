package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.world.entity.EquipmentSlot;
import org.junit.jupiter.api.Test;

/** The slots LivingEquipmentChangeEvent names to 1.12.2 mods: the six of 1.12.2, and none for the horse armour's, which stopped the server. */
class EquipmentSlots1122Test {
    @Test
    void theSixOldSlotsKeepTheirNames() {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot != EquipmentSlot.BODY) assertEquals(slot.getName(), EntityEvents1122.equipmentSlot(slot).getName());
        }
    }

    @Test
    void horseArmourHasNone() {
        assertNull(EntityEvents1122.equipmentSlot(EquipmentSlot.BODY));
    }
}
